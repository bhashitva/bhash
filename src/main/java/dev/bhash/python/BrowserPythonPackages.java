// SPDX-License-Identifier: Apache-2.0
package dev.bhash.python;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Offline compatibility inventory for the browser runtime pinned by browser-python.js. */
public final class BrowserPythonPackages {
    public static final String PYODIDE="0.29.3";
    private BrowserPythonPackages(){}
    public static JsonObject resolve(PythonRequirements requirements) throws IOException {
        try(var input=BrowserPythonPackages.class.getResourceAsStream("pyodide-packages.json")) {
            if(input==null)throw new IOException("Missing pinned Pyodide package inventory");
            var catalog=JsonParser.parseString(new String(input.readAllBytes(),StandardCharsets.UTF_8)).getAsJsonObject();
            var packages=catalog.getAsJsonObject("packages");var resolved=new JsonObject();
            if(requirements!=null&&requirements.browserPackages().size()>64)throw new IOException("At most 64 browser Python requirements are supported");
            if(requirements!=null)for(var entry:requirements.browserPackages().entrySet()){
                var available=packages.getAsJsonObject(entry.getKey());
                if(available==null)throw new IOException("Python package "+entry.getKey()+" is not bundled with Pyodide "+PYODIDE+"; desktop wheels cannot run in browsers.");
                String version=available.get("version").getAsString();
                if(!PythonRequirements.versionsEqual(version,entry.getValue()))throw new IOException("Browser Python package mismatch: "+entry.getKey()+" requires "+entry.getValue()+", Pyodide "+PYODIDE+" provides "+version+". Set python.browser.package."+entry.getKey()+"="+version);
                resolved.add(entry.getKey(),available.deepCopy());
            }
            var result=new JsonObject();result.addProperty("schema",1);result.addProperty("pyodide",PYODIDE);result.addProperty("python",catalog.get("python").getAsString());result.add("packages",resolved);return result;
        }
    }
}
