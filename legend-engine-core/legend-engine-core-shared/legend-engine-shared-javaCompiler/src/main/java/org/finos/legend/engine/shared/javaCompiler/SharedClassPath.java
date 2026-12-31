// Copyright 2026 Goldman Sachs
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package org.finos.legend.engine.shared.javaCompiler;

import org.eclipse.collections.api.factory.Lists;
import org.eclipse.collections.api.list.ImmutableList;
import org.eclipse.collections.api.list.MutableList;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.SoftReference;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.tools.ForwardingJavaFileObject;
import javax.tools.JavaFileManager;
import javax.tools.JavaFileObject;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;

/**
 * The files of a class path, shared by all compilations against it. A standard file manager indexes every jar on the
 * class path when it is first used, which for a large shaded jar takes longer than compiling a typical plan. Here one
 * file manager does that once, and the packages and class files read through it are kept in memory.
 * <p>
 * Instances are softly reachable, so they are dropped and rebuilt if memory runs low.
 */
class SharedClassPath
{
    private static final Map<String, SoftReference<SharedClassPath>> INSTANCES = new ConcurrentHashMap<>();

    // The file manager is not thread safe. It also must not be used by request threads: interrupting a thread while it
    // reads a jar closes the jar's channel, which would break every later compilation.
    private static final ThreadPoolExecutor READER = newReader();

    private final String classPath;
    private final JavaFileManager fileManager;
    private final Map<PackageKey, ImmutableList<JavaFileObject>> packages = new ConcurrentHashMap<>();

    private SharedClassPath(String classPath)
    {
        this.classPath = classPath;
        this.fileManager = ToolProvider.getSystemJavaCompiler().getStandardFileManager(null, null, null);
        this.fileManager.handleOption("-classpath", Collections.singletonList(classPath).iterator());
    }

    static SharedClassPath get(String classPath)
    {
        SoftReference<SharedClassPath> reference = INSTANCES.get(classPath);
        SharedClassPath current = (reference == null) ? null : reference.get();
        if (current != null)
        {
            return current;
        }
        SharedClassPath[] result = new SharedClassPath[1];
        INSTANCES.compute(classPath, (key, ref) ->
        {
            result[0] = (ref == null) ? null : ref.get();
            if (result[0] != null)
            {
                return ref;
            }
            result[0] = new SharedClassPath(key);
            return new SoftReference<>(result[0]);
        });
        return result[0];
    }

    Iterable<JavaFileObject> list(String packageName, Set<JavaFileObject.Kind> kinds, boolean recurse) throws IOException
    {
        PackageKey key = new PackageKey(packageName, kinds, recurse);
        ImmutableList<JavaFileObject> files = this.packages.get(key);
        if (files == null)
        {
            files = read(() ->
            {
                ImmutableList<JavaFileObject> existing = this.packages.get(key);
                if (existing != null)
                {
                    return existing;
                }
                MutableList<JavaFileObject> found = Lists.mutable.empty();
                for (JavaFileObject file : this.fileManager.list(StandardLocation.CLASS_PATH, packageName, key.kinds, recurse))
                {
                    found.add(new SharedFile(this, file, this.fileManager.inferBinaryName(StandardLocation.CLASS_PATH, file)));
                }
                ImmutableList<JavaFileObject> loaded = found.toImmutable();
                this.packages.put(key, loaded);
                return loaded;
            });
        }
        return files;
    }

    private <T> T read(Callable<T> task) throws IOException
    {
        Future<T> future = READER.submit(task);
        boolean interrupted = false;
        try
        {
            while (true)
            {
                try
                {
                    return future.get();
                }
                catch (InterruptedException e)
                {
                    interrupted = true;
                }
            }
        }
        catch (ExecutionException e)
        {
            // Start afresh next time, in case the failure is specific to this file manager
            INSTANCES.computeIfPresent(this.classPath, (key, ref) -> (ref.get() == this) ? null : ref);
            Throwable cause = e.getCause();
            throw (cause instanceof IOException) ? (IOException) cause : new IOException("Error reading class path", cause);
        }
        finally
        {
            if (interrupted)
            {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static ThreadPoolExecutor newReader()
    {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(1, 1, 30, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), runnable ->
        {
            Thread thread = new Thread(runnable, "engine-java-compiler-class-path-reader");
            thread.setDaemon(true);
            thread.setContextClassLoader(SharedClassPath.class.getClassLoader());
            return thread;
        });
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }

    static class SharedFile extends ForwardingJavaFileObject<JavaFileObject>
    {
        private final SharedClassPath owner;
        private final String binaryName;
        private volatile byte[] bytes;

        private SharedFile(SharedClassPath owner, JavaFileObject file, String binaryName)
        {
            super(file);
            this.owner = owner;
            this.binaryName = binaryName;
        }

        String getBinaryName()
        {
            return this.binaryName;
        }

        @Override
        public InputStream openInputStream() throws IOException
        {
            byte[] content = this.bytes;
            if (content == null)
            {
                content = this.owner.read(this::readBytes);
            }
            return new ByteArrayInputStream(content);
        }

        private byte[] readBytes() throws IOException
        {
            if (this.bytes == null)
            {
                try (InputStream stream = super.openInputStream())
                {
                    ByteArrayOutputStream out = new ByteArrayOutputStream(8192);
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = stream.read(buffer)) != -1)
                    {
                        out.write(buffer, 0, count);
                    }
                    this.bytes = out.toByteArray();
                }
            }
            return this.bytes;
        }
    }

    private static class PackageKey
    {
        private final String packageName;
        private final Set<JavaFileObject.Kind> kinds;
        private final boolean recurse;

        private PackageKey(String packageName, Set<JavaFileObject.Kind> kinds, boolean recurse)
        {
            this.packageName = packageName;
            this.kinds = kinds.isEmpty() ? EnumSet.noneOf(JavaFileObject.Kind.class) : EnumSet.copyOf(kinds);
            this.recurse = recurse;
        }

        @Override
        public boolean equals(Object other)
        {
            if (!(other instanceof PackageKey))
            {
                return false;
            }
            PackageKey that = (PackageKey) other;
            return this.recurse == that.recurse && this.packageName.equals(that.packageName) && this.kinds.equals(that.kinds);
        }

        @Override
        public int hashCode()
        {
            return Objects.hash(this.packageName, this.kinds, this.recurse);
        }
    }
}
