// SPDX-License-Identifier: Apache-2.0
package dev.bhash.python;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import java.math.BigInteger;

/** Exact project requirements. Also packaged into Python-enabled JVM applications. */
public record PythonRequirements(String version, SortedMap<String,String> packages, SortedMap<String,String> browser) {
    public static final String ENVIRONMENT=".bhash/python", MARKER="bhash-python.json";
    public static final String RESOURCE="/dev/bhash/python/project.json";
    private static final Gson JSON=new GsonBuilder().disableHtmlEscaping().create();
    private static final Pattern VERSION=Pattern.compile("([0-9]+(?:\\.[0-9]+)*)(?:(a|b|rc)([0-9]+))?(?:\\.post([0-9]+))?(?:\\.dev([0-9]+))?");
    public static String canonicalVersion(String value) {
        if(value==null||value.length()>64)return null;
        String lower=value.toLowerCase(Locale.ROOT);
        if(!VERSION.matcher(lower).matches())return null;
        return Pattern.compile("[0-9]+").matcher(lower).replaceAll(match->new BigInteger(match.group()).toString());
    }
    public static boolean versionsEqual(String left,String right){String key=versionKey(left);return key!=null&&key.equals(versionKey(right));}
    private static String versionKey(String value) {
        String canonical=canonicalVersion(value);if(canonical==null)return null;
        var match=VERSION.matcher(canonical);match.matches();var release=new ArrayList<>(List.of(match.group(1).split("\\.")));
        while(release.size()>1&&release.get(release.size()-1).equals("0"))release.remove(release.size()-1);
        return String.join(".",release)+canonical.substring(match.end(1));
    }
    public PythonRequirements {
        version=version==null?"":version;
        if(!version.isEmpty()&&!version.matches("3\\.(?:1[0-9]|[2-9][0-9])"))throw new IllegalArgumentException("python.version must pin CPython major.minor, at least 3.10");
        packages=checked(packages);browser=checked(browser);
    }
    public static boolean property(String key) {return key.equals("python.version")||key.startsWith("python.package.")||key.startsWith("python.browser.package.");}
    public static String name(String name) {
        if(name.length()>64||!name.matches("[A-Za-z0-9](?:[A-Za-z0-9._-]*[A-Za-z0-9])?"))throw new IllegalArgumentException("Invalid Python distribution name: "+name);
        return name.toLowerCase(Locale.ROOT).replaceAll("[-_.]+","-");
    }
    private static SortedMap<String,String> checked(Map<String,String> values) {
        if(values.size()>64)throw new IllegalArgumentException("At most 64 Python package requirements are supported per target");
        var result=new TreeMap<String,String>();
        values.forEach((key,value)->{
            String canonical=canonicalVersion(value);
            if(canonical==null)
                throw new IllegalArgumentException("Python packages require an exact release version, without URLs, ranges or extras: "+key);
            if(result.putIfAbsent(name(key),canonical)!=null)throw new IllegalArgumentException("Duplicate normalized Python package: "+key);
        });
        return Collections.unmodifiableSortedMap(result);
    }
    public static PythonRequirements properties(Properties props) {
        if(props.containsKey("python.version")&&props.getProperty("python.version").isBlank())throw new IllegalArgumentException("python.version must not be empty");
        var desktop=new TreeMap<String,String>();var browser=new TreeMap<String,String>();boolean present=false;
        for(String key:props.stringPropertyNames())if(key.startsWith("python.")) {
            present=true;
            if(key.startsWith("python.browser.package."))browser.put(key.substring(23),props.getProperty(key).strip());
            else if(key.startsWith("python.package."))desktop.put(key.substring(15),props.getProperty(key).strip());
            else if(!key.equals("python.version"))throw new IllegalArgumentException("Unknown Python project property: "+key);
        }
        return present?new PythonRequirements(props.getProperty("python.version","").strip(),desktop,browser):null;
    }
    public static PythonRequirements merge(Collection<PythonRequirements> requirements) {
        String version="";var desktop=new TreeMap<String,String>();var browser=new TreeMap<String,String>();boolean present=false;
        for(var item:requirements)if(item!=null){present=true;
            if(!version.isEmpty()&&!item.version.isEmpty()&&!version.equals(item.version))throw new IllegalArgumentException("Conflicting Python interpreter requirements");
            if(!item.version.isEmpty())version=item.version;
            merge(desktop,item.packages);merge(browser,item.browser);
        }
        return present?new PythonRequirements(version,desktop,browser):null;
    }
    private static void merge(Map<String,String> result,Map<String,String> values) {
        values.forEach((name,version)->{var previous=result.putIfAbsent(name,version);if(previous!=null&&!versionsEqual(previous,version))throw new IllegalArgumentException("Conflicting Python package versions: "+name);});
    }
    public SortedMap<String,String> browserPackages(){var result=new TreeMap<>(packages);result.putAll(browser);return Collections.unmodifiableSortedMap(result);}
    public JsonObject json(){var value=new JsonObject();value.addProperty("schema",1);value.addProperty("version",version);value.add("packages",JSON.toJsonTree(packages));value.add("browser",JSON.toJsonTree(browser));return value;}
    public static PythonRequirements parse(String text) throws IOException {
        try {
            if(text.length()>65536)throw new IllegalArgumentException("Requirements exceed 64 KiB");
            var root=JsonParser.parseString(text).getAsJsonObject();
            if(!root.keySet().equals(Set.of("schema","version","packages","browser"))||!root.get("schema").isJsonPrimitive()||!root.getAsJsonPrimitive("schema").isNumber()||!root.get("schema").getAsString().equals("1"))throw new IllegalArgumentException("Invalid schema");
            if(!root.get("version").isJsonPrimitive()||!root.getAsJsonPrimitive("version").isString())throw new IllegalArgumentException("Invalid interpreter version");
            return new PythonRequirements(root.get("version").getAsString(),map(root.getAsJsonObject("packages")),map(root.getAsJsonObject("browser")));
        }catch(RuntimeException error){throw new IOException("Invalid embedded Python requirements: "+error.getMessage(),error);}
    }
    private static SortedMap<String,String> map(JsonObject value){var result=new TreeMap<String,String>();for(var entry:value.entrySet()){
        if(!entry.getValue().isJsonPrimitive()||!entry.getValue().getAsJsonPrimitive().isString())throw new IllegalArgumentException("Expected exact package version text");result.put(entry.getKey(),entry.getValue().getAsString());}return result;}
    public JsonObject desktop(){var value=new JsonObject();value.addProperty("version",version);value.add("packages",JSON.toJsonTree(packages));return value;}
    public static PythonRequirements embedded() throws IOException {
        try(var stream=PythonRequirements.class.getResourceAsStream(RESOURCE)){return stream==null?null:parse(new String(stream.readNBytes(65537),StandardCharsets.UTF_8));}
    }
    public static Path executable(Path directory){return directory.resolve(System.getProperty("os.name").startsWith("Windows")?"Scripts/python.exe":"bin/python");}
    public Path interpreter(Path application,String override) throws IOException {
        if(override!=null&&!override.isBlank())return absolute(override);
        for(Path directory=application.toAbsolutePath().normalize();directory!=null;directory=directory.getParent()){
            Path environment=directory.resolve(ENVIRONMENT);
            if(Files.exists(environment,LinkOption.NOFOLLOW_LINKS)){
                ready(environment);return absolute(executable(environment).toString());
            }
            if(Files.isRegularFile(directory.resolve("bhash.project")))break;
        }
        throw new IOException("Python environment is missing. Run 'bhash python setup <project>', or set BHASH_PYTHON to an absolute CPython path.");
    }
    public JsonObject marker(boolean ready){
        var value=new JsonObject();
        value.addProperty("managedBy","bhash-python");
        value.addProperty("ready",ready);
        value.add("requirements",desktop());
        return value;
    }
    public void ready(Path environment) throws IOException {
        Path marker=environment.resolve(MARKER);
        if(!Files.isRegularFile(marker,LinkOption.NOFOLLOW_LINKS)||Files.size(marker)>65536)throw new IOException("Python environment is not managed by Bhash; run python setup in the project.");
        try {
            var value=JsonParser.parseString(Files.readString(marker)).getAsJsonObject();
            if(!"bhash-python".equals(value.get("managedBy").getAsString())||!value.get("ready").isJsonPrimitive()||!value.getAsJsonPrimitive("ready").isBoolean()||!value.get("ready").getAsBoolean()||!desktop().equals(value.get("requirements")))
                throw new IOException("Python environment is incomplete or requirements changed; run 'bhash python setup <project>'.");
        }catch(RuntimeException error){throw new IOException("Invalid Python environment marker; run python setup.",error);}
    }
    public static Path absolute(String executable) throws IOException {
        try{var path=Path.of(executable);if(path.isAbsolute()&&Files.isRegularFile(path))return path;}
        catch(InvalidPathException ignored){}
        throw new IOException("Expected an absolute path to a trusted CPython interpreter");
    }
}
