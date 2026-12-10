// SPDX-License-Identifier: Apache-2.0
package dev.bhash.backend;

import dev.bhash.frontend.Identifiers;
import dev.bhash.frontend.SourceFile;
import dev.bhash.frontend.LocatedToken;
import dev.bhash.parser.BhashBaseVisitor;
import dev.bhash.parser.BhashParser.*;
import dev.bhash.stdlib.StandardLibrary;
import java.math.BigInteger;
import java.util.*;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;

/** Shared semantic checking and source lowering for JVM and CLR. User names are mangled. */
public final class ManagedEmitter extends BhashBaseVisitor<ManagedEmitter.Expr> {
    public static final String PYTHON_RUNTIME_HEADER = "// Requires Bhash Python runtime\n";
    static final String SET_ELEMENTS = "तत्व";
    enum CollectionKind { ARRAY, LIST, MAP, BUFFER }
    record CollectionKey(CollectionKind kind,List<Type> arguments) {}
    record ArrayFactory(String name,String code) {}
    static final class Type {
        static final Type INT = new Type("long", "पूर्णांक"), REAL = new Type("double", "दशमलव"),
                BOOL = new Type("boolean", "तार्किक"), TEXT = new Type("String", "पाठ"),
                BYTE = new Type("short", "बाइट"), INT32 = new Type("int", "लघुपूर्णांक"),
                OBJECT = new Type("Object", "सर्ववस्तु"),
                BUFFER = new Type("BhashRuntime.BBuffer","बाइटबफ़र",CollectionKind.BUFFER,List.of(BYTE)),
                VOID = new Type("void", "शून्य"), NULL = new Type("", "रिक्त");
        final String java, bhash;
        final ClassInfo object;
        final CollectionKind collection;
        final List<Type> arguments;
        final Type nullableBase;
        Type(String java, String bhash) { this(java,bhash,(ClassInfo)null); }
        Type(String java, String bhash, ClassInfo object) {
            this.java=java; this.bhash=bhash; this.object=object; this.collection=null; this.arguments=List.of();this.nullableBase=null;
        }
        Type(String java,String bhash,CollectionKind collection,List<Type> arguments) {
            this.java=java; this.bhash=bhash; this.object=null; this.collection=collection; this.arguments=arguments;this.nullableBase=null;
        }
        Type(Type base) { java="nullable:"+base.java;bhash=base.bhash+"?";object=base.object;collection=base.collection;arguments=base.arguments;nullableBase=base; }
        boolean nullable() { return nullableBase!=null; }
        Type nonNull() { return nullable()?nullableBase:this; }
        boolean scalar() { return this==INT||this==REAL||this==BOOL||this==BYTE||this==INT32; }
        static Type[] values() { return new Type[]{INT, REAL, BOOL, TEXT, BYTE, INT32, OBJECT, BUFFER, VOID}; }
        boolean reference() { return nullable() || object != null || collection != null || this == NULL || this == OBJECT; }
    }
    record Location(boolean mutable,String setter) { Location(boolean mutable) { this(mutable,null); } }
    record Expr(Type type, String java, boolean call, Location location, boolean base, boolean typeReceiver) {
        Expr(Type type, String java, boolean call, Location location, boolean base) { this(type,java,call,location,base,false); }
        Expr(Type type, String java) { this(type, java, false, null, false); }
        Expr(Type type, String java, boolean call) { this(type, java, call, null, false); }
        Expr(Type type, String java, Location location) { this(type, java, false, location, false); }
    }
    enum Access { PRIVATE, PROTECTED, PUBLIC }
    static final class ClassInfo {
        final String spelling, java;
        final Type type;
        final ClassDeclContext declaration;
        final InterfaceDeclContext contract;
        EnumDeclContext enumeration;
        final Map<String,Long> enumValues = new LinkedHashMap<>();
        boolean record() { return declaration!=null && declaration.RECORD()!=null; }
        int unionKind() { return declaration!=null&&declaration.start instanceof LocatedToken t?t.unionKind():0; }
        boolean unionFamily() { return unionKind()==1; }
        boolean unionCase() { return unionKind()==2; }
        boolean foreign() { return declaration!=null && declaration.start instanceof LocatedToken t && t.foreignOwner()!=null; }
        boolean opaquePython() {
            return methods.values().stream().flatMap(List::stream).anyMatch(
                method -> "pythonDeclare".equals(method.intrinsic) || "pythonRelease".equals(method.intrinsic));
        }
        final List<ClassInfo> contracts = new ArrayList<>();
        ParserRuleContext at() { return enumeration!=null?enumeration:declaration == null ? contract : declaration; }
        boolean isInterface() { return contract != null; }
        final Map<String, Field> fields = new LinkedHashMap<>();
        final Map<String, List<Function>> methods = new LinkedHashMap<>();
        ClassInfo parent;
        final List<Constructor> constructors = new ArrayList<>();
        int state;
        ClassInfo(String spelling, String java, ClassDeclContext declaration) {
            this(spelling, java, declaration, null);
        }
        ClassInfo(String spelling, String java, ClassDeclContext declaration, InterfaceDeclContext contract) {
            this.spelling = spelling; this.java = java; this.declaration = declaration; this.contract = contract;
            this.type = new Type(java, spelling, this);
        }
    }
    record Field(String java, Type type, boolean mutable, Access access, ClassInfo owner, FieldDeclContext declaration, boolean shared) {}
    record Constructor(List<Type> parameters, Access access, ConstructorDeclContext declaration,String tag) {}
    static final class Function {
        final String java;
        final String intrinsic;
        final dev.bhash.ffi.ForeignDeclaration foreign;
        final Type result;
        final List<Type> parameters;
        final ClassInfo owner;
        final Access access;
        final boolean overriding;
        final boolean shared;
        final FunctionDeclContext declaration;
        Function(String java, Type result, List<Type> parameters, ClassInfo owner, Access access,
                 boolean overriding, FunctionDeclContext declaration, boolean shared) {
            this.intrinsic=dev.bhash.stdlib.StandardLibrary.intrinsic(declaration);
            this.foreign=declaration!=null && declaration.start instanceof LocatedToken token ? token.foreign() : null;
            this.java = java; this.result = result; this.parameters = parameters; this.owner = owner;
            this.access = access; this.overriding = overriding; this.declaration = declaration; this.shared = shared;
        }
    }
    record Binding(String java, Type type, boolean mutable) {}
    enum Flow { NORMAL, RETURN, BREAK, CONTINUE, THROW }
    private static final BigInteger MIN = BigInteger.valueOf(Long.MIN_VALUE);
    private static final BigInteger MAX = BigInteger.valueOf(Long.MAX_VALUE);
    private final String sourceName;
    private final Set<dev.bhash.ffi.ForeignDeclaration> foreignCalls = new LinkedHashSet<>();
    private boolean browser;
    private final Target target;
    private final Map<String, List<Function>> functions = new LinkedHashMap<>();
    private final Map<String,String> slots = new LinkedHashMap<>();
    private final ClassInfo exceptionClass = new ClassInfo("अपवाद", "BhashRuntime.BException", null);
    private final Deque<Binding> caughtExceptions = new ArrayDeque<>();
    private final Deque<int[]> finallyContexts = new ArrayDeque<>();
    private final Map<String, ClassInfo> classes = new LinkedHashMap<>();
    private final List<ClassInfo> classOrder = new ArrayList<>();
    private final Map<CollectionKey,Type> collectionTypes = new HashMap<>();
    private final Map<Type,Type> nullableTypes = new IdentityHashMap<>();
    private boolean strictNulls;
    private final Map<Binding,Type> nonNullBindings=new HashMap<>();
    private final Map<String,Binding> stableFields=new HashMap<>();
    private final Map<org.antlr.v4.runtime.tree.ParseTree,Expr> checkedExpressions=new IdentityHashMap<>();
    private boolean assignmentTarget;
    private Type nullable(Type type) { return type.nullable()?type:nullableTypes.computeIfAbsent(type,Type::new); }
    private static boolean strict(ParserRuleContext at) { return at.start instanceof LocatedToken token&&token.strictNulls(); }
    private final Map<String,ArrayFactory> arrayFactories = new LinkedHashMap<>();
    private final Deque<Map<String, Binding>> scopes = new ArrayDeque<>();
    private final StringBuilder output = new StringBuilder();
    private boolean usesPythonRuntime;
    private final List<String> diagnostics = new ArrayList<>();
    private static final int MAX_DIAGNOSTICS = 50;
    private Type returnType;
    private ClassInfo currentClass;
    private boolean fieldInitializer, baseArguments, constructorBody, currentStatic;
    private boolean asyncBody;
    private final Map<ParserRuleContext, Field> constructorFields = new IdentityHashMap<>();
    private int variableId, loopDepth, methodId, fieldId, switchId, constructorId;
    private static final class BreakTarget {
        final String label;
        boolean used;
        BreakTarget(String label) { this.label=label; }
    }
    private final Deque<BreakTarget> breakTargets = new ArrayDeque<>();

    // Visitor APIs cannot throw checked exceptions; unwrap this at the public boundary.
    private static final class Invalid extends RuntimeException {
        Invalid(String message) { super(message); }
    }

    static final class Analysis {
        ClassInfo exceptionClass;
        final Set<ClassInfo> sourceTypes = Collections.newSetFromMap(new IdentityHashMap<>());
        final Map<org.antlr.v4.runtime.tree.ParseTree, Expr> expressions = new IdentityHashMap<>();
        final Map<ParserRuleContext, Binding> bindings = new IdentityHashMap<>();
        final Map<PrimaryContext, Binding> reads = new IdentityHashMap<>();
        final Map<PrimaryContext, Type> narrowedReads = new IdentityHashMap<>();
        final Map<ParserRuleContext, Type> narrowedFields = new IdentityHashMap<>();
        final Map<ParserRuleContext, Function> calls = new IdentityHashMap<>();
        final Map<ParserRuleContext, Field> fields = new IdentityHashMap<>();
        final Map<Constructor, Constructor> baseConstructors = new IdentityHashMap<>();
        final Set<ParserRuleContext> baseCalls = Collections.newSetFromMap(new IdentityHashMap<>());
        final Map<PrimaryContext, Constructor> constructors = new IdentityHashMap<>();
        final Map<PrimaryContext, Type> conversions = new IdentityHashMap<>();
        final Map<PrimaryContext, Type> conversionSources = new IdentityHashMap<>();
        final Map<ParserRuleContext, Object> constants = new IdentityHashMap<>();
    }
    private Analysis analysis;

    @Override public Expr visit(org.antlr.v4.runtime.tree.ParseTree tree) {
        boolean previous=strictNulls;
        if(tree instanceof ParserRuleContext ctx)strictNulls=strict(ctx);
        try {
            Expr result = super.visit(tree);
            if(result!=null)checkedExpressions.put(tree,result);
            if (analysis != null && result != null) analysis.expressions.put(tree, result);
            return result;
        } finally { strictNulls=previous; }
    }

    /** Native typed core, using the same checker and overload decisions as managed targets. */
    public static CoreProgram core(List<SourceFile> sources) throws CompilationException {
        return nativeCore(sources, List.of()).program();
    }

    public static CoreProgram.Library libraryCore(List<SourceFile> sources, List<NativeExports.Request> exports)
            throws CompilationException {
        if (exports.isEmpty()) throw new IllegalArgumentException("A native library needs at least one export");
        return nativeCore(sources, exports);
    }

    private static CoreProgram.Library nativeCore(List<SourceFile> sources, List<NativeExports.Request> exports)
            throws CompilationException {
        var resolution = ProjectResolver.resolve(sources);
        boolean executable = exports.isEmpty();
        try {
            var emitter = new ManagedEmitter("project", Target.JVM);
            emitter.analysis = new Analysis();
            emitter.analysis.exceptionClass=emitter.exceptionClass;
            var tree = prepare("project",resolution,emitter,executable);
            // Validate concrete specializations, just as the managed targets check them.
            CoreProgram.validateProfile(tree);
            emitter.program(tree, executable);
            var functions = emitter.functions.values().stream().flatMap(List::stream).toList();
            return CoreProgram.build(tree, emitter.analysis, functions, emitter.classOrder, resolution.names(), exports);
        } catch (Invalid e) { throw new CompilationException(resolution.describe(e.getMessage())); }
          catch (CompilationException e) { throw new CompilationException(resolution.describe(e.getMessage())); }
    }

    private ManagedEmitter(String sourceName, Target target) { this.sourceName = sourceName; this.target = target; }
    private final Set<String> callableTypes=new HashSet<>();
    private record BindingOrigin(String spelling, Token token) {}
    private final Map<Binding, BindingOrigin> bindingOrigins = new HashMap<>();
    private NotebookCell notebook;
    private boolean notebookDisplay;
    private String notebookDisplayFunction;

    public record NotebookCell(String storage, Map<String, String> initializers) {}

    private ClassInfo notebookStorageClass() {
        return notebook == null || notebook.storage() == null ? null : classes.get(Identifiers.key(notebook.storage()));
    }

    public static String emitNotebook(List<SourceFile> sources, NotebookCell cell) throws CompilationException {
        var resolution = ProjectResolver.resolve(sources);
        String name = sources.get(sources.size()-1).name();
        var emitter = new ManagedEmitter(name, Target.JVM);
        var lowered = new HashMap<String,String>();
        resolution.names().forEach((internal, original) -> lowered.put(original, internal));
        var initializers = new HashMap<String, String>();
        cell.initializers().forEach((function, binding) -> initializers.put(lowered.get(function), binding));
        emitter.notebook = new NotebookCell(lowered.get(cell.storage()), initializers);
        emitter.notebookDisplayFunction = lowered.get("भाषकक्षफल");
        try {
            return emitter.program(prepare(name, resolution, emitter, true), true);
        } catch (Invalid error) {
            throw new CompilationException(resolution.describe(error.getMessage()));
        } catch (CompilationException error) {
            throw new CompilationException(resolution.describe(error.getMessage()));
        }
    }

    public static String emit(String sourceName, ProgramContext program, Target target) throws CompilationException {
        if (target != Target.JVM && target != Target.CLR) throw new IllegalArgumentException("Not a managed target");
        return emitResolved(sourceName, ProjectResolver.resolveTrees(List.of(program)), target);
    }

    public static String emit(List<SourceFile> sources, Target target) throws CompilationException {
        if (target != Target.JVM && target != Target.CLR) throw new IllegalArgumentException("Not a managed target");
        return emitResolved(sources.isEmpty() ? "project" : sources.get(0).name(), ProjectResolver.resolve(sources), target);
    }
    public static String emitForBrowser(List<SourceFile> sources)throws CompilationException{
        return emitResolved(sources.isEmpty()?"project":sources.get(0).name(),ProjectResolver.resolve(sources),Target.CLR,true,true);
    }

    /** Whole-project semantic analysis without a toolchain, output files, or a required executable entry point. */
    public static void check(List<SourceFile> sources) throws CompilationException {
        emitResolved(sources.isEmpty() ? "project" : sources.get(0).name(), ProjectResolver.resolve(sources), Target.JVM, false);
    }

    private static String emitResolved(String sourceName, ProjectResolver.Resolution resolution, Target target) throws CompilationException {
        return emitResolved(sourceName, resolution, target, true);
    }
    private static String emitResolved(String sourceName, ProjectResolver.Resolution resolution, Target target, boolean requireEntry) throws CompilationException {
        return emitResolved(sourceName,resolution,target,requireEntry,false);
    }
    private static String emitResolved(String sourceName, ProjectResolver.Resolution resolution, Target target, boolean requireEntry,boolean browser) throws CompilationException {
        try {
            var emitter=new ManagedEmitter(sourceName,target);
            emitter.browser=browser;
            String result=emitter.program(prepare(sourceName,resolution,emitter,requireEntry),requireEntry);
            if(browser && !emitter.foreignCalls.isEmpty())throw new CompilationException("[BH8103] बाहरी C संहिताएँ browser/Playground में समर्थित नहीं हैं। — Native bindings are unavailable in the isolated browser runtime.");
            return result;
        }
        catch (Invalid error) { throw new CompilationException(resolution.describe(error.getMessage())); }
        catch (CompilationException error) { throw new CompilationException(resolution.describe(error.getMessage())); }
    }

    private static ProgramContext prepare(String source,ProjectResolver.Resolution resolution,ManagedEmitter emitter,boolean requireEntry)throws CompilationException {
        var tree=ClosureExpander.expand(source,GenericExpander.expand(source,UnionExpander.expand(source,resolution.tree()),emitter.notebook==null?null:emitter.notebook.storage()),emitter.callableTypes);
        tree.start=resolution.tree().start;tree.stop=resolution.tree().stop;
        if(!AsyncSourceLowering.needed(tree)&&!BlockValues.needed(tree))return tree;
        var checker=new ManagedEmitter(source,Target.JVM);checker.callableTypes.addAll(emitter.callableTypes);
        checker.notebook=emitter.notebook;
        checker.analysis=new Analysis();checker.analysis.exceptionClass=checker.exceptionClass;
        checker.program(tree,requireEntry);
        if(AsyncSourceLowering.needed(tree))tree=AsyncSourceLowering.lower(tree,checker.analysis,resolution.names());
        return ClosureExpander.expand(source,BlockValues.lower(source,tree),emitter.callableTypes);
    }

    /** Static notebook inference; no user code is executed and no values cross the cell boundary. */
    public static Map<String,String> notebookBindingTypes(String source,String storage)throws CompilationException {
        return notebookBindingTypes(source,storage,false);
    }
    public static Map<String,String> notebookBindingTypes(String source,String storage,boolean strictNulls)throws CompilationException {
        var resolution=ProjectResolver.resolve(List.of(new SourceFile("notebook-inference.bhash",source,strictNulls)));
        String lowered=resolution.names().entrySet().stream().filter(e->e.getValue().equals(storage)).map(Map.Entry::getKey).findFirst().orElse(storage);
        var tree=GenericExpander.expand("notebook-inference.bhash",UnionExpander.expand("notebook-inference.bhash",resolution.tree()),lowered);var types=new LinkedHashMap<String,String>();
        for(var f:tree.functionDecl())if(resolution.names().getOrDefault(f.IDENTIFIER().getText(),f.IDENTIFIER().getText()).equals("मुख्य")&&f.block()!=null)
            for (var statement : f.block().statement()) if (statement.variableDecl() != null) {
                var variable = statement.variableDecl();
                String type = variable.valueType().getText();
                boolean nullable = type.endsWith("?");
                String base = nullable ? type.substring(0, type.length() - 1) : type;
                String qualified = resolution.names().get(base);
                if (qualified != null && (qualified.equals("मानक.पाइथनवस्तु") || qualified.equals("मानक.पाइथनबंधन")))
                    type = qualified + (nullable ? "?" : "");
                types.put(Identifiers.key(variable.IDENTIFIER().getText()), type);
            }
        return types;
    }

    private Invalid error(ParserRuleContext at, String message) {
        if(at==null)return new Invalid(sourceName+": "+message);
        return new Invalid(LocatedToken.source(at.getStart(), sourceName) + ":" + at.getStart().getLine() + ":"
                + (at.getStart().getCharPositionInLine() + 1) + ": " + message);
    }

    private Type type(ParserRuleContext at) {
        if (at instanceof ReturnTypeContext result) return result.VOID()!=null?Type.VOID:type(result.valueType());
        if (!(at instanceof ValueTypeContext value)) throw error(at,"Expected a value type.");
        Type result;
        if (value.IDENTIFIER()==null) {
            String spelling=Identifiers.key(value.getChild(0).getText());
            result=Arrays.stream(Type.values()).filter(t->Identifiers.key(t.bhash).equals(spelling)).findFirst().orElseThrow();
        } else {
            String name=Identifiers.key(value.IDENTIFIER().getText());
            if (CollectionTypes.builtin(name)) {
                int arity=CollectionTypes.ARITY.get(name);
                if (value.typeArguments()==null || value.typeArguments().valueType().size()!=arity)
                    throw error(at,"Wrong type argument count for "+name);
                var args=value.typeArguments().valueType().stream().map(this::type).toList();
                result=collection(name.equals("सरणी")?CollectionKind.ARRAY:name.equals("सूची")?CollectionKind.LIST:CollectionKind.MAP,args);
            } else {
                var found=classes.get(name);
                if (found==null) throw error(at,"Unknown type: "+value.getText());
                if (value.typeArguments()!=null) throw error(at,"Type does not accept type arguments: "+value.getText());
                if (analysis != null && !StandardLibrary.SOURCE_NAME.equals(LocatedToken.source(at.getStart(), "")))
                    analysis.sourceTypes.add(found);
                result=found.type;
            }
        }
        for(var child:value.children) {
            if(child instanceof ArraySuffixContext)result=array(result);
            else if(child instanceof NullableSuffixContext)result=nullable(result);
        }
        return result;
    }

    private String typeName(Type type) {
        if(type.nullable())return type.nullableBase.scalar()?(target==Target.JVM?"Object":"object"):typeName(type.nullableBase);
        if (type==Type.BUFFER) return "BhashRuntime.BBuffer";
        if (target==Target.CLR && type==Type.BYTE) return "byte";
        if (target==Target.CLR && type==Type.OBJECT) return "object";
        if (type.collection!=null) {
            String name=switch(type.collection) { case ARRAY -> "BArray"; case LIST -> "BList"; case MAP -> "BMap"; case BUFFER -> throw new IllegalStateException(); };
            return "BhashRuntime."+name+"<"+String.join(",",type.arguments.stream().map(this::genericTypeName).toList())+">";
        }
        if (target == Target.CLR && type == Type.BOOL) return "bool";
        if (target == Target.CLR && type == Type.TEXT) return "string";
        return type.java;
    }

    private String entryArgument(Function entry, String arguments) {
        return entry.parameters.isEmpty() ? "" : "new " + typeName(entry.parameters.get(0)) + "(" + arguments + ")";
    }

    private String program(ProgramContext program, boolean requireEntry) {
        collectClasses(program);
        functions.put(Identifiers.key("पढ़ो"), new ArrayList<>(List.of(new Function("BhashRuntime.readInteger", Type.INT, List.of(), null, Access.PUBLIC, false, null, true))));
        functions.put(Identifiers.key("पाठपढ़ो"), new ArrayList<>(List.of(new Function("BhashRuntime.readText", Type.TEXT, List.of(), null, Access.PUBLIC, false, null, true))));
        functions.put(Identifiers.key("लंबाई"), new ArrayList<>(List.of(new Function("BhashRuntime.length", Type.INT, List.of(Type.TEXT), null, Access.PUBLIC, false, null, true))));
        functions.put(Identifiers.key("अंश"), new ArrayList<>(List.of(new Function("BhashRuntime.slice", Type.TEXT, List.of(Type.TEXT,Type.INT,Type.INT), null, Access.PUBLIC, false, null, true))));
        functions.put(Identifiers.key("अंकपाठ"), new ArrayList<>(List.of(new Function("BhashRuntime.integerText", Type.TEXT, List.of(Type.INT), null, Access.PUBLIC, false, null, true))));
        functions.put(Identifiers.key("पूर्णांकपाठ"), new ArrayList<>(List.of(new Function("BhashRuntime.parseInteger", Type.INT, List.of(Type.TEXT), null, Access.PUBLIC, false, null, true))));
        functions.put(Identifiers.key("बड़ाअक्षर"), new ArrayList<>(List.of(new Function("BhashRuntime.upper", Type.TEXT, List.of(Type.TEXT), null, Access.PUBLIC, false, null, true))));
        functions.put(Identifiers.key("त्रुटि"), new ArrayList<>(List.of(new Function("BhashRuntime.fail", Type.VOID, List.of(Type.TEXT), null, Access.PUBLIC, false, null, true))));
        functions.put(Identifiers.key("यूटीएफ८बफ़र"), new ArrayList<>(List.of(new Function("BhashRuntime.encodeUtf8",Type.BUFFER,List.of(Type.TEXT),null,Access.PUBLIC,false,null,true))));
        functions.put(Identifiers.key("यूटीएफ८पाठ"), new ArrayList<>(List.of(new Function("BhashRuntime.decodeUtf8",Type.TEXT,List.of(Type.BUFFER),null,Access.PUBLIC,false,null,true))));
        int globalId=0;
        for (var declaration : program.functionDecl()) {
            String name = Identifiers.key(declaration.IDENTIFIER().getText());
            if (functions.containsKey(name) && functions.get(name).get(0).declaration == null) throw error(declaration,"Duplicate or reserved function: पढ़ो");
            if (declaration.block()==null) throw error(declaration,"A function requires a body.");
            var function = new Function("f" + globalId++, type(declaration.returnType()), parameters(declaration.parameters()),
                    null, Access.PUBLIC, false, declaration, true);
            addFunction(functions, name, function, declaration);
        }
        var entries = functions.get(Identifiers.key("मुख्य"));
        if (entries == null && requireEntry || entries != null && (entries.size()!=1 ||
            (entries.get(0).result != Type.VOID && !(entries.get(0).declaration.ASYNC()!=null && taskPayload(entries.get(0).result)==Type.VOID)) ||
            !(entries.get(0).parameters.isEmpty() || entries.get(0).parameters.equals(List.of(array(Type.TEXT))))))
            throw error(program, "Executable requires exactly one फलन मुख्य() -> शून्य or फलन मुख्य(तर्क: पाठ[]) -> शून्य.");
        var main=entries == null ? null : entries.get(0);
        if (target == Target.JVM) {
            output.append("public final class BhashProgram {\n");
            if(main!=null && classOrder.stream().anyMatch(ClassInfo::foreign)){
                output.append("public static void main(String[] args){int exit=0;try{BhashStandard.appSetArguments(args);").append(main.java)
                    .append('(').append(entryArgument(main,"args")).append(");}catch(RuntimeException|ExceptionInInitializerError e){Throwable f=bhashFailure(e);if(!(f instanceof BhashRuntime.BException || f instanceof ArithmeticException))throw e;BhashRuntime.report(f.getMessage());exit=1;}finally{try{dev.bhash.ffi.NativeModules.shutdownCurrent();}catch(dev.bhash.ffi.NativeModules.Failure e){BhashRuntime.report(e.getMessage());exit=1;}}if(exit!=0)System.exit(exit);}\n");
            }else if (main != null)
            output.append("public static void main(String[] args) { try { BhashStandard.appSetArguments(args); ").append(main.java)
                    .append('(').append(entryArgument(main, "args")).append("); } catch (RuntimeException | ExceptionInInitializerError e) { Throwable f=bhashFailure(e);")
                    .append(" if (!(f instanceof BhashRuntime.BException || f instanceof ArithmeticException)) throw e;")
                    .append(" BhashRuntime.report(f.getMessage()); System.exit(1); } }\n");
            output.append("private static Throwable bhashFailure(Throwable e) { while(e instanceof ExceptionInInitializerError && e.getCause()!=null) e=e.getCause(); return e; }\n");
            if (notebook != null) {
                var storage = notebookStorageClass();
                output.append("public static Class<?> notebookStorage() { ");
                if (storage == null) output.append("return Object.class; }\n");
                else output.append(storage.java).append(".bhashInitialize(); return ")
                        .append(storage.java).append(".class; }\n");
                output.append("public static String[] notebookFields() { return new String[]{");
                if (storage != null)
                    for (var field : storage.fields.values()) output.append('"').append(field.java).append("\",");
                output.append("}; }\npublic static Object notebookResult;\n")
                        .append("public static final java.util.Set<String> notebookInitialized = new java.util.HashSet<>();\n")
                        .append("public static void notebookRun() { ").append(main.java)
                        .append('(').append(entryArgument(main, "new String[0]")).append("); }\n");
            }
        } else {
            output.append("using System;\ninternal static class BhashProgram {\n");
            if(!browser && classOrder.stream().anyMatch(ClassInfo::foreign))output.append("private static int bhashMain(string[] args){int exit=0;try{BhashStandard.appSetArguments(args);").append(main.java)
                .append('(').append(entryArgument(main,"args")).append(");}catch(Exception e) when(bhashFailure(e) is BhashRuntime.BException || bhashFailure(e) is ArithmeticException){BhashRuntime.report(bhashFailure(e).Message);exit=1;}finally{try{BhashForeign.shutdownCurrent();}catch(BhashForeign.Failure e){BhashRuntime.report(e.Message);exit=1;}}return exit;}\n");
            else output.append("private static int bhashMain(string[] args) { try { BhashStandard.appSetArguments(args); ").append(main.java)
                    .append('(').append(entryArgument(main, "args")).append("); return 0; } catch (Exception e) when (bhashFailure(e) is BhashRuntime.BException || bhashFailure(e) is ArithmeticException) {")
                    .append(" BhashRuntime.report(bhashFailure(e).Message); return 1; } }\n");
            output.append("private static Exception bhashFailure(Exception e) { while(e is TypeInitializationException && e.InnerException!=null) e=e.InnerException; return e; }\n");
            var asyncStart=functions.get(AsyncSourceLowering.START);
            if(asyncStart!=null) {
                output.append("private static async System.Threading.Tasks.Task<int> bhashMainAsync(string[] args) { try { BhashStandard.appSetArguments(args); ")
                    .append(asyncStart.get(0).java).append('(').append(entryArgument(asyncStart.get(0), "args"))
                    .append("); while(").append(functions.get(AsyncSourceLowering.STEP).get(0).java)
                    .append("()) await System.Threading.Tasks.Task.Delay(1); return 0; } catch(Exception e) when(bhashFailure(e) is BhashRuntime.BException || bhashFailure(e) is ArithmeticException) { BhashRuntime.report(bhashFailure(e).Message); return 1; } }\n")
                    .append("public static void CancelAsync() { ").append(functions.get(AsyncSourceLowering.CANCEL).get(0).java).append("(); }\n");
            }else output.append("private static System.Threading.Tasks.Task<int> bhashMainAsync(string[] args) => System.Threading.Tasks.Task.FromResult(bhashMain(args)); public static void CancelAsync() {}\n");
        }
        for (var overloads : functions.values()) for (var function : overloads) if (function.declaration!=null) recover(() -> emitFunction(function));
        for (ClassInfo definition : classOrder) recover(() -> emitClass(definition));
        if (!diagnostics.isEmpty()) throw new Invalid(String.join("\n", diagnostics));
        for (int i=0;i<constructorId;i++) output.append(target==Target.JVM?"public static final class ":"public sealed class ").append("CtorTag").append(i).append(" {}\n");
        for (var factory:arrayFactories.values()) output.append(factory.code.replace("() ->",target==Target.JVM?"() ->":"() =>"));
        if(target==Target.CLR) {
            output.append("public static int Main(string[] args) { try { return bhashMain(args); } finally { ")
                .append(usesPythonRuntime?"BhashPython.shutdown();":"").append(" } }\n");
            output.append("public static async System.Threading.Tasks.Task<int> MainAsync(string[] args) { try { return await bhashMainAsync(args); } finally { ")
                .append(usesPythonRuntime?"BhashPython.shutdown();":"").append(" } }\n");
        }
        output.append("}\n");
        return usesPythonRuntime ? PYTHON_RUNTIME_HEADER + output : output.toString();
    }

    private String pythonCall(Function method, List<Expr> arguments) {
        String name = method.intrinsic;
        if (name.equals("pythonBarInline")) {
            return "BhashPython.pythonBarInline(" + pythonValue(arguments.get(0)) + ","
                + join(arguments.subList(1, arguments.size())) + ")";
        }
        if (name.equals("pythonBarPng")) {
            return "BhashPython.pythonBarPng(" + pythonValue(arguments.get(0)) + ","
                + join(arguments.subList(1, arguments.size())) + ")";
        }
        if (name.equals("pythonExcelRead")) {
            return "new " + method.result.java + "(BhashPython.pythonExcelRead(" + join(arguments) + "))";
        }
        if (name.equals("pythonExcelSum") || name.equals("pythonExcelFilterMinimum") || name.equals("pythonExcelWrite")) {
            String call = "BhashPython." + name + "(" + pythonValue(arguments.get(0)) + ","
                + join(arguments.subList(1, arguments.size())) + ")";
            return name.equals("pythonExcelWrite") ? call : "new " + method.result.java + "(" + call + ")";
        }
        if (name.equals("pythonDeclare")) {
            return "new " + method.result.java + "(BhashPython.pythonDeclare(" + join(arguments) + "))";
        }
        if (name.equals("pythonRelease")) {
            return "BhashPython.pythonRelease(" + pythonValue(arguments.get(0)) + ")";
        }
        if (name.startsWith("pythonBound")) {
            String call = "BhashPython." + name + "(" + pythonValue(arguments.get(0))
                + "," + arguments.get(1).java + "," + arguments.get(2).java
                + ",pythonObject" + (target==Target.JVM?"->":"=>") + "BhashRuntime.instance(pythonObject).pythonValue"
                + (arguments.size()==4?","+arguments.get(3).java:"") + ")";
            return name.startsWith("pythonBoundHandle") ? "new " + method.result.java + "(" + call + ")" : call;
        }
        return "BhashPython." + name + "(" + join(arguments) + ")";
    }

    private String pythonValue(Expr argument) {
        return "BhashRuntime.instance(" + argument.java + ").pythonValue";
    }

    private void emitForeignFunction(Function function) {
        var binding=function.foreign;var contract=binding.function();
        if(!binding.close())for(int i=0;i<function.parameters.size();i++){
            var type=function.parameters.get(i);String wire=contract.parameters().get(i).wire();
            if(wire.equals("i32") && type!=Type.INT && type!=Type.INT32 && (type.object==null || type.object.enumeration==null))
                throw error(function.declaration,"[BH8101] i32 requires an integer or a checked enum, not an arbitrary class.");
            if(wire.equals("handle") && (type.object==null || !type.object.foreign()))
                throw error(function.declaration,"[BH8101] Handle requires a declared foreign resource.");
        }
        if(browser){
            output.append("public ").append(function.shared?"static ":"").append(typeName(function.result)).append(' ').append(function.java).append('(');
            for(int i=0;i<function.parameters.size();i++){if(i>0)output.append(',');output.append(typeName(function.parameters.get(i))).append(" a").append(i);}
            output.append("){throw new BhashRuntime.Failure(\"[BH8103] Browser native bindings are unsupported.\");}\n");return;
        }
        boolean jvm=target==Target.JVM;String runtime=jvm?"dev.bhash.ffi.NativeModules":"BhashForeign",fence=jvm?"java.lang.ref.Reference.reachabilityFence":"GC.KeepAlive";
        if(binding.close()){
            output.append("public void ").append(function.java).append("(){try{").append(jvm?"foreignResource.close();":"BhashForeign.close(foreignResource);")
                .append("}catch(").append(runtime).append(".Failure error){throw new BhashRuntime.Failure(").append(jvm?"error.getMessage()":"error.Message")
                .append(");}finally{").append(fence).append("(this);}}\n");return;
        }
        String adapter=dev.bhash.ffi.ForeignJniGenerator.className(binding.module());
        output.append("public static ").append(typeName(function.result)).append(' ').append(function.java).append('(');
        var arguments=new ArrayList<String>();var kinds=new ArrayList<String>();
        for(int i=0;i<function.parameters.size();i++){
            if(i>0)output.append(',');var type=function.parameters.get(i);String value="a"+i;
            output.append(typeName(type)).append(' ').append(value);
            String wire=contract.parameters().get(i).wire();
            if(type.object!=null && type.object.enumeration!=null)value=jvm?"("+value+"==null?null:Long.valueOf("+value+".bcode))":"("+value+"==null?null:(object)"+value+".bcode)";
            else if(wire.equals("i32") && type!=Type.INT && type!=Type.INT32)throw error(function.declaration,"[BH8101] i32 wire requires an integer or enum.");
            else if(wire.equals("bytes"))value="BhashRuntime.foreignBytes("+value+")";
            else if(wire.equals("handle"))value="("+value+"==null?null:"+value+".foreignResource)";
            arguments.add(value);
            kinds.add(switch(wire){case "utf8"->"1";case "bytes"->"2";case "handle"->"3";default->"0";});
        }
        String wire=contract.result().wire();int kind=switch(wire){case "status+owned-utf8"->1;case "status+owned-bytes"->2;case "status+owned-handle"->3;default->0;};
        output.append("){").append(jvm?"Object":"object").append("[] keepAlive=new ").append(jvm?"Object":"object").append("[]{").append(String.join(",",java.util.stream.IntStream.range(0,function.parameters.size()).mapToObj(i->"a"+i).toList()))
            .append("};").append(runtime).append(".Value raw=null;try{raw=").append(runtime).append(".invoke(").append(adapter).append(jvm?".identity(),":".identity,")
            .append(adapter).append(jvm?"::binding,":".binding,").append(binding.module().functions().indexOf(contract)).append(",new int[]{").append(String.join(",",kinds))
            .append("},new ").append(jvm?"Object":"object").append("[]{").append(String.join(",",arguments)).append("},").append(kind).append(");\n");
        if(contract.result().errors().isEmpty()){
            output.append("if(raw.status!=0)throw new BhashRuntime.Failure(\"[BH8105] बाहरी संहिता ने असफल या अमान्य परिणाम दिया।\");\n");
            output.append(function.result==Type.VOID?"return;":"return "+foreignJavaValue(function.result,"raw",false,wire)+";");
        }else{
            var family=function.result.object;
            var success=family==null?null:family.methods.get(Identifiers.key("सफल"));var failure=family==null?null:family.methods.get(Identifiers.key("असफल"));
            if(family==null || !family.unionFamily() || success==null || failure==null || success.size()!=1 || failure.size()!=1)
                throw error(function.declaration,"[BH8101] Foreign Result requires मानक.परिणाम.");
            Type payload=success.get(0).parameters.get(0),errorType=failure.get(0).parameters.get(0);
            if(errorType.object==null || !errorType.object.record() || errorType.object.constructors.size()!=1)throw error(function.declaration,"[BH8101] Foreign Result error must be record(enum, पाठ).");
            var constructor=errorType.object.constructors.get(0);var types=constructor.parameters();
            if(types.size()!=2 || types.get(0).object==null || types.get(0).object.enumeration==null || types.get(1)!=Type.TEXT)throw error(function.declaration,"[BH8101] Foreign Result error must be record(enum, पाठ).");
            output.append("if(raw.status==0)return ").append(family.java).append('.').append(success.get(0).java).append('(')
                .append(foreignJavaValue(payload,"raw",wire.equals("status"),wire)).append(");\n");
            for(var mapping:contract.result().errors()){
                Long code=types.get(0).object.enumValues.get(Identifiers.key(mapping.code()));
                if(code==null)throw error(function.declaration,"[BH8101] Unknown foreign error code: "+mapping.code());
                output.append("if(raw.status==").append(mapping.status()).append(")return ").append(family.java).append('.').append(failure.get(0).java)
                    .append("(new ").append(errorType.java).append('(').append(types.get(0).java).append(".from(").append(code).append("L),")
                    .append(hostString(mapping.message())).append(",new ").append(constructor.tag).append("()));\n");
            }
            output.append("throw new BhashRuntime.Failure(\"[BH8105] बाहरी संहिता ने असफल या अमान्य परिणाम दिया।\");\n");
        }
        output.append("}catch(").append(runtime).append(".Failure error){throw new BhashRuntime.Failure(").append(jvm?"error.getMessage()":"error.Message")
            .append(");}finally{try{if(raw!=null && raw.resource!=null)raw.resource.releaseUnbound();}finally{").append(fence).append("(keepAlive);}}}\n");
    }
    private String foreignJavaValue(Type type,String raw,boolean unit,String wire){
        if(wire.equals("status+i32") && type!=Type.INT && type!=Type.INT32 && (type.object==null || type.object.enumeration==null))
            throw error(type.object==null?null:type.object.at(),"[BH8101] i32 result requires an integer or checked enum.");
        if(wire.equals("status+owned-handle") && (type.object==null || !type.object.foreign()))
            throw error(type.object==null?null:type.object.at(),"[BH8101] Handle result requires a declared foreign resource.");
        if(unit){if(type.object==null || !type.object.record() || !type.object.constructors.get(0).parameters().isEmpty())throw error(type.object==null?null:type.object.at(),"[BH8101] Status-only Result requires an empty unit record.");return "new "+type.java+"(new "+type.object.constructors.get(0).tag+"())";}
        if(type==Type.TEXT)return target==Target.JVM?"new String("+raw+".bytes,java.nio.charset.StandardCharsets.UTF_8)":"System.Text.Encoding.UTF8.GetString("+raw+".bytes)";
        if(type==Type.BUFFER)return "BhashRuntime.foreignBuffer("+raw+".bytes)";
        if(type==Type.REAL)return (target==Target.JVM?"Double.longBitsToDouble(":"BitConverter.Int64BitsToDouble(")+raw+".scalar)";
        if(type==Type.BOOL)return "("+raw+".scalar!=0)";
        if(type==Type.BYTE)return (target==Target.JVM?"(short)":"(byte)")+raw+".scalar";
        if(type==Type.INT32)return "(int)"+raw+".scalar";
        if(type.object!=null && type.object.enumeration!=null)return type.java+".from("+raw+".scalar)";
        if(type.object!=null && type.object.foreign())return "new "+type.java+"("+raw+".resource)";
        if(type==Type.INT)return raw+".scalar";
        throw error(type.object==null?null:type.object.at(),"[BH8101] Unsupported foreign result conversion.");
    }
    private void emitFunction(Function function) {
        if(function.intrinsic!=null)return;
        if(function.foreign!=null){emitForeignFunction(function);return;}
        nonNullBindings.clear();
        var declaration = function.declaration;
        notebookDisplay = declaration.IDENTIFIER().getText().equals(notebookDisplayFunction);
        currentClass = function.owner;
        currentStatic = function.shared;
        asyncBody=declaration.ASYNC()!=null;
        returnType = asyncBody?taskPayload(function.result):function.result;
        if(asyncBody && returnType==null)throw error(declaration,"असमकालिक फलन के लिए कार्यफल प्रकार चाहिए।");
        scopes.push(new HashMap<>());
        if (function.owner == null) output.append("static ");
        else {
            if (target == Target.JVM && function.overriding) output.append("@Override ");
            output.append(accessName(function.access)).append(' ');
            if (function.shared) output.append("static ");
            if (target == Target.CLR && !function.shared && function.access != Access.PRIVATE) output.append(function.overriding ? "override " : "virtual ");
        }
        output.append(typeName(function.result)).append(' ').append(function.java).append('(');
        emitParameters(declaration.parameters(), function.parameters);
        output.append(") {\n");
        String notebookBinding = notebook == null ? null : notebook.initializers().get(declaration.IDENTIFIER().getText());
        if (notebookBinding != null) {
            var storage = notebookStorageClass();
            var field = field(storage, notebookBinding);
            var parameter = declaration.parameters().parameter(0);
            output.append(storage.java).append('.').append(field.java).append(" = ")
                    .append(find(parameter.IDENTIFIER().getText()).java).append(";\n")
                    .append("notebookInitialized.add(\"").append(field.java).append("\");\n");
        }
        if(function.owner!=null && function.shared)output.append(function.owner.java).append(".bhashInitialize();\n");
        int errorsBeforeBody = diagnostics.size();
        var flow = statements(declaration.block());
        if (diagnostics.size() == errorsBeforeBody && returnType != Type.VOID && flow.contains(Flow.NORMAL))
            throw error(declaration, "Function must return " + returnType.bhash + " on every path.");
        output.append("}\n");
        scopes.pop();
        currentClass = null;
        currentStatic = false;
        asyncBody=false;
        notebookDisplay=false;
    }

    private List<Type> parameters(ParametersContext parameters) {
        return parameters == null ? List.of() : parameters.parameter().stream().map(p -> type(p.valueType())).toList();
    }

    private Access access(VisibilityContext visibility) {
        if (visibility == null || visibility.PUBLIC() != null) return Access.PUBLIC;
        return visibility.PRIVATE() != null ? Access.PRIVATE : Access.PROTECTED;
    }

    private String accessName(Access access) { return access.name().toLowerCase(Locale.ROOT); }

    private void addFunction(Map<String,List<Function>> map, String name, Function function, ParserRuleContext at) {
        var overloads=map.computeIfAbsent(Identifiers.key(name),k->new ArrayList<>());
        if (overloads.stream().anyMatch(f->f.parameters.equals(function.parameters)))
            throw error(at,"Duplicate function signature (return types do not distinguish overloads): " + name);
        if(strict(at)&&overloads.stream().anyMatch(f->f.parameters.stream().map(Type::nonNull).toList().equals(function.parameters.stream().map(Type::nonNull).toList())))
            throw error(at,"Overloads cannot differ only by nullability: "+name);
        overloads.add(function);
    }
    private String slot(String name,List<Type> signature) {
        String key=Identifiers.key(name)+signature.stream().map(t->t.java).toList();
        return slots.computeIfAbsent(key,k->"m"+methodId++);
    }
    private void collectClasses(ProgramContext program) {
        exceptionClass.state=2;
        exceptionClass.fields.put(Identifiers.key("संदेश"),new Field("bmessage",Type.TEXT,false,Access.PUBLIC,exceptionClass,null,false));
        exceptionClass.constructors.add(new Constructor(List.of(),Access.PUBLIC,null,null));
        exceptionClass.constructors.add(new Constructor(List.of(Type.TEXT),Access.PUBLIC,null,null));
        classes.put(Identifiers.key("अपवाद"),exceptionClass);
        for (var declaration : program.classDecl()) {
            String name = declaration.IDENTIFIER().getText();
            var definition = new ClassInfo(name, "C" + classes.size(), declaration);
            if (classes.putIfAbsent(Identifiers.key(name), definition) != null) throw error(declaration, "Duplicate class: " + name);
        }
        for (var declaration:program.enumDecl()) {
            var definition=new ClassInfo(declaration.IDENTIFIER().getText(),"C"+classes.size(),null);
            definition.enumeration=declaration;
            if (classes.putIfAbsent(Identifiers.key(definition.spelling),definition)!=null) throw error(declaration,"Duplicate type: "+definition.spelling);
        }
        for (var declaration : program.interfaceDecl()) {
            String name=declaration.IDENTIFIER().getText();
            var definition=new ClassInfo(name,"C"+classes.size(),null,declaration);
            if (classes.putIfAbsent(Identifiers.key(name),definition)!=null) throw error(declaration,"Duplicate type: " + name);
        }
        for (ClassInfo definition : classes.values()) {
            if (definition==exceptionClass || definition.enumeration!=null) continue;
            if (!definition.isInterface() && definition.declaration.EXTENDS() != null) {
                String name = definition.declaration.valueType().getText();
                definition.parent = classes.get(Identifiers.key(name));
                if (definition.parent == null) throw error(definition.at(), "Unknown base class: " + name);
                if (definition.parent.record() || definition.parent.enumeration!=null) throw error(definition.at(),"Cannot extend a record or enum.");
                if (definition.parent.foreign()) throw error(definition.at(),"[BH8101] External resource types cannot be extended.");
                if(definition.parent.unionCase() || definition.parent.unionFamily()&&!definition.unionCase())throw error(definition.at(),"[BH3301] विकल्पसमूह बन्द है। — A union cannot be extended outside its declared cases.");
                if (definition.parent.isInterface()) throw error(definition.at(),"Use पालन to implement an interface.");
            }
            TypeListContext list=definition.isInterface()?definition.contract.typeList():definition.declaration.typeList();
            if (list!=null) for (var entry:list.valueType()) {
                Type contract=type(entry);
                if(contract.nullable())throw error(entry,"An implemented interface must be non-null.");
                if (contract.object==null || !contract.object.isInterface()) throw error(entry,"Expected an interface type.");
                if (definition.contracts.contains(contract.object)) throw error(entry,"Duplicate interface.");
                definition.contracts.add(contract.object);
            }
        }
        for (ClassInfo definition : classes.values()) orderClass(definition);
        for (ClassInfo definition : classOrder) {
            if (definition.enumeration!=null) { collectEnum(definition); continue; }
            if (definition.record()) { collectRecord(definition); continue; }
            if (definition.isInterface()) {
                for (var declaration:definition.contract.functionDecl()) {
                    if (declaration.block()!=null) throw error(declaration,"Interface methods have signatures only; end with ';'.");
                    String name=Identifiers.key(declaration.IDENTIFIER().getText());
                    var signature=parameters(declaration.parameters());
                    var result=type(declaration.returnType());
                    for (var inherited:methods(definition,name))
                        if (inherited.parameters.equals(signature) && inherited.result!=result) throw error(declaration,"Interface method return types conflict.");
                    addFunction(definition.methods,name,new Function(slot(name,signature),result,signature,definition,Access.PUBLIC,false,declaration,false),declaration);
                }
                // Also check incompatible signatures arriving from two parent interfaces.
                for (String name:methodNames(definition)) methods(definition,name);
                continue;
            }
            for (var member : definition.declaration.classMember()) {
                Access access = access(member.visibility());
                boolean shared=member.STATIC()!=null;
                if (member.fieldDecl() != null) {
                    var declaration = member.fieldDecl();
                    String name = Identifiers.key(declaration.IDENTIFIER().getText());
                    if (definition.fields.containsKey(name) || definition.methods.containsKey(name)
                            || field(definition.parent, name) != null || !methods(definition.parent, name).isEmpty())
                        throw error(member, "Duplicate or hidden member: " + declaration.IDENTIFIER().getText());
                    // Notebook slots are initialized by the worker after prior cell values are restored.
                    boolean notebookSlot = shared && definition == notebookStorageClass();
                    if (shared && declaration.CONST() != null && declaration.expression() == null && !notebookSlot)
                        throw error(declaration, "An immutable field requires an initializer.");
                    var declaredType=type(declaration.valueType());
                    if(strict(declaration)&&shared&&!notebookSlot&&declaration.expression()==null&&!declaredType.nullable()&&declaredType.reference())
                        throw error(declaration,"Non-null field requires an initializer: "+name);
                    definition.fields.put(name, new Field("p" + fieldId++, type(declaration.valueType()),
                            declaration.LET() != null, access, definition, declaration,shared));
                } else if (member.constructorDecl() != null) {
                    if (shared) throw error(member,"Static constructors are not supported.");
                    var declaration = member.constructorDecl();
                    var signature=parameters(declaration.parameters());
                    if (definition.constructors.stream().anyMatch(c->c.parameters.equals(signature))) throw error(member,"Duplicate constructor signature.");
                    definition.constructors.add(new Constructor(signature, access, declaration,"CtorTag"+constructorId++));
                } else {
                    var declaration = member.functionDecl();
                    if (declaration.block()==null && !(declaration.start instanceof LocatedToken token && token.foreign()!=null)) throw error(declaration,"A class method requires a body.");
                    String name = Identifiers.key(declaration.IDENTIFIER().getText());
                    if (definition.fields.containsKey(name) || field(definition.parent, name) != null)
                        throw error(member, "Duplicate or hidden member: " + declaration.IDENTIFIER().getText());
                    var signature = parameters(declaration.parameters());
                    Function parent = methods(definition.parent,name).stream().filter(f->f.parameters.equals(signature)).findFirst().orElse(null);
                    boolean overriding = member.OVERRIDE() != null;
                    if (overriding && (shared || parent!=null && parent.shared)) throw error(member,"Static methods cannot override or be overridden.");
                    if (overriding && parent == null) {
                        if (!methods(definition.parent,name).isEmpty()) throw error(member,"Override must preserve parameter and return types exactly.");
                        throw error(member,"Override requires an inherited non-private method.");
                    }
                    if (overriding && parent.access == Access.PRIVATE) throw error(member,"Override requires an inherited non-private method.");
                    if (parent != null && !overriding) throw error(member, "Inherited method requires अधिलेखन; static hiding is not supported.");
                    Type result = type(declaration.returnType());
                    if (parent != null && parent.result != result) throw error(member, "Override must preserve parameter and return types exactly.");
                    if (parent != null && access.ordinal() < parent.access.ordinal()) throw error(member, "Override cannot narrow access.");
                    addFunction(definition.methods,name,new Function(slot(name,signature),result,signature,definition,access,overriding,declaration,shared),member);
                }
            }
            if (definition.constructors.isEmpty()) definition.constructors.add(new Constructor(List.of(), Access.PUBLIC, null,"CtorTag"+constructorId++));
        }
        for (ClassInfo definition:classOrder) if (!definition.isInterface()) validateContracts(definition);
    }
    private Set<String> methodNames(ClassInfo definition) {
        var names=new LinkedHashSet<String>();
        if (definition==null) return names;
        names.addAll(definition.methods.keySet());
        names.addAll(methodNames(definition.parent));
        for (var contract:definition.contracts) names.addAll(methodNames(contract));
        return names;
    }
    private void validateContracts(ClassInfo definition) {
        for (var contract:definition.contracts) for (String name:methodNames(contract)) for (Function required:methods(contract,name)) {
            Function actual=methods(definition,name).stream().filter(f->!f.owner.isInterface() && f.parameters.equals(required.parameters)).findFirst().orElse(null);
            if (actual==null || actual.shared || actual.access!=Access.PUBLIC || actual.result!=required.result&&!(required.result.nullable()&&!actual.result.scalar()&&required.result.nonNull()==actual.result))
                throw error(definition.at(),"Class must implement public interface method with exact types: " + name);
        }
    }
    private void orderClass(ClassInfo definition) {
        if (definition.state == 1) throw error(definition.at(), "Inheritance cycle detected.");
        if (definition.state == 2) return;
        definition.state = 1;
        if (definition.parent != null) orderClass(definition.parent);
        for (ClassInfo contract:definition.contracts) orderClass(contract);
        definition.state = 2;
        classOrder.add(definition);
    }
    private Field field(ClassInfo definition, String name) {
        for (; definition != null; definition = definition.parent) {
            var field = definition.fields.get(Identifiers.key(name));
            if (field != null) return field;
        }
        return null;
    }
    private List<Function> methods(ClassInfo definition, String name) {
        if (definition==null) return List.of();
        var found=new ArrayList<Function>(definition.methods.getOrDefault(Identifiers.key(name),List.of()));
        var inherited=new ArrayList<Function>(methods(definition.parent,name));
        // Classes obtain interface contracts through validation, never callable placeholder methods.
        if (definition.isInterface()) for (ClassInfo contract:definition.contracts) inherited.addAll(methods(contract,name));
        for (Function f:inherited) {
            Function existing=found.stream().filter(m->m.parameters.equals(f.parameters)).findFirst().orElse(null);
            if (existing==null) found.add(f);
            else if (definition.isInterface() && existing.result!=f.result) throw error(definition.at(),"Interface method return types conflict.");
        }
        return found;
    }
    private boolean subclass(ClassInfo child, ClassInfo parent) {
        if (child==null || parent==null) return false;
        if (child==parent || subclass(child.parent,parent)) return true;
        for (var contract:child.contracts) if (subclass(contract,parent)) return true;
        return false;
    }
    private Function select(ParserRuleContext at,List<Function> candidates,List<Expr> args,String name) {
        if (candidates.isEmpty()) throw error(at,"Undefined method or function: " + name);
        var applicable=candidates.stream().filter(f->applicable(f.parameters,args)).toList();
        if (applicable.isEmpty()) {
            if (candidates.stream().noneMatch(f->f.parameters.size()==args.size())) throw error(at,"Wrong argument count for " + name + ".");
            throw error(at,"Expected matching argument types for " + name + ".");
        }
        var best=applicable.stream().filter(f->applicable.stream().allMatch(g->moreSpecific(f.parameters,g.parameters))).toList();
        if (best.size()!=1) throw error(at,"Ambiguous overload: " + name);
        return best.get(0);
    }
    private boolean applicable(List<Type> parameters,List<Expr> args) {
        if (parameters.size()!=args.size()) return false;
        for (int i=0;i<args.size();i++) if (!compatible(parameters.get(i),args.get(i).type)) return false;
        return true;
    }
    private boolean moreSpecific(List<Type> left,List<Type> right) {
        for (int i=0;i<left.size();i++) if (!compatible(right.get(i),left.get(i))) return false;
        return true;
    }
    private Constructor selectConstructor(ParserRuleContext at,ClassInfo owner,List<Expr> args) {
        var candidates=owner.constructors.stream().filter(c->applicable(c.parameters,args)).toList();
        if (candidates.isEmpty()) {
            if (owner.constructors.stream().noneMatch(c->c.parameters.size()==args.size())) throw error(at,"Wrong argument count for constructor.");
            throw error(at,"Expected matching constructor argument types.");
        }
        var best=candidates.stream().filter(c->candidates.stream().allMatch(d->moreSpecific(c.parameters,d.parameters))).toList();
        if (best.size()!=1) throw error(at,"Ambiguous constructor overload.");
        return best.get(0);
    }
    private String constructorArguments(List<Expr> args,List<Type> signature) {
        var parts=new ArrayList<String>();
        for(int i=0;i<args.size();i++) parts.add("(("+typeName(signature.get(i))+")("+args.get(i).java+"))");
        return String.join(",",parts);
    }

    private String constructorCallArguments(List<Expr> args,Constructor constructor) {
        String values=constructorArguments(args,constructor.parameters);
        if (constructor.tag==null) return values;
        return values+(values.isEmpty()?"":",")+"(("+constructor.tag+")null)";
    }

    private boolean compatible(Type expected, Type actual) {
        if(expected.nullable())return actual==Type.NULL||compatible(expected.nonNull(),actual.nonNull());
        if(actual.nullable())return !strictNulls&&compatible(expected,actual.nonNull());
        if(strictNulls&&actual==Type.NULL)return expected==Type.NULL;
        return expected == actual || (expected==Type.OBJECT && actual!=Type.VOID) || (expected.reference() && actual==Type.NULL)
                || (expected.object != null && subclass(actual.object,expected.object));
    }

    private void checkAccess(ParserRuleContext at, ClassInfo owner, Access access, Expr receiver) {
        if (access == Access.PUBLIC || currentClass == owner) return;
        if (access == Access.PROTECTED && currentClass != null && subclass(currentClass, owner)
                && (receiver.typeReceiver || receiver.base || subclass(receiver.type.object, currentClass))) return;
        throw error(at, "Member is not accessible (" + accessName(access) + ").");
    }

    private void emitParameters(ParametersContext parameters, List<Type> types) {
        if (parameters == null) return;
        int index = 0;
        for (var parameter : parameters.parameter()) {
            if (index > 0) output.append(',');
            var binding = declare(parameter, parameter.IDENTIFIER().getText(), types.get(index++), false);
            output.append(target == Target.JVM ? "final " : "").append(typeName(binding.type)).append(' ').append(binding.java);
        }
    }

    private void emitClass(ClassInfo definition) {
        if (definition.enumeration!=null) { emitEnum(definition); return; }
        if (definition.record()) { emitRecord(definition); return; }
        currentClass = definition;
        if (definition.isInterface()) {
            output.append(target==Target.JVM?"static interface ":"public interface ").append(definition.java);
            if (!definition.contracts.isEmpty()) output.append(target==Target.JVM?" extends ":" : ")
                    .append(String.join(",",definition.contracts.stream().map(c->c.java).toList()));
            output.append(" {\n");
            for (var overloads:definition.methods.values()) for (Function method:overloads) {
                output.append(typeName(method.result)).append(' ').append(method.java).append('(');
                for (int i=0;i<method.parameters.size();i++) {
                    if(i>0) output.append(',');
                    output.append(typeName(method.parameters.get(i))).append(" a").append(i);
                }
                output.append(");\n");
            }
            output.append("}\n"); currentClass=null; return;
        }
        output.append(target == Target.JVM ? (definition.unionFamily()?"static abstract class ":definition.unionCase()?"static final class ":"static class ") : (definition.unionFamily()?"public abstract class ":definition.unionCase()?"public sealed class ":"public class ")).append(definition.java);
        if (definition.parent != null) output.append(target == Target.JVM ? " extends " : " : ").append(definition.parent.java);
        else if(definition.unionFamily())output.append(target==Target.JVM?" extends BhashRuntime.BRecord":" : BhashRuntime.BRecord");
        if (!definition.contracts.isEmpty()) output.append(target==Target.JVM?" implements ":definition.parent==null?" : ":",")
                .append(String.join(",",definition.contracts.stream().map(c->c.java).toList()));
        output.append(" {\n");
        if (definition.opaquePython()) {
            output.append(target==Target.JVM?"private Object pythonValue; private ":"internal object pythonValue; internal ").append(definition.java)
                .append(target==Target.JVM?"(Object value) { pythonValue = value; }\n":"(object value) { pythonValue = value; }\n");
        }
        if(!browser && definition.foreign())output.append("public ").append(target==Target.JVM?"dev.bhash.ffi.NativeModules":"BhashForeign").append(".Resource foreignResource; public ")
            .append(definition.java).append('(').append(target==Target.JVM?"dev.bhash.ffi.NativeModules":"BhashForeign").append(".Resource value){foreignResource=value;value.bind(this);}\n");
        Map<Field, String> initializers = new LinkedHashMap<>();
        Map<Field, String> staticInitializers = new LinkedHashMap<>();
        for (Field field : definition.fields.values()) recover(() -> {
            currentClass = definition; currentStatic=field.shared;
            Expr value;
            if (field.declaration.expression() == null) value = new Expr(field.type,defaultValue(field.type));
            else {
                fieldInitializer = true;
                value = visit(field.declaration.expression());
                fieldInitializer = false;
                require(field.declaration, field.type, value.type);
            }
            output.append(accessName(field.access)).append(' ');
            if (field.shared) output.append("static ");
            if (!field.mutable && !field.shared) output.append(target == Target.JVM ? "final " : "readonly ");
            output.append(typeName(field.type)).append(' ').append(field.java);
            if (field.shared) staticInitializers.put(field,value.java);
            output.append(";\n");
            if (!field.shared && (field.mutable || field.declaration.expression()!=null)) initializers.put(field, value.java);
        });
        // Bhash owns initialization, rather than inheriting incompatible JVM/CLR
        // failed-class wrappers, constant inlining, and beforefieldinit behavior.
        output.append("private static int bhashInitState; private static BhashRuntime.BException bhashInitFailure;\n")
            .append("public static ").append(target==Target.JVM?"boolean":"bool").append(" bhashInitialize() {")
            .append("if(bhashInitState==2 || bhashInitState==1)return true; if(bhashInitState==3)throw bhashInitFailure; bhashInitState=1; try {\n");
        if(definition.parent!=null && definition.parent.declaration!=null)output.append(definition.parent.java).append(".bhashInitialize();\n");
        for(var initializer:staticInitializers.entrySet())output.append(initializer.getKey().java).append('=').append(initializer.getValue()).append(";\n");
        output.append("bhashInitState=2; return true; } catch(BhashRuntime.BException failure){bhashInitFailure=failure; bhashInitState=3; throw failure;} }\n");
        for(var field:staticInitializers.keySet()){
            String notebookGuard = definition == notebookStorageClass()
                    ? "if(!notebookInitialized.contains(\"" + field.java
                        + "\")) throw new BhashRuntime.Failure(\"Notebook binding used before initialization.\");"
                    : "";
            output.append("public static ").append(typeName(field.type)).append(" bhashGet_").append(field.java)
                .append("(){bhashInitialize();").append(notebookGuard).append("return ").append(field.java).append(";}\n");
            if(field.mutable)output.append("public static void bhashSet_").append(field.java).append('(').append(typeName(field.type))
                .append(" value){bhashInitialize();").append(notebookGuard).append(field.java).append("=value;}\n");
        }
        currentStatic=false;
        for (Constructor constructor:definition.constructors) recover(() -> emitConstructor(definition,constructor,initializers));
        for (var overloads:definition.methods.values()) for (Function method:overloads) recover(() -> emitFunction(method));
        if(definition.unionCase())output.append(target==Target.JVM?"protected Object[] dataFields(){return new Object[]{":"protected override object[] dataFields(){return new object[]{")
            .append(String.join(",",definition.fields.values().stream().filter(f->!f.shared).map(Field::java).toList())).append("};}\n");
        output.append("}\n");
        currentClass = null;
    }

    private void emitConstructor(ClassInfo definition, Constructor constructor, Map<Field, String> initializers) {
        nonNullBindings.clear();
        currentClass = definition;
        returnType = Type.VOID;
        var declaration = constructor.declaration;
        ParserRuleContext at = declaration == null ? definition.declaration : declaration;
        scopes.push(new HashMap<>());
        output.append(accessName(constructor.access)).append(' ').append(definition.java).append('(');
        emitParameters(declaration == null ? null : declaration.parameters(), constructor.parameters);
        if (!constructor.parameters.isEmpty()) output.append(',');
        output.append(constructor.tag).append(" _constructorTag)");
        baseArguments = true;
        List<Expr> arguments = declaration == null ? List.of() : arguments(declaration.arguments());
        baseArguments = false;
        if (definition.parent == null) {
            if (declaration != null && declaration.BASE() != null) throw error(at, "A base initializer requires a parent class.");
        } else {
            Constructor parent = selectConstructor(at,definition.parent,arguments);
            if (analysis != null) analysis.baseConstructors.put(constructor,parent);
            if (parent.access == Access.PRIVATE) throw error(at, "Base constructor is not accessible (private).");
            checkArguments(at, arguments, parent.parameters, "base constructor");
            if (target == Target.CLR) output.append(" : base(").append(constructorCallArguments(arguments,parent)).append(')');
        }
        output.append(" {\n");
        if (definition.parent != null && target == Target.JVM) output.append("super(").append(constructorCallArguments(arguments,selectConstructor(at,definition.parent,arguments))).append(");\n");
        for (var initializer : initializers.entrySet()) output.append("this.").append(initializer.getKey().java)
                .append('=').append(initializer.getValue()).append(";\n");
        constructorBody = true;
        constructorFields.clear();
        if (declaration != null) statements(declaration.block());
        constructorBody = false;
        ConstructorInitialization.check(at, declaration==null?null:declaration.block(), definition, constructorFields,
                (where,message)->error(where,message));
        output.append("}\n");
        scopes.pop();
    }

    private void checkArguments(ParserRuleContext at, List<Expr> arguments, List<Type> parameters, String name) {
        if (arguments.size() != parameters.size()) throw error(at, "Wrong argument count for " + name + ".");
        for (int i = 0; i < arguments.size(); i++) require(at, parameters.get(i), arguments.get(i).type);
    }

    private Binding declare(ParserRuleContext at, String spelling, Type type, boolean mutable) {
        var binding = new Binding("v" + variableId++, type, mutable);
        var previous = scopes.peek().putIfAbsent(Identifiers.key(spelling), binding);
        if (previous != null) {
            var origin = bindingOrigins.get(previous);
            String detail = origin == null ? "" : " matches " + Identifiers.describe(origin.spelling())
                    + " at " + LocatedToken.source(origin.token(),sourceName) + ":" + origin.token().getLine()
                    + ":" + (origin.token().getCharPositionInLine()+1);
            throw error(at, "Duplicate binding: " + Identifiers.describe(spelling) + detail);
        }
        bindingOrigins.put(binding, new BindingOrigin(spelling, at.start));
        if (analysis != null) analysis.bindings.put(at, binding);
        return binding;
    }

    private Binding find(String name) {
        for (var scope : scopes) {
            var binding = scope.get(Identifiers.key(name));
            if (binding != null) return binding;
        }
        return null;
    }

    /** Recover only at independent statement/body boundaries. Declaration graph failures
     * remain fatal: continuing with an inconsistent type graph would invent diagnostics. */
    private boolean recover(Runnable action) {
        if (diagnostics.size() >= MAX_DIAGNOSTICS) return false;
        int length = output.length();
        var savedScopes = scopes.stream().map(HashMap::new).toList();
        var savedBreaks = new ArrayList<>(breakTargets);
        var savedCaught = new ArrayList<>(caughtExceptions);
        var savedFinally = new ArrayList<>(finallyContexts);
        var savedClass = currentClass; var savedReturn = returnType;
        boolean savedStatic=currentStatic, savedField=fieldInitializer, savedBase=baseArguments, savedConstructor=constructorBody;
        int savedLoop=loopDepth;
        try { action.run(); return true; }
        catch (Invalid invalid) {
            if (diagnostics.size() < MAX_DIAGNOSTICS) diagnostics.add(invalid.getMessage());
            output.setLength(length);
            scopes.clear(); scopes.addAll(savedScopes);
            breakTargets.clear(); breakTargets.addAll(savedBreaks);
            caughtExceptions.clear(); caughtExceptions.addAll(savedCaught);
            finallyContexts.clear(); finallyContexts.addAll(savedFinally);
            currentClass=savedClass; returnType=savedReturn; currentStatic=savedStatic;
            fieldInitializer=savedField; baseArguments=savedBase; constructorBody=savedConstructor; loopDepth=savedLoop;
            return false;
        }
    }

    private EnumSet<Flow> statements(BlockContext block) { return statements(block.statement()); }

    private EnumSet<Flow> statements(List<StatementContext> statements) {
        var result = EnumSet.of(Flow.NORMAL);
        for (var statement : statements) {
            if (diagnostics.size() >= MAX_DIAGNOSTICS) break;
            if (!result.remove(Flow.NORMAL)) {
                diagnostics.add(error(statement, "Unreachable statement.").getMessage());
                break;
            }
            var flow = new java.util.concurrent.atomic.AtomicReference<>(EnumSet.of(Flow.NORMAL));
            boolean valid = recover(() -> flow.set(statement(statement)));
            result.addAll(flow.get());
            // Preserve a well-typed declaration after a bad initializer to avoid spurious
            // undefined-binding errors in subsequent statements. No output is emitted on errors.
            if (!valid && statement.variableDecl()!=null && !scopes.isEmpty()) {
                var d = statement.variableDecl();
                try { scopes.peek().putIfAbsent(Identifiers.key(d.IDENTIFIER().getText()),
                    new Binding("invalid", type(d.valueType()), d.LET()!=null)); }
                catch (Invalid ignored) { /* Unknown declared types cannot be recovered safely. */ }
            }
        }
        return result;
    }

    private EnumSet<Flow> block(BlockContext block) {
        scopes.push(new HashMap<>());
        output.append("{\n");
        var result = statements(block);
        output.append("}\n");
        scopes.pop();
        return result;
    }

    private EnumSet<Flow> statement(StatementContext statement) {
        boolean previous=strictNulls;strictNulls=strict(statement);
        try { return statementBody(statement); } finally { strictNulls=previous; }
    }
    private EnumSet<Flow> statementBody(StatementContext statement) {
        if (statement.variableDecl() != null) {
            var declaration = statement.variableDecl();
            var value = visit(declaration.expression());
            var declaredType = type(declaration.valueType());
            require(declaration, declaredType, value.type);
            var binding = declare(declaration, declaration.IDENTIFIER().getText(), declaredType, declaration.LET() != null);
            if(strictNulls&&declaredType.nullable()&&!value.type.nullable()&&value.type!=Type.NULL)nonNullBindings.put(binding,declaredType.nonNull());
            output.append(binding.mutable || target == Target.CLR ? "" : "final ").append(typeName(declaredType)).append(' ')
                    .append(binding.java).append('=').append(value.java).append(";\n");
        } else if (statement.assignment() != null) {
            var assignment = statement.assignment();
            Expr destination;assignmentTarget=assignment.postfix().postfixPart().isEmpty();
            try { destination=visit(assignment.postfix()); } finally { assignmentTarget=false; }
            if (destination.location == null) throw error(assignment, "Assignment requires a variable or field.");
            if (!destination.location.mutable) throw error(assignment, "Cannot assign to an immutable binding or field.");
            var value = visit(assignment.expression());
            require(assignment, destination.type, value.type);
            // Writes invalidate earlier proofs, even when the new expression looks non-null.
            for(var read:nonNullBindings.keySet().stream().filter(b->b.java.equals(destination.java)).toList())nonNullBindings.remove(read);
            var assigned=find(assignment.postfix().getText());
            if(strictNulls&&assigned!=null&&assigned.type.nullable()&&!value.type.nullable()&&value.type!=Type.NULL)nonNullBindings.put(assigned,assigned.type.nonNull());
            if (destination.location.setter!=null) output.append(destination.location.setter).append(value.java).append(");\n");
            else output.append(destination.java).append('=').append(value.java).append(";\n");
        } else if (statement.resourceStatement()!=null) {
            var resource=statement.resourceStatement();
            var value=visit(resource.expression());var parameter=resource.parameter();var declared=type(parameter.valueType());
            require(resource,declared,value.type);
            if(strictNulls&&declared.nullable())throw error(resource,"यह मान रिक्त हो सकता है; संसाधन से पहले रिक्त जाँचें।");
            if(declared.object==null)throw error(resource,"संसाधन requires an object with बंदकरो() -> शून्य.");
            scopes.push(new HashMap<>());
            var binding=declare(parameter,parameter.IDENTIFIER().getText(),declared,false);
            var close=callMethod(resource,new Expr(declared,binding.java),"बंदकरो",List.of());
            if(resource.ASYNC()!=null) {
                if(!asyncBody || close.type.nullable() || taskPayload(close.type)!=Type.VOID)throw error(resource,"असमकालिक संसाधन के बंदकरो() का परिणाम कार्यफल<शून्य> होना चाहिए।");
            }else require(resource,Type.VOID,close.type);
            output.append("{ ").append(typeName(declared)).append(' ').append(binding.java).append("=BhashRuntime.instance((").append(typeName(declared)).append(")(").append(value.java).append(")); try ");
            var flow=block(resource.block());
            output.append(" finally { ").append(close.java).append("; } }\n");
            scopes.pop();return flow;
        } else if (statement.tryStatement()!=null) {
            return tryStatement(statement.tryStatement());
        } else if (statement.THROW()!=null) {
            Expr value;
            if (statement.expression()==null) {
                if (caughtExceptions.isEmpty()) throw error(statement,"Bare फेंको requires an enclosing पकड़ो.");
                var binding=caughtExceptions.peek(); value=new Expr(binding.type,binding.java);
            } else value=visit(statement.expression());
            if(strictNulls&&value.type.nullable())throw error(statement,"यह मान रिक्त हो सकता है; फेंको से पहले रिक्त जाँचें।");
            if (value.type.object==null || !subclass(value.type.object,exceptionClass))
                throw error(statement,"फेंको requires an अपवाद instance.");
            output.append("throw BhashRuntime.instance(").append(value.java).append(");\n");
            return EnumSet.of(Flow.THROW);
        } else if (statement.ifStatement() != null) {
            return ifStatement(statement.ifStatement());
        } else if (statement.switchStatement() != null) {
            var before=new HashMap<>(nonNullBindings);nonNullBindings.clear();
            try{return switchStatement(statement.switchStatement());}finally{nonNullBindings.clear();nonNullBindings.putAll(before);nonNullBindings.keySet().removeIf(Binding::mutable);}
        } else if (statement.foreachStatement()!=null) {
            var before=new HashMap<>(nonNullBindings);nonNullBindings.keySet().removeIf(Binding::mutable);
            try{return foreachStatement(statement.foreachStatement());}finally{nonNullBindings.clear();nonNullBindings.putAll(before);nonNullBindings.keySet().removeIf(Binding::mutable);}
        } else if (statement.whileStatement() != null) {
            var loop = statement.whileStatement();
            nonNullBindings.keySet().removeIf(Binding::mutable);
            var beforeLoop=new HashMap<>(nonNullBindings);
            var condition = visit(loop.expression());
            require(loop, Type.BOOL, condition.type);
            output.append("while (BhashRuntime.truth(").append(condition.java).append(")) ");
            loopDepth++;
            breakTargets.push(new BreakTarget(null));
            refine(loop.expression(),true);
            var body = block(loop.block());
            breakTargets.pop();
            loopDepth--;
            nonNullBindings.clear();nonNullBindings.putAll(beforeLoop);
            var flow = EnumSet.of(Flow.NORMAL); // Conservative: loops may execute zero times.
            if (body.contains(Flow.RETURN)) flow.add(Flow.RETURN);
            if (body.contains(Flow.THROW)) flow.add(Flow.THROW);
            return flow;
        } else if (statement.RETURN() != null) {
            if (!finallyContexts.isEmpty()) throw error(statement,"Cannot return from अंततः.");
            var value = statement.expression() == null ? null : visit(statement.expression());
            if (returnType == Type.VOID && value != null) throw error(statement, "Void function cannot return a value.");
            if (returnType != Type.VOID && value == null) throw error(statement, "Return value required.");
            if (value != null) require(statement, returnType, value.type);
            output.append("return").append(value == null ? "" : " " + value.java).append(";\n");
            return EnumSet.of(Flow.RETURN);
        } else if (statement.BREAK() != null || statement.CONTINUE() != null) {
            boolean isBreak = statement.BREAK() != null;
            if (!finallyContexts.isEmpty()) {
                var boundary=finallyContexts.peek();
                if (isBreak ? breakTargets.size()<=boundary[0] : loopDepth<=boundary[1])
                    throw error(statement,"Cannot leave अंततः using loop control.");
            }
            if (isBreak) {
                if (breakTargets.isEmpty()) throw error(statement,"Loop control विराम is only valid inside a loop or चयन.");
                var destination=breakTargets.peek();
                destination.used=true;
                if (destination.label==null) output.append("break;\n");
                else output.append(target==Target.JVM?"break ":"goto ").append(destination.label).append(";\n");
            } else {
                if (loopDepth==0) throw error(statement,"Loop control जारी is only valid inside a loop.");
                output.append("continue;\n");
            }
            return EnumSet.of(isBreak ? Flow.BREAK : Flow.CONTINUE);
        } else if (statement.PRINT() != null) {
            var args = arguments(statement.arguments());
            for (var arg : args) {
                valueRequired(statement, arg.type);
                if (arg.type.reference()) throw error(statement, "Print an object's primitive fields or method results, not the object reference.");
            }
            if (notebookDisplay) output.append("notebookResult = ").append(join(args)).append(";\n");
            else output.append("BhashRuntime.print(").append(join(args)).append(");\n");
        } else if (statement.block() != null) {
            return block(statement.block());
        } else {
            var value = visit(statement.expression());
            if (!value.call) throw error(statement, "Only a function call may be used as an expression statement.");
            if(taskPayload(value.type)!=null)throw error(statement,"कार्यफल को संग्रहित करें या प्रतीक्षा करें; कार्य का परिणाम अनदेखा नहीं कर सकते।");
            output.append(value.type == Type.VOID ? value.java : "BhashRuntime.discard(" + value.java + ")").append(";\n");
        }
        return EnumSet.of(Flow.NORMAL);
    }

    private EnumSet<Flow> tryStatement(TryStatementContext statement) {
        nonNullBindings.keySet().removeIf(Binding::mutable);
        var beforeTry=new HashMap<>(nonNullBindings);
        output.append("try ");
        boolean handlers=!statement.catchClause().isEmpty();
        if (handlers) output.append("{ try ");
        var flow=block(statement.block(0));
        // CLR/JVM wrap failures from static initialization. Unwrap only known Bhash
        // exceptions; infrastructure exceptions retain their host behavior.
        if (handlers) {
            if (target==Target.JVM) output.append("catch (ExceptionInInitializerError initialization) { Throwable cause=bhashFailure(initialization); if (cause instanceof BhashRuntime.BException) throw (BhashRuntime.BException)cause; throw initialization; } } ");
            else output.append("catch (TypeInitializationException initialization) { Exception cause=bhashFailure(initialization); if (cause is BhashRuntime.BException) throw (BhashRuntime.BException)cause; throw; } } ");
        }
        var previous=new ArrayList<Type>();
        for (var clause:statement.catchClause()) {
            nonNullBindings.clear();nonNullBindings.putAll(beforeTry);
            var parameter=clause.parameter();
            Type caught=type(parameter.valueType());
            if (caught.object==null || !subclass(caught.object,exceptionClass))
                throw error(parameter,"पकड़ो requires an अपवाद type.");
            if (previous.stream().anyMatch(t->subclass(caught.object,t.object)))
                throw error(parameter,"Unreachable पकड़ो: an earlier catch handles this type.");
            previous.add(caught);
            scopes.push(new HashMap<>());
            var binding=declare(parameter,parameter.IDENTIFIER().getText(),caught,false);
            output.append("catch (").append(typeName(caught)).append(' ').append(binding.java).append(") ");
            caughtExceptions.push(binding);
            flow.addAll(block(clause.block()));
            caughtExceptions.pop(); scopes.pop();
        }
        if (statement.FINALLY()!=null) {
            nonNullBindings.clear();nonNullBindings.putAll(beforeTry);
            output.append("finally ");
            finallyContexts.push(new int[]{breakTargets.size(),loopDepth});
            var cleanup=block(statement.block(1));
            finallyContexts.pop();
            if (!cleanup.contains(Flow.NORMAL)) flow=cleanup;
            else { cleanup.remove(Flow.NORMAL); flow.addAll(cleanup); }
        }
        nonNullBindings.clear();nonNullBindings.putAll(beforeTry);
        return flow;
    }

    private EnumSet<Flow> switchStatement(SwitchStatementContext statement) {
        Expr selector=visit(statement.expression());
        if (!integral(selector.type) && selector.type!=Type.TEXT && selector.type!=Type.BOOL && (selector.type.object==null || selector.type.object.enumeration==null))
            throw error(statement,"चयन requires पूर्णांक, पाठ or तार्किक.");
        var labels=new IdentityHashMap<SwitchSectionContext,List<Expr>>();
        var seen=new HashSet<String>();
        SwitchSectionContext fallback=null;
        for (var section:statement.switchSection()) {
            if (section.DEFAULT()!=null) {
                if (fallback!=null) throw error(section,"Duplicate शेष section.");
                fallback=section;
            } else {
                var values=new ArrayList<Expr>();
                for (var label:section.caseValue()) {
                    Expr value;
                    String key;
                    if (label.qualifiedName()!=null) {
                        var names=label.qualifiedName().IDENTIFIER();
                        var owner=classes.get(Identifiers.key(names.get(0).getText()));
                        if (owner==null || owner.enumeration==null || names.size()!=2) throw error(label,"Expected an enum member.");
                        value=readField(label,classReceiver(owner),names.get(1).getText());
                        key=value.java;
                    } else if (label.INTEGER_LITERAL()!=null) {
                        value=integer(label,digits(label.getText()));
                        key=value.java;
                    } else if (label.STRING_LITERAL()!=null) {
                        String decoded=decodeString(label,label.getText());
                        value=textLiteral(label,decoded);
                        key=decoded;
                    } else {
                        key=label.TRUE()!=null?"true":"false";
                        value=new Expr(Type.BOOL,key);
                    }
                    if (integral(selector.type) && value.type==Type.INT) {
                        long number=Long.parseLong(value.java.substring(0,value.java.length()-1));
                        if (selector.type==Type.BYTE && (number<0 || number>255) || selector.type==Type.INT32 && (number<Integer.MIN_VALUE || number>Integer.MAX_VALUE))
                            throw error(label,"Case value is outside selector range.");
                        value=new Expr(selector.type,"(("+typeName(selector.type)+")("+value.java+"))");
                    }
                    require(label,selector.type,value.type);
                    if (!seen.add(key)) throw error(label,"Duplicate विकल्प value.");
                    values.add(value);
                }
                labels.put(section,values);
            }
        }
        String id="s"+switchId++;
        var destination=new BreakTarget("end_"+id);
        if (target==Target.JVM) output.append(destination.label).append(": ");
        output.append("{\n").append(target==Target.JVM?"final ":"").append(typeName(selector.type)).append(' ')
                .append(id).append('=').append(selector.java).append(";\n");
        breakTargets.push(destination);
        var flow=EnumSet.noneOf(Flow.class);
        boolean first=true;
        for (var section:statement.switchSection()) {
            if (section.DEFAULT()!=null) continue;
            if (!first) output.append("else ");
            first=false;
            output.append("if (");
            var conditions=new ArrayList<String>();
            for (Expr label:labels.get(section)) {
                conditions.add(selector.type==Type.TEXT
                        ? (target==Target.JVM?"java.util.Objects.equals(":"string.Equals(")+id+","+label.java
                            +(target==Target.JVM?")":",StringComparison.Ordinal)")
                        : "("+id+" == "+label.java+")");
            }
            output.append(String.join(" || ",conditions)).append(") ");
            flow.addAll(switchBody(section));
        }
        if (fallback!=null) {
            if (!first) output.append("else ");
            flow.addAll(switchBody(fallback));
        } else flow.add(Flow.NORMAL);
        breakTargets.pop();
        output.append("}\n");
        if (target==Target.CLR && destination.used) output.append(destination.label).append(": ;\n");
        if (flow.remove(Flow.BREAK)) flow.add(Flow.NORMAL);
        return flow;
    }

    private EnumSet<Flow> switchBody(SwitchSectionContext section) {
        var before=new HashMap<>(nonNullBindings);
        scopes.push(new HashMap<>());
        output.append("{\n");
        var flow=statements(section.statement());
        output.append("}\n");
        scopes.pop();
        nonNullBindings.clear();nonNullBindings.putAll(before);
        return flow;
    }

    private EnumSet<Flow> ifStatement(IfStatementContext statement) {
        var before=new HashMap<>(nonNullBindings);
        var condition = visit(statement.expression());
        require(statement, Type.BOOL, condition.type);
        output.append("if (").append(condition.java).append(") ");
        refine(statement.expression(),true);
        var flow = block(statement.block(0));
        var yes=new HashMap<>(nonNullBindings);boolean yesNormal=flow.contains(Flow.NORMAL);
        nonNullBindings.clear();nonNullBindings.putAll(before);refine(statement.expression(),false);
        if (statement.ELSE() == null) flow.add(Flow.NORMAL);
        else {
            output.append("else ");
            var other=statement.ifStatement() != null ? ifStatement(statement.ifStatement()) : block(statement.block(1));
            if(other.contains(Flow.NORMAL)&&yesNormal)nonNullBindings.entrySet().removeIf(e->yes.get(e.getKey())!=e.getValue());
            else if(!other.contains(Flow.NORMAL)&&yesNormal){nonNullBindings.clear();nonNullBindings.putAll(yes);}
            flow.addAll(other);
            return flow;
        }
        if(yesNormal)nonNullBindings.entrySet().removeIf(e->yes.get(e.getKey())!=e.getValue());
        return flow;
    }

    private void refine(org.antlr.v4.runtime.tree.ParseTree expression,boolean truth) {
        if(expression.getChildCount()==1){refine(expression.getChild(0),truth);return;}
        if(expression instanceof UnaryContext u&&u.NOT()!=null){refine(u.unary(),!truth);return;}
        if(expression instanceof PrimaryContext p&&p.TYPE_TEST()!=null) {
            var binding=find(p.expression().getText());
            if(truth&&binding!=null)nonNullBindings.put(binding,type(p.valueType()).nonNull());
            return;
        }
        if(expression instanceof PrimaryContext p&&p.expression()!=null){refine(p.expression(),truth);return;}
        if(expression instanceof EqualityContext equality&&equality.getChildCount()==3) {
            String op=equality.getChild(1).getText();if(!Set.of("==","!=").contains(op))return;
            var left=equality.getChild(0);var right=equality.getChild(2);
            if(left.getText().equals("रिक्त")){var temp=left;left=right;right=temp;}
            if(!right.getText().equals("रिक्त")||truth==op.equals("=="))return;
            var binding=find(left.getText());
            if(binding!=null&&binding.type.nullable())nonNullBindings.put(binding,binding.type.nonNull());
            else {
                var value=checkedExpressions.get(left);
                if(value!=null&&value.type.nullable()&&value.location!=null&&!value.location.mutable&&stable(left)) {
                    var proof=stableFields.computeIfAbsent(value.java,k->new Binding(k,value.type,false));
                    nonNullBindings.put(proof,value.type.nonNull());
                }
            }
        }
        if(truth&&expression instanceof LogicalAndContext||!truth&&expression instanceof LogicalOrContext)
            for(int i=0;i<expression.getChildCount();i+=2)refine(expression.getChild(i),truth);
    }
    private boolean stable(org.antlr.v4.runtime.tree.ParseTree node) {
        if(node instanceof PrimaryContext p) {
            if(p.NEW()!=null||p.CONVERT()!=null||p.SAFE_CAST()!=null||p.TYPE_TEST()!=null||p.LPAREN()!=null&&p.IDENTIFIER()!=null)return false;
            if(p.IDENTIFIER()!=null) {
                var local=find(p.IDENTIFIER().getText());if(local!=null)return !local.mutable;
                var field=field(currentClass,p.IDENTIFIER().getText());if(field!=null)return !field.mutable;
            }
        }
        if(node instanceof PostfixPartContext p) {
            if(p.LPAREN()!=null||p.LBRACK()!=null)return false;
            var value=checkedExpressions.get(p);if(value!=null&&value.location!=null&&value.location.mutable)return false;
        }
        for(int i=0;i<node.getChildCount();i++)if(!stable(node.getChild(i)))return false;
        return true;
    }

    private Type collection(CollectionKind kind, List<Type> arguments) {
        var key=new CollectionKey(kind,List.copyOf(arguments));
        return collectionTypes.computeIfAbsent(key,k-> {
            String name=kind==CollectionKind.ARRAY?arguments.get(0).bhash+"[]"
                    :(kind==CollectionKind.LIST?"सूची":"मानचित्र")+"<"+String.join(",",arguments.stream().map(t->t.bhash).toList())+">";
            return new Type(kind+":"+arguments.stream().map(t->t.java).toList(),name,kind,k.arguments);
        });
    }
    private String genericTypeName(Type type) {
        if (target==Target.JVM) {
            if (type==Type.INT) return "Long";
            if (type==Type.INT32) return "Integer";
            if (type==Type.BYTE) return "Short";
            if (type==Type.REAL) return "Double";
            if (type==Type.BOOL) return "Boolean";
        }
        return typeName(type);
    }
    private String runtimeGeneric(String name,List<Type> arguments) {
        String args=String.join(",",arguments.stream().map(this::genericTypeName).toList());
        return target==Target.JVM?"BhashRuntime.<"+args+">"+name:"BhashRuntime."+name+"<"+args+">";
    }
    private String defaultValue(Type type) {
        if(type.nullable())return "null";
        return type==Type.BYTE?(target==Target.JVM?"((short)0)":"((byte)0)"):type==Type.INT32?"0":type==Type.TEXT?"\"\"":type==Type.BOOL?"false":type.reference()?"null":type==Type.REAL?"0.0":"0L";
    }
    private boolean enumeration(Type type) { return type.object!=null && type.object.enumeration!=null; }
    private void collectRecord(ClassInfo definition) {
        var parameters=definition.declaration.parameters();
        if (parameters!=null) for (var parameter:parameters.parameter()) {
            String name=Identifiers.key(parameter.IDENTIFIER().getText());
            if (definition.fields.putIfAbsent(name,new Field("p"+fieldId++,type(parameter.valueType()),false,Access.PUBLIC,definition,null,false))!=null)
                throw error(parameter,"Duplicate record field: "+name);
        }
        definition.constructors.add(new Constructor(parameters(parameters),Access.PUBLIC,null,"CtorTag"+constructorId++));
    }
    private void collectEnum(ClassInfo definition) {
        long next=0;
        var codes=new HashSet<Long>();
        for (var entry:definition.enumeration.enumMember()) {
            String name=Identifiers.key(entry.IDENTIFIER().getText());
            if (name.equals(Identifiers.key("नाम")) || name.equals(Identifiers.key("अंक"))) throw error(entry,"Reserved enum property: "+name);
            long code=next;
            if (entry.INTEGER_LITERAL()!=null) {
                String literal=(entry.MINUS()!=null?"-":"")+digits(entry.INTEGER_LITERAL().getText());
                Expr value=integer(entry,literal); code=Long.parseLong(value.java.substring(0,value.java.length()-1));
            }
            if (!codes.add(code)) throw error(entry,"Duplicate enum numeric value.");
            if (definition.enumValues.putIfAbsent(name,code)!=null) throw error(entry,"Duplicate enum member: "+name);
            definition.fields.put(name,new Field("e"+fieldId++,definition.type,false,Access.PUBLIC,definition,null,true));
            if (code==Long.MAX_VALUE && entry!=definition.enumeration.enumMember(definition.enumeration.enumMember().size()-1)) {
                var following=definition.enumeration.enumMember(definition.enumeration.enumMember().indexOf(entry)+1);
                if (following.INTEGER_LITERAL()==null) throw error(following,"Implicit enum value overflows पूर्णांक.");
            }
            next=code+1;
        }
        definition.fields.put(Identifiers.key("नाम"),new Field("bname",Type.TEXT,false,Access.PUBLIC,definition,null,false));
        definition.fields.put(Identifiers.key("अंक"),new Field("bcode",Type.INT,false,Access.PUBLIC,definition,null,false));
    }
    private String hostString(String text) {
        var escaped = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char value = text.charAt(i);
            switch (value) {
                case '\\' -> escaped.append("\\\\");
                case '"' -> escaped.append("\\\"");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                default -> {
                    if (Character.isISOControl(value) || value == '\u2028' || value == '\u2029')
                        escaped.append(String.format(java.util.Locale.ROOT, "\\u%04x", (int)value));
                    else escaped.append(value);
                }
            }
        }
        return escaped.append('"').toString();
    }
    private void emitEnum(ClassInfo definition) {
        output.append(target==Target.JVM?"static final class ":"public sealed class ").append(definition.java).append(" {\n");
        output.append(target==Target.JVM?"public final String bname; public final long bcode;\n":"public readonly string bname; public readonly long bcode;\n");
        output.append("private ").append(definition.java).append(target==Target.JVM?"(String name,long code)":"(string name,long code)")
                .append(" { bname=name; bcode=code; }\n");
        for (var entry:definition.enumValues.entrySet()) {
            output.append(target==Target.JVM?"public static final ":"public static readonly ").append(definition.java).append(' ')
                    .append(definition.fields.get(entry.getKey()).java).append("=new ").append(definition.java).append('(')
                    .append(hostString(entry.getKey())).append(',').append(entry.getValue()).append("L);\n");
        }
        output.append("public static ").append(definition.java).append(" from(long code) {\n");
        for (var entry:definition.enumValues.entrySet()) output.append("if (code==").append(entry.getValue()).append("L) return ")
                .append(definition.fields.get(entry.getKey()).java).append(";\n");
        output.append("throw new BhashRuntime.Failure(\"अमान्य गणना अंक।\");\n}\n}\n");
    }
    private void emitRecord(ClassInfo definition) {
        output.append(target==Target.JVM?"static final class ":"public sealed class ").append(definition.java)
                .append(target==Target.JVM?" extends BhashRuntime.BRecord":" : BhashRuntime.BRecord").append(" {\n");
        var fields=new ArrayList<>(definition.fields.values());
        for (var field:fields) output.append(target==Target.JVM?"public final ":"public readonly ").append(typeName(field.type)).append(' ').append(field.java).append(";\n");
        output.append("public ").append(definition.java).append('(');
        for (int i=0;i<fields.size();i++) {
            if (i>0) output.append(','); output.append(typeName(fields.get(i).type)).append(" a").append(i);
        }
        if (!fields.isEmpty()) output.append(',');
        output.append(definition.constructors.get(0).tag).append(" tag) {\n");
        for (int i=0;i<fields.size();i++) output.append(fields.get(i).java).append("=a").append(i).append(";\n");
        output.append("}\n").append(target==Target.JVM?"protected Object[] dataFields() { return new Object[]{":"protected override object[] dataFields() { return new object[]{")
                .append(String.join(",",fields.stream().map(f->f.java).toList())).append("}; }\n}\n");
    }
    private String tagCode(Type type,String code) {
        type=type.nonNull();
        return type.collection!=null && type!=Type.BUFFER?"BhashRuntime.typed("+code+","+hostString(type.java)+")":code;
    }
    private Expr tagged(Expr value) { return new Expr(value.type,tagCode(value.type,value.java),value.call,value.location,value.base,value.typeReceiver); }
    private String typeClass(Type type) {
        if(type.nullable())return typeClass(type.nonNull());
        String name=type.collection!=null?"BhashRuntime."+switch(type.collection) {case ARRAY->"BArray";case LIST->"BList";case MAP->"BMap";case BUFFER->"BBuffer";}:typeName(type);
        if (target==Target.JVM) {
            if (type==Type.INT) name="Long"; else if (type==Type.INT32) name="Integer"; else if (type==Type.BYTE) name="Short";
            else if (type==Type.REAL) name="Double"; else if(type==Type.BOOL) name="Boolean";
            return name+".class";
        }
        if (type.collection!=null && type!=Type.BUFFER) name=typeName(type);
        return "typeof("+name+")";
    }
    private Expr conversion(PrimaryContext ctx) {
        Type destination=type(ctx.valueType());
        if(ctx.TYPE_TEST()!=null&&destination.nullable())throw error(ctx,"Type tests require a non-null target type; compare to रिक्त separately.");
        if(analysis!=null)analysis.conversions.put(ctx,destination);
        Expr source=visit(ctx.expression()); valueRequired(ctx,source.type);
        if(ctx.start instanceof LocatedToken token&&token.unionKind()==4&&source.type.nullable())throw error(ctx,"[BH3312] मिलान अपूर्ण है; रिक्त शाखा जोड़ें या चयनकर्ता की रिक्त-जाँच करें।");
        if(destination.nullable()&&destination.nonNull()==source.type)return new Expr(destination,source.java,true);
        if(source.type.nullable()&&ctx.CONVERT()!=null&&!destination.nullable()) {
            Type underlying=source.type.nonNull();
            if(analysis!=null)analysis.conversionSources.put(ctx,underlying);
            source=new Expr(underlying,runtimeGeneric("checkedCast",List.of(underlying))+"("+source.java+",\"\","+typeClass(underlying)+",false)",true);
        }
        String tag=destination.collection!=null && destination!=Type.BUFFER?destination.java:"";
        String check=source.java+","+hostString(tag)+","+typeClass(destination);
        if (ctx.TYPE_TEST()!=null) return new Expr(Type.BOOL,"BhashRuntime.isType("+check+")",true);
        if (ctx.SAFE_CAST()!=null) {
            if (!destination.reference()) throw error(ctx,"सुरक्षितरूप requires a nullable reference target.");
            return new Expr(destination,runtimeGeneric("safeCast",List.of(destination))+"("+check+")",true);
        }
        if (destination==source.type) return new Expr(destination,source.java,true);
        if (source.type!=Type.OBJECT) {
            if (enumeration(source.type) && destination==Type.TEXT)
                return new Expr(Type.TEXT,"BhashRuntime.instance("+source.java+").bname",true);
            if (enumeration(source.type)) source=new Expr(Type.INT,"BhashRuntime.instance("+source.java+").bcode");
            if (integral(destination) || destination==Type.REAL || enumeration(destination)) {
                String integer;
                if (source.type==Type.TEXT) integer="BhashRuntime.parseInteger("+source.java+")";
                else if (source.type==Type.REAL) integer="BhashRuntime.toLong("+source.java+")";
                else if (integral(source.type)) integer="((long)("+source.java+"))";
                else throw error(ctx,"Numeric conversion requires a numeric, text or enum value.");
                String code;
                if (enumeration(destination)) code=destination.java+".from("+integer+")";
                else if (destination==Type.INT) code=integer;
                else if (destination==Type.INT32) code="BhashRuntime.toInt32("+integer+")";
                else if (destination==Type.BYTE) code="BhashRuntime.toByte("+integer+")";
                else code=source.type==Type.TEXT?"BhashRuntime.parseReal("+source.java+")":"((double)("+source.java+"))";
                return new Expr(destination,code,true);
            }
            if (destination==Type.TEXT) {
                if (source.type.reference()) throw error(ctx,"Text conversion requires a scalar value.");
                return new Expr(Type.TEXT,"BhashRuntime.scalarText("+source.java+")",true);
            }
        }
        return new Expr(destination,runtimeGeneric("checkedCast",List.of(destination))+"("+check+","+((destination.nullable()||!strictNulls&&destination.reference())?"true":"false")+")",true);
    }

    private boolean integral(Type type) { return type==Type.INT || type==Type.INT32 || type==Type.BYTE; }
    private Expr promote(Expr value) {
        return value.type==Type.INT32 || value.type==Type.BYTE ? new Expr(Type.INT,"((long)("+value.java+"))"):value;
    }
    private Type array(Type element) { return collection(CollectionKind.ARRAY,List.of(element)); }
    private Expr indexed(ParserRuleContext at,Expr source,Expr index) {
        if (source.type.collection==null) throw error(at,"Indexing requires an array, list or map.");
        Type key=source.type.collection==CollectionKind.MAP?source.type.arguments.get(0):Type.INT;
        Type result=source.type.arguments.get(source.type.collection==CollectionKind.MAP?1:0);
        require(at,key,index.type);
        String receiver="BhashRuntime.instance("+source.java+")";
        return new Expr(result,receiver+".get("+index.java+")",false,
                new Location(true,receiver+".set("+index.java+","),false,false);
    }
    private Expr collectionCall(ParserRuleContext at,Expr source,String spelling,List<Expr> args) {
        String name=Identifiers.key(spelling), method;
        Type result;
        List<Type> signature;
        if (source.type==Type.BUFFER) {
            switch(name) {
                case "पूर्णांकपढ़ो" -> { method="readLong"; result=Type.INT; signature=List.of(Type.INT,Type.BOOL); }
                case "पूर्णांकलिखो" -> { method="writeLong"; result=Type.VOID; signature=List.of(Type.INT,Type.INT,Type.BOOL); }
                case "दशमलवपढ़ो" -> { method="readReal"; result=Type.REAL; signature=List.of(Type.INT,Type.BOOL); }
                case "दशमलवलिखो" -> { method="writeReal"; result=Type.VOID; signature=List.of(Type.INT,Type.REAL,Type.BOOL); }
                case "काटो" -> { method="slice"; result=Type.BUFFER; signature=List.of(Type.INT,Type.INT); }
                case "सरणी" -> { method="toArray"; result=array(Type.BYTE); signature=List.of(); }
                case "भरो" -> { method="fill"; result=Type.VOID; signature=List.of(Type.BYTE); }
                default -> { return standardCollectionCall(at,source,spelling,args); }
            }
            checkArguments(at,args,signature,spelling);
            return tagged(new Expr(result,"BhashRuntime.instance("+source.java+")."+method+"("+constructorArguments(args,signature)+")",true));
        }
        return standardCollectionCall(at,source,spelling,args);
    }
    private Expr standardCollectionCall(ParserRuleContext at,Expr source,String spelling,List<Expr> args) {
        String name=Identifiers.key(spelling),method;
        Type element=source.type.arguments.get(source.type.collection==CollectionKind.MAP?1:0),result;
        boolean map=source.type.collection==CollectionKind.MAP,list=source.type.collection==CollectionKind.LIST;
        Type key=map?source.type.arguments.get(0):Type.INT;
        List<Type> signature;
        if (name.equals(Identifiers.key("आकार")) || name.equals(Identifiers.key("लंबाई"))) { method="size"; result=Type.INT; signature=List.of(); }
        else if (name.equals(Identifiers.key("खाली"))) { method="empty"; result=Type.BOOL; signature=List.of(); }
        else if (name.equals(Identifiers.key("लो"))) {
            method=map && args.size()==2?"getOr":"get"; result=element;
            signature=map && args.size()==2?List.of(key,element):List.of(key);
        } else if (name.equals(Identifiers.key("रखो"))) { method="set"; result=Type.VOID; signature=List.of(key,element); }
        else if (name.equals(Identifiers.key("है"))) { method="contains"; result=Type.BOOL; signature=List.of(map?key:element); }
        else if (name.equals(Identifiers.key("जोड़ो")) && list) { method="add"; result=Type.VOID; signature=List.of(element); }
        else if (name.equals(Identifiers.key("डालो")) && list) { method="insert"; result=Type.VOID; signature=List.of(Type.INT,element); }
        else if (name.equals(Identifiers.key("हटाओ")) && (map || list)) { method="remove"; result=map?Type.BOOL:element; signature=List.of(key); }
        else if (name.equals(Identifiers.key("साफ़")) && (map || list)) { method="clear"; result=Type.VOID; signature=List.of(); }
        else if (name.equals(Identifiers.key("कुंजियाँ")) && map) { method="keys"; result=collection(CollectionKind.LIST,List.of(key)); signature=List.of(); }
        else if (name.equals(Identifiers.key("मूल्य")) && map) { method="values"; result=collection(CollectionKind.LIST,List.of(element)); signature=List.of(); }
        else if(name.equals("आंतरिकसंस्करण")){method="version";result=Type.INT;signature=List.of();}
        else if(name.equals("आंतरिकजाँच")){method="asyncCheck";result=Type.BOOL;signature=List.of(Type.INT,Type.INT);}
        else if(name.equals("आंतरिककुंजी")){method="asyncKey";result=map?key:element;signature=List.of(Type.INT);}
        else if(name.equals("आंतरिकमान")&&map){method="asyncValue";result=element;signature=List.of(Type.INT);}
        else throw error(at,"Undefined collection method: "+spelling);
        checkArguments(at,args,signature,spelling);
        return tagged(new Expr(result,"BhashRuntime.instance("+source.java+")."+method+"("+constructorArguments(args,signature)+")",true));
    }
    private Expr newCollection(PrimaryContext ctx,Type type) {
        if (type==Type.BUFFER) {
            if (!ctx.arrayDimension().isEmpty()) return null;
            var initializer=ctx.collectionInitializer();
            if (initializer!=null) {
                if (!initializer.mapEntry().isEmpty()) throw error(ctx,"A byte buffer initializer contains bytes.");
                var values=arguments(initializer.arguments());
                checkArguments(ctx,values,Collections.nCopies(values.size(),Type.BYTE),"buffer initializer");
                return new Expr(type,"BhashRuntime.bufferOf("+constructorArguments(values,Collections.nCopies(values.size(),Type.BYTE))+")",true);
            }
            var values=arguments(ctx.arguments()); checkArguments(ctx,values,List.of(Type.INT),"buffer size");
            return new Expr(type,"new BhashRuntime.BBuffer("+join(values)+")",true);
        }
        var initializer=ctx.collectionInitializer();
        if (initializer!=null) {
            if (type.collection==null) throw error(ctx,"A collection initializer requires an array, list or map type.");
            if (type.collection==CollectionKind.MAP) {
                if (initializer.arguments()!=null) throw error(ctx,"Map initializers require key: value entries.");
                var entries=new ArrayList<String>();
                for (var entry:initializer.mapEntry()) {
                    var key=visit(entry.expression(0)); var value=visit(entry.expression(1));
                    var args=List.of(key,value);
                    checkArguments(entry,args,type.arguments,"map entry");
                    entries.add(runtimeGeneric("entry",type.arguments)+"("+constructorArguments(args,type.arguments)+")");
                }
                return new Expr(type,runtimeGeneric("mapOf",type.arguments)+"("+String.join(",",entries)+")",true);
            }
            if (!initializer.mapEntry().isEmpty()) throw error(ctx,"Array/list initializers contain values, not map entries.");
            var args=arguments(initializer.arguments());
            var signature=Collections.nCopies(args.size(),type.arguments.get(0));
            checkArguments(ctx,args,signature,"collection initializer");
            return new Expr(type,runtimeGeneric(type.collection==CollectionKind.ARRAY?"arrayOf":"listOf",type.arguments)
                    +"("+constructorArguments(args,signature)+")",true);
        }
        if (!ctx.arrayDimension().isEmpty()) {
            Type element=type;
            for (var ignored:ctx.arraySuffix()) element=array(element);
            var sizes=new ArrayList<Expr>();
            for (var dimension:ctx.arrayDimension()) {
                var size=visit(dimension.expression()); require(dimension,Type.INT,size.type); sizes.add(size);
            }
            return allocateArray(ctx,element,sizes);
        }
        if (type.collection==null) return null;
        var args=arguments(ctx.arguments());
        if (type.collection==CollectionKind.ARRAY) {
            checkArguments(ctx,args,List.of(Type.INT),"array constructor");
            return allocateArray(ctx,type.arguments.get(0),args);
        }
        checkArguments(ctx,args,List.of(),"collection constructor");
        return new Expr(type,"new "+typeName(type)+"()",true);
    }
    private Expr allocateArray(ParserRuleContext at,Type element,List<Expr> sizes) {
        if(strict(at)&&!element.nullable()&&element.reference())throw error(at,"Non-null reference arrays require initialized elements; use T? elements or an array literal.");
        Type result=element;
        for (var ignored:sizes) result=array(result);
        String key=result.java+":"+sizes.size();
        var factory=arrayFactories.get(key);
        if (factory==null) {
            String name="arrayFactory"+arrayFactories.size();
            var dimensions=new ArrayList<String>();
            for (int i=0;i<sizes.size();i++) dimensions.add("long d"+i);
            String code="private static "+typeName(result)+" "+name+"("+String.join(",",dimensions)+") {\nBhashRuntime.checkSizes("
                    +String.join(",",java.util.stream.IntStream.range(0,sizes.size()).mapToObj(i->"d"+i).toList())+");\nreturn ";
            code+=arrayAllocation(result,sizes.size(),0)+";\n}\n";
            factory=new ArrayFactory(name,code); arrayFactories.put(key,factory);
        }
        return new Expr(result,factory.name+"("+join(sizes)+")",true);
    }
    private String arrayAllocation(Type array,int dimensions,int index) {
        Type element=array.arguments.get(0);
        if (index+1==dimensions) return tagCode(array,runtimeGeneric("arrayFilled",List.of(element))+"(d"+index+","+defaultValue(element)+")");
        return tagCode(array,runtimeGeneric("array",List.of(element))+"(d"+index+", () -> "+arrayAllocation(element,dimensions,index+1)+")");
    }
    private EnumSet<Flow> foreachStatement(ForeachStatementContext loop) {
        var source=visit(loop.expression());
        if(strict(loop)&&source.type.nullable())throw error(loop,"यह मान रिक्त हो सकता है; प्रत्येक से पहले रिक्त जाँचें।");
        if (standardSet(source.type)) source=callMethod(loop,source,SET_ELEMENTS,List.of());
        if (source.type.collection==null) throw error(loop,"Collection iteration requires an array, list, map or set.");
        boolean pair=loop.parameter().size()==2, map=source.type.collection==CollectionKind.MAP;
        if (pair && !map) throw error(loop,"Two iteration bindings require a map.");
        var types=source.type.arguments;
        Type first=types.get(0);
        var firstParam=loop.parameter(0);
        Type firstBinding=type(firstParam.valueType());
        require(firstParam,firstBinding,first);
        Type secondBinding=pair?type(loop.parameter(1).valueType()):null;
        if (pair) require(loop.parameter(1),secondBinding,types.get(1));
        scopes.push(new HashMap<>());
        var binding=declare(firstParam,firstParam.IDENTIFIER().getText(),firstBinding,false);
        String item=pair?"entry"+variableId++:binding.java;
        String itemType=pair?"BhashRuntime.BEntry<"+String.join(",",types.stream().map(this::genericTypeName).toList())+">":typeName(firstBinding);
        output.append(target==Target.JVM?"for (final ":"foreach (").append(itemType).append(' ').append(item)
                .append(target==Target.JVM?" : ":" in ").append("BhashRuntime.instance(").append(source.java).append(')')
                .append(pair?".entries()":"").append(") {\n");
        if (pair) {
            var second=loop.parameter(1); var value=declare(second,second.IDENTIFIER().getText(),secondBinding,false);
            output.append(target==Target.JVM?"final ":"").append(typeName(firstBinding)).append(' ').append(binding.java).append('=').append(item).append(".key;\n");
            output.append(target==Target.JVM?"final ":"").append(typeName(value.type)).append(' ').append(value.java).append('=').append(item).append(".value;\n");
        }
        loopDepth++; breakTargets.push(new BreakTarget(null));
        var body=block(loop.block());
        breakTargets.pop(); loopDepth--; scopes.pop();
        output.append("}\n");
        var flow=EnumSet.of(Flow.NORMAL);
        if (body.contains(Flow.RETURN)) flow.add(Flow.RETURN);
        if (body.contains(Flow.THROW)) flow.add(Flow.THROW);
        return flow;
    }

    private boolean standardSet(Type type) {
        if (type.object==null || type.object.declaration==null) return false;
        var name=type.object.declaration.IDENTIFIER().getSymbol();
        return name instanceof LocatedToken token
                && dev.bhash.stdlib.StandardLibrary.FOUNDATIONS_NAME.equals(LocatedToken.source(name,""))
                && Identifiers.key(token.originalText()).equals("समुच्चय");
    }

    private List<Expr> arguments(ArgumentsContext args) {
        return args == null ? List.of() : args.expression().stream().map(this::visit).toList();
    }
    private String join(List<Expr> args) { return String.join(",", args.stream().map(Expr::java).toList()); }
    private void require(ParserRuleContext at, Type expected, Type actual) {
        boolean previous=strictNulls;strictNulls|=strict(at);
        try {
            if(strictNulls&&actual==Type.NULL&&!expected.nullable()&&expected!=Type.NULL)throw error(at,"Null assignment is invalid. Expected "+expected.bhash+", found रिक्त.");
            if(strictNulls&&actual.nullable()&&!expected.nullable())throw error(at,"Nullable value requires a null check. Expected "+expected.bhash+", found "+actual.bhash+".");
            if (!compatible(expected, actual)) throw error(at, "Expected " + expected.bhash + ", found " + actual.bhash + ".");
        }finally{strictNulls=previous;}
    }
    private void valueRequired(ParserRuleContext at, Type type) {
        if (type == Type.VOID) throw error(at, "A void function does not produce a value.");
    }
    private void numeric(ParserRuleContext at, Type type) {
        if (!integral(type) && type != Type.REAL) throw error(at, "Numeric operand required.");
    }

    private Type declaredOperand(org.antlr.v4.runtime.tree.ParseTree node,Type fallback) {
        if(analysis==null)return fallback;
        if(node instanceof PrimaryContext p) {
            if(analysis.reads.containsKey(p))return analysis.reads.get(p).type;
            if(analysis.fields.containsKey(p))return analysis.fields.get(p).type;
            if(p.expression()!=null&&p.CONVERT()==null&&p.SAFE_CAST()==null&&p.TYPE_TEST()==null)return declaredOperand(p.expression(),fallback);
        }
        if(node instanceof PostfixContext p&&!p.postfixPart().isEmpty()) {
            var part=p.postfixPart(p.postfixPart().size()-1);
            if(analysis.fields.containsKey(part))return analysis.fields.get(part).type;
        }
        return node.getChildCount()==1?declaredOperand(node.getChild(0),fallback):fallback;
    }
    @Override public Expr visitExpression(ExpressionContext ctx) {
        var left=visit(ctx.logicalOr());if(ctx.COALESCE()==null)return left;
        Type declared=declaredOperand(ctx.logicalOr(),left.type);
        if(!declared.nullable())throw error(ctx,"?? requires a nullable left operand.");
        var before=new HashMap<>(nonNullBindings);var right=visit(ctx.expression());
        if(!left.type.nullable()){nonNullBindings.clear();nonNullBindings.putAll(before);}
        valueRequired(ctx,right.type);require(ctx,nullable(declared.nonNull()),right.type);
        Type result=right.type.nullable()||right.type==Type.NULL?declared:declared.nonNull();
        return new Expr(result,defaultValue(result));
    }
    @Override public Expr visitLogicalOr(LogicalOrContext ctx) { return binary(ctx); }
    @Override public Expr visitLogicalAnd(LogicalAndContext ctx) { return binary(ctx); }
    @Override public Expr visitBitwiseOr(BitwiseOrContext ctx) { return binary(ctx); }
    @Override public Expr visitBitwiseXor(BitwiseXorContext ctx) { return binary(ctx); }
    @Override public Expr visitBitwiseAnd(BitwiseAndContext ctx) { return binary(ctx); }
    @Override public Expr visitShift(ShiftContext ctx) { return binary(ctx); }
    @Override public Expr visitEquality(EqualityContext ctx) { return binary(ctx); }
    @Override public Expr visitComparison(ComparisonContext ctx) { return binary(ctx); }
    @Override public Expr visitAdditive(AdditiveContext ctx) { return binary(ctx); }
    @Override public Expr visitMultiplicative(MultiplicativeContext ctx) { return binary(ctx); }

    private Expr binary(ParserRuleContext ctx) {
        var result = visit(ctx.getChild(0));
        var incoming=new HashMap<>(nonNullBindings);
        boolean shortCircuit=ctx instanceof LogicalAndContext||ctx instanceof LogicalOrContext;
        for (int i = 1; i < ctx.getChildCount(); i += 2) {
            String operator = ctx.getChild(i).getText();
            if(operator.equals("&&")||operator.equals("||"))refine(ctx.getChild(i-1),operator.equals("&&"));
            var right = visit(ctx.getChild(i + 1));
            valueRequired(ctx, result.type);
            if ((operator.equals("==") || operator.equals("!=")) && (result.type.reference() && right.type.reference() || result.type==Type.OBJECT || right.type==Type.OBJECT || result.type.nullable()||right.type.nullable()||result.type==Type.NULL||right.type==Type.NULL)) {
                valueRequired(ctx,right.type);
                if (result.type != Type.NULL && right.type != Type.NULL
                        && !compatible(result.type, right.type) && !compatible(right.type, result.type))
                    throw error(ctx, "Cannot compare unrelated object types.");
                result = new Expr(Type.BOOL, (operator.equals("!=") ? "!" : "") + "BhashRuntime.same(" + result.java + "," + right.java + ")");
                continue;
            }
            if (integral(result.type) && integral(right.type)) { result=promote(result); right=promote(right); }
            require(ctx, result.type, right.type);
            Type type = result.type;
            String java;
            switch (operator) {
                case "&&", "||" -> { require(ctx, Type.BOOL, type); type = Type.BOOL; }
                case "==", "!=" -> { type = Type.BOOL; }
                case "<", "<=", ">", ">=" -> { numeric(ctx, type); type = Type.BOOL; }
                case "%", "&", "|", "^", "<<", ">>", ">>>" -> require(ctx, Type.INT, type);
                case "+" -> { if (type != Type.TEXT) numeric(ctx, type); }
                default -> numeric(ctx, type);
            }
            if ((operator.equals("==") || operator.equals("!=")) && result.type == Type.TEXT) {
                String equality = target == Target.JVM ? "java.util.Objects.equals(" : "string.Equals(";
                java = (operator.equals("!=") ? "!" : "") + equality + result.java + "," + right.java
                        + (target == Target.JVM ? ")" : ",StringComparison.Ordinal)");
            } else if ((operator.equals("/") || operator.equals("%")) && result.type == Type.INT) {
                // A helper gives constant-zero division the same runtime behavior as dynamic division.
                java = "BhashRuntime." + (operator.equals("/") ? "divide" : "remainder") + "(" + result.java + "," + right.java + ")";
            } else if (Set.of("<<", ">>", ">>>").contains(operator)) {
                String helper = switch (operator) {
                    case "<<" -> "shiftLeft";
                    case ">>" -> "shiftRight";
                    default -> "shiftUnsigned";
                };
                java = "BhashRuntime." + helper + "(" + result.java + "," + right.java + ")";
            } else java = "(" + result.java + " " + operator + " " + right.java + ")";
            if (target == Target.CLR && type == Type.INT && Set.of("+", "-", "*").contains(operator))
                java = "unchecked(" + java + ")";
            result = new Expr(type, java);
        }
        if(shortCircuit)nonNullBindings.entrySet().removeIf(e->incoming.get(e.getKey())!=e.getValue());
        return result;
    }

    @Override public Expr visitUnary(UnaryContext ctx) {
        if (ctx.postfix() != null) return visit(ctx.postfix());
        if(ctx.AWAIT()!=null) {
            if(!asyncBody)throw error(ctx,"प्रतीक्षा केवल असमकालिक फलन में उपलब्ध है।");
            var task=visit(ctx.unary());
            if(strictNulls&&task.type.nullable())throw error(ctx,"यह मान रिक्त हो सकता है; प्रतीक्षा से पहले कार्यफल जाँचें।");
            var payload=taskPayload(task.type);
            if(payload==null)throw error(ctx,"प्रतीक्षा के लिए कार्यफल चाहिए।");
            nonNullBindings.keySet().removeIf(Binding::mutable);
            return new Expr(payload,"async_pending",true);
        }
        String op = ctx.getChild(0).getText();
        // Accept the minimum signed literal, including parenthesized magnitude.
        String magnitude = ctx.unary().getText().replace("(", "").replace(")", "");
        if (op.equals("-") && magnitude.matches("[0-9०-९]+")) return integer(ctx, "-" + digits(magnitude));
        var value = promote(visit(ctx.unary()));
        if (op.equals("!")) require(ctx, Type.BOOL, value.type);
        else if (op.equals("~")) require(ctx, Type.INT, value.type);
        else numeric(ctx, value.type);
        String code = "(" + op + "(" + value.java + "))";
        if (target == Target.CLR && value.type == Type.INT) code = "unchecked(" + code + ")";
        return new Expr(value.type, code);
    }

    static Type taskPayload(Type type) {
        for(var c=type.object;c!=null;c=c.parent) {
            if(c.declaration==null || !dev.bhash.stdlib.StandardLibrary.TASKS_NAME.equals(LocatedToken.source(c.declaration.start,"")))continue;
            var field=c.fields.get(Identifiers.key("आंतरिकमूल्य"));
            if(field!=null && c.parent!=null && c.parent.fields.containsKey(Identifiers.key("आंतरिकस्थिति"))) {
                var result=field.type();
                if(result.object!=null && result.object.declaration!=null) {
                    var token=result.object.declaration.IDENTIFIER().getSymbol();
                    if(token instanceof LocatedToken located && located.originalText().equals("कार्यशून्य") && dev.bhash.stdlib.StandardLibrary.TASKS_NAME.equals(LocatedToken.source(token,"")))return Type.VOID;
                }
                return result;
            }
        }
        return null;
    }

    private Expr self(ParserRuleContext at, boolean base) {
        if (currentClass == null || currentStatic || fieldInitializer || baseArguments) throw error(at, "Instance access is unavailable in this context.");
        if (base && currentClass.parent == null) throw error(at, "आधार requires a parent class.");
        return new Expr(base ? currentClass.parent.type : currentClass.type,
                base ? (target == Target.JVM ? "super" : "base") : "this", false, null, base);
    }

    private String receiver(Expr object) {
        return object.typeReceiver || object.base ? object.java : "BhashRuntime.instance(" + object.java + ")";
    }

    private String memberReceiver(Expr object, ClassInfo owner, Access access) {
        String code = receiver(object);
        // Private members are not inherited by the host's subtype; resolve them in their declaring class.
        return access == Access.PRIVATE && object.type.object != owner ? "((" + owner.java + ")" + code + ")" : code;
    }

    private Expr readField(ParserRuleContext at, Expr object, String name) {
        if (object.type.collection!=null) {
            if (!Identifiers.key(name).equals(Identifiers.key("लंबाई")) && !Identifiers.key(name).equals(Identifiers.key("आकार")))
                throw error(at,"Undefined collection property: "+name);
            return new Expr(Type.INT,"BhashRuntime.instance("+object.java+").size()",new Location(false));
        }
        Field field = field(object.type.object, name);
        if (field == null) throw error(at, "Undefined field: " + name);
        if (field.shared!=object.typeReceiver) throw error(at,field.shared?"Static member requires a type receiver.":"Instance member requires an instance receiver.");
        checkAccess(at, field.owner, field.access, object);
        if (analysis != null) analysis.fields.put(at, field);
        String receiver=field.shared?field.owner.java:memberReceiver(object, field.owner, field.access);
        boolean constructorTarget=constructorBody && !field.shared && field.owner==currentClass && object.java.equals("this");
        if(constructorTarget)constructorFields.put(at,field);
        if(constructorTarget)receiver="this";
        String code=field.shared&&field.owner.enumeration==null?receiver+".bhashGet_"+field.java+"()":receiver+"."+field.java;
        var proof=stableFields.get(code);Type narrowed=assignmentTarget?null:nonNullBindings.get(proof);
        if(narrowed!=null) {
            if(analysis!=null)analysis.narrowedFields.put(at,narrowed);
            return new Expr(narrowed,narrowed.scalar()?runtimeGeneric("checkedCast",List.of(narrowed))+"("+code+",\"\","+typeClass(narrowed)+",false)":code);
        }
        if(field.shared && field.owner.enumeration==null)return new Expr(field.type,code,new Location(field.mutable,receiver+".bhashSet_"+field.java+"("));
        return new Expr(field.type,code,new Location(field.mutable || constructorTarget && field.declaration.expression()==null));
    }
    private Expr callMethod(ParserRuleContext at, Expr object, String name, List<Expr> arguments) {
        if (object.type.collection!=null) return collectionCall(at,object,name,arguments);
        var candidates=methods(object.type.object,name);
        if (candidates.isEmpty()) throw error(at,"Undefined method: " + name);
        var matching=candidates.stream().filter(f->f.shared==object.typeReceiver).toList();
        if (matching.isEmpty()) throw error(at,object.typeReceiver?"Instance member requires an instance receiver.":"Static member requires a type receiver.");
        Function method=select(at,matching,arguments,name);
        if (!method.shared && constructorBody && (object.base || object.java.equals("this")))
            throw error(at, "Constructors cannot call instance methods on यह or आधार before construction completes.");
        checkAccess(at, method.owner, method.access, object);
        if (analysis != null) {
            analysis.calls.put(at, method);
            if (object.base) analysis.baseCalls.add(at);
        }
        if(method.intrinsic!=null){
            boolean python=method.intrinsic.startsWith("python");
            if(python && browser && (method.intrinsic.startsWith("pythonExcel") || method.intrinsic.startsWith("pythonBar")))
                throw error(at,"ब्राउज़र पर Python फ़ाइल और चित्र सहायक उपलब्ध नहीं हैं। — Python file and chart helpers require a local JVM or CLR target.");
            if ("pythonBarInline".equals(method.intrinsic) && notebook == null)
                throw error(at, "Inline charts require the Bhash notebook kernel. Use स्तंभपीएनजी for file export.");
            usesPythonRuntime |= python;
            if (python) return tagged(new Expr(method.result, pythonCall(method, arguments), true));
            return tagged(new Expr(method.result,"BhashStandard."+method.intrinsic+"("+join(arguments)+")",true));
        }
        if(method.foreign!=null)foreignCalls.add(method.foreign);
        String receiver=method.shared?method.owner.java:memberReceiver(object, method.owner, method.access);
        String marker=method.foreign==null?"":"/*bhash-ffi:"+method.foreign.module().fingerprint()+"*/";
        return new Expr(method.result, marker+receiver + "." + method.java + "(" + join(arguments) + ")", true);
    }
    private Expr classReceiver(ClassInfo definition) { return new Expr(definition.type,definition.java,false,null,false,true); }
    private Expr callValue(ParserRuleContext at,Expr receiver,List<Expr> arguments) {
        if(strictNulls&&receiver.type.nullable())throw error(at,"यह मान रिक्त हो सकता है; callback बुलाने से पहले रिक्त जाँचें।");
        if(callableTypes.stream().noneMatch(name->subclass(receiver.type.object,classes.get(name))))
            throw error(at,"Expression is not a function value.");
        return callMethod(at,receiver,"आह्वान",arguments);
    }
    @Override public Expr visitPostfix(PostfixContext ctx) {
        Expr value = visit(ctx.primary());
        if (ctx.postfixPart().isEmpty() && value.typeReceiver) throw error(ctx,"A type name is only valid as a static member receiver.");
        if (ctx.postfixPart().isEmpty() && value.base) throw error(ctx, "आधार is only valid as a member receiver.");
        if (ctx.postfixPart().isEmpty() && constructorBody && value.java.equals("this"))
            throw error(ctx, "Constructors may use यह only as a direct field receiver; the new object cannot escape early.");
        for (var part : ctx.postfixPart()) {
            boolean safe=part.SAFE_DOT()!=null;
            if(safe)value=new Expr(value.type.nonNull(),value.java,value.call,null,value.base,value.typeReceiver);
            else if(strictNulls&&value.type.nullable())throw error(part,"यह मान रिक्त हो सकता है; पहले रिक्त जाँचें या ?. का उपयोग करें।");
            if (part.LBRACK()!=null) { value=indexed(part,value,visit(part.expression())); if(analysis!=null)analysis.expressions.put(part,value); continue; }
            if(part.LPAREN()!=null && part.IDENTIFIER()==null) {
                value=callValue(part,value,arguments(part.arguments()));
                if(analysis!=null)analysis.expressions.put(part,value);
                continue;
            }
            if (value.type.object == null && value.type.collection==null) throw error(part, "Member access requires a class instance.");
            String member=part.IDENTIFIER().getText();
            if(part.LPAREN()!=null && methods(value.type.object,member).isEmpty() && field(value.type.object,member)!=null)
                value=callValue(part,readField(part,value,member),arguments(part.arguments()));
            else value = part.LPAREN() == null ? readField(part, value, member)
                    : callMethod(part, value, member, arguments(part.arguments()));
            if(safe)value=new Expr(value.type==Type.VOID?Type.VOID:nullable(value.type),value.java,value.call);
            if(analysis!=null)analysis.expressions.put(part,value);
        }
        return value;
    }

    @Override public Expr visitPrimary(PrimaryContext ctx) {
        if(ctx.blockValue()!=null) {
            var b=ctx.blockValue();
            if(!(b.start instanceof LocatedToken token)||token.unionKind()!=3)throw error(b,"Compiler-owned matching expression cannot be written directly.");
            var result=type(b.valueType());var savedReturn=returnType;boolean savedConstructor=constructorBody;int savedLoop=loopDepth;
            var savedFinally=new ArrayDeque<>(finallyContexts);var savedBreaks=new ArrayDeque<>(breakTargets);var savedFacts=new HashMap<>(nonNullBindings);int length=output.length();
            try {returnType=result;loopDepth=0;finallyContexts.clear();breakTargets.clear();
                var flow=block(b.block());if(flow.contains(Flow.NORMAL))throw error(b,"Matching expression must produce a value.");
            }finally{returnType=savedReturn;constructorBody=savedConstructor;loopDepth=savedLoop;finallyContexts.clear();finallyContexts.addAll(savedFinally);breakTargets.clear();breakTargets.addAll(savedBreaks);nonNullBindings.clear();nonNullBindings.putAll(savedFacts);nonNullBindings.keySet().removeIf(Binding::mutable);output.setLength(length);}
            return new Expr(result,"null");
        }
        if (ctx.INTEGER_LITERAL() != null) return integer(ctx, digits(ctx.getText()));
        if (ctx.REAL_LITERAL() != null) {
            double value = Double.parseDouble(digits(ctx.getText()));
            if (!Double.isFinite(value)) throw error(ctx, "Real literal is outside the finite binary64 range.");
            if (analysis != null) analysis.constants.put(ctx, value);
            return new Expr(Type.REAL, Double.toString(value));
        }
        if (ctx.STRING_LITERAL() != null) return string(ctx);
        if (ctx.TRUE() != null || ctx.FALSE() != null) return new Expr(Type.BOOL, ctx.TRUE() != null ? "true" : "false");
        if (ctx.NULL() != null) return new Expr(Type.NULL, "null");
        if (ctx.THIS() != null) return self(ctx, false);
        if (ctx.BASE() != null) return self(ctx, true);
        if (ctx.CONVERT()!=null || ctx.TYPE_TEST()!=null || ctx.SAFE_CAST()!=null) return conversion(ctx);
        if (ctx.NEW() != null) {
            if (fieldInitializer) throw error(ctx, "Field initializers must be constant expressions, without calls or new objects.");
            var constructedType=type(ctx.valueType());
            if(constructedType.nullable()&&ctx.arrayDimension().isEmpty())throw error(ctx,"Construct the non-null underlying type, then assign it to T?.");
            var collectionValue=newCollection(ctx,constructedType);
            if (collectionValue!=null) return tagged(collectionValue);
            var definition = classes.get(Identifiers.key(ctx.valueType().getText()));
            if (definition == null) throw error(ctx, "Unknown class: " + ctx.valueType().getText());
            if (definition.enumeration!=null) throw error(ctx,"Enum values must be named members or explicit numeric conversions.");
            if (definition.isInterface()) throw error(ctx,"Cannot construct an interface.");
            if (definition.foreign()) throw error(ctx,"[BH8104] बाहरी संसाधन उसके घोषित factory फलन से बनाएँ। — External types cannot be constructed with नया.");
            if(definition.unionFamily())throw error(ctx,"[BH3302] नामित विकल्प बनाएँ। — Construct a union using its case factory.");
            var arguments = arguments(ctx.arguments());
            var constructor=selectConstructor(ctx,definition,arguments);
            if (constructor.access != Access.PUBLIC && currentClass != definition)
                throw error(ctx, "Constructor is not accessible (" + accessName(constructor.access) + ").");
            if (analysis != null) analysis.constructors.put(ctx, constructor);
            String allocation="new " + definition.java + "(" + constructorCallArguments(arguments,constructor) + ")";
            if(definition.declaration!=null && definition.declaration.RECORD()==null)allocation="("+definition.java+".bhashInitialize()?"+allocation+":null)";
            return new Expr(definition.type,allocation,true);
        }
        if (ctx.IDENTIFIER() != null) {
            String name = ctx.IDENTIFIER().getText();
            if (fieldInitializer && !(ctx.LPAREN()==null && classes.containsKey(Identifiers.key(name)) && classes.get(Identifiers.key(name)).enumeration!=null))
                throw error(ctx, "Field initializers must be constant expressions, without names or calls.");
            if (ctx.LPAREN() == null) {
                var local = find(name);
                if (local != null) {
                    if (analysis != null) analysis.reads.put(ctx, local);
                    Type narrowed=assignmentTarget?null:nonNullBindings.get(local);
                    if(narrowed!=null) {
                        if(analysis!=null)analysis.narrowedReads.put(ctx,narrowed);
                        return new Expr(narrowed,narrowed.scalar()||narrowed!=local.type.nonNull()?runtimeGeneric("checkedCast",List.of(narrowed))+"("+local.java+",\"\","+typeClass(narrowed)+",false)":local.java);
                    }
                    return new Expr(local.type, local.java, new Location(local.mutable));
                }
                var member=field(currentClass,name);
                if (member!=null) return readField(ctx,member.shared?classReceiver(currentClass):self(ctx,false),name);
                var storage = notebookStorageClass();
                if (storage != null) {
                    if (field(storage,name)!=null) return readField(ctx,classReceiver(storage),name);
                }
                var definition=classes.get(Identifiers.key(name));
                if (definition!=null) return classReceiver(definition);
                throw error(ctx, "Undefined variable: " + name);
            }
            if (find(name) != null) throw error(ctx, "Binding is not callable: " + name);
            if (!methods(currentClass,name).isEmpty()) {
                var args=arguments(ctx.arguments());
                var candidates=methods(currentClass,name);
                if (currentStatic) candidates=candidates.stream().filter(f->f.shared).toList();
                if (candidates.isEmpty()) throw error(ctx,"Instance access is unavailable in a static context.");
                var chosen=select(ctx,candidates,args,name);
                return callMethod(ctx,chosen.shared?classReceiver(currentClass):self(ctx,false),name,args);
            }
            if (field(currentClass, name) != null) throw error(ctx, "Binding is not callable: " + name);
            var function = functions.get(Identifiers.key(name));
            if (function == null) throw error(ctx, "Undefined function: " + name);
            var args = arguments(ctx.arguments());
            if (Identifiers.key(name).equals(Identifiers.key("लंबाई")) && args.size()==1 && args.get(0).type.collection!=null) {
                if(strictNulls&&args.get(0).type.nullable())throw error(ctx,"यह मान रिक्त हो सकता है; लंबाई से पहले रिक्त जाँचें।");
                return new Expr(Type.INT,"BhashRuntime.instance("+args.get(0).java+").size()",true);
            }
            var chosen=select(ctx,function,args,name);
            if (analysis != null) analysis.calls.put(ctx, chosen);
            return new Expr(chosen.result, chosen.java + "(" + join(args) + ")", true);
        }
        var value = visit(ctx.expression());
        return new Expr(value.type, value.type == Type.VOID ? value.java : "(" + value.java + ")", value.call);
    }

    private Expr integer(ParserRuleContext at, String decimal) {
        var value = new BigInteger(decimal);
        if (value.compareTo(MIN) < 0 || value.compareTo(MAX) > 0) throw error(at, "Integer literal is outside signed 64-bit range.");
        if (analysis != null) analysis.constants.put(at, value.longValueExact());
        return new Expr(Type.INT, value + "L");
    }

    private static String digits(String input) {
        var result = new StringBuilder();
        for (char c : input.toCharArray()) result.append(c >= '०' && c <= '९' ? (char) ('0' + c - '०') : c);
        return result.toString();
    }

    private Expr string(PrimaryContext ctx) { return textLiteral(ctx,decodeString(ctx,ctx.getText())); }

    private String decodeString(ParserRuleContext ctx,String raw) {
        var decoded = new StringBuilder();
        for (int i = 1; i < raw.length() - 1; i++) {
            char c = raw.charAt(i);
            if (c != '\\') { decoded.append(c); continue; }
            c = raw.charAt(++i);
            switch (c) {
                case 'n' -> decoded.append('\n');
                case 'r' -> decoded.append('\r');
                case 't' -> decoded.append('\t');
                case '"', '\\' -> decoded.append(c);
                case 'u' -> { decoded.append((char) Integer.parseInt(raw.substring(i + 1, i + 5), 16)); i += 4; }
                default -> throw error(ctx, "Invalid string escape.");
            }
        }
        return decoded.toString();
    }

    private Expr textLiteral(ParserRuleContext ctx,String value) {
        if (analysis != null) analysis.constants.put(ctx, value);
        var codepoints = new StringJoiner(",");
        int count = 0;
        for (int cp : value.codePoints().toArray()) {
            if (cp >= 0xD800 && cp <= 0xDFFF) throw error(ctx, "Unpaired surrogate in text literal.");
            codepoints.add(Integer.toString(cp));
            count++;
        }
        return new Expr(Type.TEXT, target == Target.JVM
                ? "new String(new int[]{" + codepoints + "},0," + count + ")"
                : "BhashRuntime.text(new int[]{" + codepoints + "})");
    }
}
