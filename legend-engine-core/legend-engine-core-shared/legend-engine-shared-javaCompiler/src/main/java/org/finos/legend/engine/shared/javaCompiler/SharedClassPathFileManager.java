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

import java.io.IOException;
import java.util.Set;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaFileManager;
import javax.tools.JavaFileObject;
import javax.tools.StandardLocation;

/**
 * Answers class path lookups from a {@link SharedClassPath}, and everything else from a file manager of its own.
 */
class SharedClassPathFileManager extends ForwardingJavaFileManager<JavaFileManager>
{
    private volatile SharedClassPath classPath;

    SharedClassPathFileManager(JavaFileManager fileManager)
    {
        super(fileManager);
    }

    void setClassPath(String classPath)
    {
        this.classPath = SharedClassPath.get(classPath);
    }

    @Override
    public Iterable<JavaFileObject> list(Location location, String packageName, Set<JavaFileObject.Kind> kinds, boolean recurse) throws IOException
    {
        SharedClassPath shared = this.classPath;
        return ((location == StandardLocation.CLASS_PATH) && (shared != null))
                ? shared.list(packageName, kinds, recurse)
                : super.list(location, packageName, kinds, recurse);
    }

    @Override
    public String inferBinaryName(Location location, JavaFileObject file)
    {
        return (file instanceof SharedClassPath.SharedFile)
                ? ((SharedClassPath.SharedFile) file).getBinaryName()
                : super.inferBinaryName(location, file);
    }
}
