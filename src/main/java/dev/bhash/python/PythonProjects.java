// SPDX-License-Identifier: Apache-2.0
package dev.bhash.python;

import dev.bhash.frontend.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Compiler/CLI integration, kept separate from the distributable runtime requirements. */
public final class PythonProjects {
    private PythonProjects(){}
    public static PythonRequirements requirements(List<SourceFile> sources) throws IOException {
        try{return PythonRequirements.merge(sources.stream().map(SourceFile::python).filter(Objects::nonNull).distinct().toList());}
        catch(IllegalArgumentException error){throw new IOException("[BH8201] "+error.getMessage(),error);}
    }
    public static PythonRequirements requirements(Path project) throws IOException {
        var path=ProjectLoader.manifest(project).toAbsolutePath().normalize();
        if(!path.getFileName().toString().equals(ProjectLoader.MANIFEST))throw new IOException("Python environment commands require a bhash.project manifest");
        var manifest=ProjectManifest.read(path,Map.of());
        var result=manifest.dependencies().isEmpty()?manifest.python():requirements(ProjectLoader.load(path).sources());
        if(result==null)throw new IOException("Declare python.version or exact python.package.<name> versions in bhash.project first");
        return result;
    }
}
