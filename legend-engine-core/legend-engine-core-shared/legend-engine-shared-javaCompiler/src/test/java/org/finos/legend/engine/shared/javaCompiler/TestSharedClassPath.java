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
import org.eclipse.collections.api.list.MutableList;
import org.eclipse.collections.impl.list.mutable.FastList;
import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;

public class TestSharedClassPath
{
    private static final String COLLECTIONS_PACKAGE = "org.eclipse.collections.impl.list.mutable";

    @Test
    public void listsTheSameFilesAsAStandardFileManager() throws Exception
    {
        String jar = locationOf(FastList.class);
        String directory = locationOf(EngineJavaCompiler.class);
        String classPath = directory + File.pathSeparator + jar;
        SharedClassPath shared = SharedClassPath.get(classPath);
        try (StandardJavaFileManager standard = ToolProvider.getSystemJavaCompiler().getStandardFileManager(null, null, null))
        {
            standard.setLocation(StandardLocation.CLASS_PATH, Arrays.asList(new File(directory), new File(jar)));
            for (String packageName : Arrays.asList(COLLECTIONS_PACKAGE, EngineJavaCompiler.class.getPackage().getName(), "java.util", "no.such.package"))
            {
                MutableList<String> expected = Lists.mutable.empty();
                for (JavaFileObject file : standard.list(StandardLocation.CLASS_PATH, packageName, EnumSet.of(JavaFileObject.Kind.CLASS), false))
                {
                    expected.add(standard.inferBinaryName(StandardLocation.CLASS_PATH, file) + Arrays.hashCode(read(file)));
                }
                MutableList<String> actual = Lists.mutable.empty();
                for (JavaFileObject file : list(shared, packageName))
                {
                    actual.add(((SharedClassPath.SharedFile) file).getBinaryName() + Arrays.hashCode(read(file)));
                }
                Assert.assertEquals(expected, actual);
                Assert.assertEquals(packageName, packageName.equals("java.util") || packageName.equals("no.such.package"), actual.isEmpty());
            }
        }
    }

    @Test
    public void compilationsAgainstTheSameClassPathShareFiles() throws Exception
    {
        String classPath = uniqueClassPath();
        Assert.assertSame(SharedClassPath.get(classPath), SharedClassPath.get(classPath));
        Assert.assertSame(list(SharedClassPath.get(classPath), COLLECTIONS_PACKAGE), list(SharedClassPath.get(classPath), COLLECTIONS_PACKAGE));
        Assert.assertNotSame(SharedClassPath.get(classPath), SharedClassPath.get(uniqueClassPath()));
    }

    @Test
    public void interruptedThreadDoesNotBreakTheSharedClassPath() throws Exception
    {
        SharedClassPath shared = SharedClassPath.get(uniqueClassPath());
        MutableList<JavaFileObject> files = Lists.mutable.withAll(list(shared, COLLECTIONS_PACKAGE));
        Assert.assertTrue(files.size() > 1);

        Thread.currentThread().interrupt();
        try
        {
            Assert.assertTrue(read(files.get(0)).length > 0);
        }
        finally
        {
            Assert.assertTrue("interrupt status should be kept", Thread.interrupted());
        }
        Assert.assertTrue(read(files.get(1)).length > 0);
    }

    @Test
    public void concurrentCompilationsAreIndependent() throws Exception
    {
        int threads = 8;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try
        {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Object>> results = Lists.mutable.empty();
            for (int i = 0; i < threads * 4; i++)
            {
                int id = i;
                results.add(executor.submit(() ->
                {
                    start.await();
                    // The same class name in every compilation, with different code
                    EngineJavaCompiler compiler = new EngineJavaCompiler(JavaVersion.JAVA_8, ClassPathFilters.alwaysTrue());
                    compiler.compile(Collections.singletonList(StringJavaSource.newStringJavaSource("engine.generated", "Example",
                            "package engine.generated; public class Example { public static Object execute() { return org.eclipse.collections.impl.list.mutable.FastList.newListWith(" + id + ").get(0); } }")));
                    return compiler.getClassLoader().loadClass("engine.generated.Example").getMethod("execute").invoke(null);
                }));
            }
            start.countDown();
            for (int i = 0; i < results.size(); i++)
            {
                Assert.assertEquals(i, results.get(i).get());
            }
        }
        finally
        {
            executor.shutdownNow();
        }
    }

    @Test
    public void filterAppliesToEachCompilationOnly() throws Exception
    {
        String source = "package engine.generated; public class Example { Object list = new " + COLLECTIONS_PACKAGE + ".FastList(); }";
        compile(ClassPathFilters.alwaysTrue(), source);
        Assert.assertThrows(JavaCompileException.class, () -> compile(ClassPathFilters.alwaysFalse(), source));
        compile(ClassPathFilters.alwaysTrue(), source);
    }

    private static void compile(ClassPathFilter filter, String source) throws JavaCompileException
    {
        new EngineJavaCompiler(JavaVersion.JAVA_8, filter).compile(Collections.singletonList(StringJavaSource.newStringJavaSource("engine.generated", "Example", source)));
    }

    // A class path no other test has read from
    private static String uniqueClassPath() throws Exception
    {
        return locationOf(FastList.class) + File.pathSeparator + UUID.randomUUID();
    }

    private static Iterable<JavaFileObject> list(SharedClassPath classPath, String packageName) throws IOException
    {
        return classPath.list(packageName, EnumSet.of(JavaFileObject.Kind.CLASS), false);
    }

    private static String locationOf(Class<?> cls) throws Exception
    {
        return Paths.get(cls.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
    }

    private static byte[] read(JavaFileObject file) throws IOException
    {
        try (InputStream stream = file.openInputStream())
        {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = stream.read(buffer)) != -1)
            {
                out.write(buffer, 0, count);
            }
            return out.toByteArray();
        }
    }
}
