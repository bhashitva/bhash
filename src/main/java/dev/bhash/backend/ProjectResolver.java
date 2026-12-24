// SPDX-License-Identifier: Apache-2.0
package dev.bhash.backend;

import dev.bhash.frontend.*;
import dev.bhash.parser.BhashParser;
import dev.bhash.parser.BhashParser.*;
import java.util.*;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.*;

/** Resolves each file's lexical imports into a shared, whole-project symbol graph. */
public final class ProjectResolver {
    private enum Kind { TYPE, FUNCTION }
    private static final Set<String> BUILTINS = Set.of("पढ़ो", "पाठपढ़ो", "लंबाई", "अंश", "अंकपाठ", "पूर्णांकपाठ", "बड़ाअक्षर", "त्रुटि", "यूटीएफ८बफ़र", "यूटीएफ८पाठ");
    private static final class Unit {
        final ProgramContext tree;
        final String pkg;
        final Map<String,Constant> privateConstants = new LinkedHashMap<>();
        final Map<String,String> imports = new HashMap<>();
        final Map<Integer,String> replacements = new HashMap<>();
        final Set<Integer> removed = new HashSet<>();
        int renderedCodePoints;
        Unit(ProgramContext tree) {
            this.tree = tree;
            pkg = tree.packageDecl() == null ? "" : key(tree.packageDecl().qualifiedName().getText());
        }
    }
    private record Members(Set<String> fields, Set<String> methods) {}
    private record Symbol(String full, String lowered, Kind kind, boolean exported, Unit unit, ParserRuleContext declaration) {}
    private record Constant(Unit unit, ConstantDeclContext declaration, boolean exported) {}
    private final Map<String,Constant> constants = new LinkedHashMap<>();
    private final Map<Constant,Object> values = new HashMap<>();
    private final Set<Constant> evaluating = new HashSet<>();
    private final List<Unit> units = new ArrayList<>();
    private final Map<String,Symbol> types = new LinkedHashMap<>(), functions = new LinkedHashMap<>();
    private final Set<String> spellings = new HashSet<>();
    private int next;

    public static Resolution resolve(List<SourceFile> sources) throws CompilationException {
        if(sources.stream().anyMatch(SourceFile::strictNulls)&&sources.stream().anyMatch(s->!s.strictNulls()))
            throw new CompilationException("[BH3105] परियोजना और स्रोत निर्भरताओं में समान nullSafety विकल्प रखें। — Strict and legacy source packages cannot be mixed; migrate dependency manifests and regenerate the lockfile.");
        var trees = new ArrayList<ProgramContext>();
        var errors = new ArrayList<String>();
        for (var source : sources) {
            if(dev.bhash.stdlib.StandardLibrary.reserved(source.name()))throw new CompilationException("Reserved standard library source name.");
            var parsed = source.parse();
            if (parsed.valid()) trees.add(parsed.tree());
            else parsed.diagnostics().forEach(d -> errors.add(d.toString()));
        }
        if (!errors.isEmpty()) throw new CompilationException(String.join("\n", errors));
        return resolveTrees(trees);
    }
    public record Resolution(ProgramContext tree, Map<String,String> names) {
        String describe(String message) {
            var pattern = java.util.regex.Pattern.compile("संकुलित_[0-9]+");
            return pattern.matcher(message).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(names.getOrDefault(m.group(), m.group())));
        }
    }
    static Resolution resolveTrees(List<ProgramContext> trees) throws CompilationException {
        if(trees.isEmpty())throw new CompilationException("Project contains no .bhash source files.");
        for(var input:trees)if(dev.bhash.stdlib.StandardLibrary.reserved(LocatedToken.source(input.start,"")))throw new CompilationException("Reserved standard library source name.");
        var resolver = new ProjectResolver();
        var all=new ArrayList<ProgramContext>();
        for(var input:trees)all.add(AsyncSignatures.normalize(input));
        var library=dev.bhash.stdlib.StandardLibrary.source().parse();
        if(!library.valid())throw new IllegalStateException("Invalid bundled standard library: "+library.diagnostics());
        all.add(library.tree());
        var referenced=new HashSet<String>();
        for(var input:all.subList(0,trees.size()))collectIdentifiers(input,referenced);
        if(referenced.contains(Identifiers.key("संपीड़न"))){
            boolean strict=trees.get(0).start instanceof LocatedToken token && token.strictNulls();
            var foreign=dev.bhash.ffi.ForeignCatalog.declarations(strict).parse();all.add(foreign.tree());collectIdentifiers(foreign.tree(),referenced);
        }
        if(referenced.contains("कार्यफल"))referenced.addAll(List.of("कार्यतंत्र","कार्य","कार्यसीमा","असमकालिकबंदनीय"));
        for(var source:dev.bhash.stdlib.StandardLibrary.implementations(referenced)) {
            var implementation=source.parse();
            if(!implementation.valid())throw new IllegalStateException("Invalid bundled implementation: "+implementation.diagnostics());
            all.add(AsyncSignatures.normalize(implementation.tree()));
        }
        var tree = resolver.resolveProgram(all);
        var names = new HashMap<String,String>();
        for (var table : List.of(resolver.types,resolver.functions))
            for (var symbol : table.values()) names.put(symbol.lowered,symbol.full);
        return new Resolution(tree,Map.copyOf(names));
    }
    private static void collectIdentifiers(ParseTree tree,Set<String> names) {
        if(tree instanceof TerminalNode t&&t.getSymbol().getType()==BhashParser.IDENTIFIER)names.add(key(t.getText()));
        for(int i=0;i<tree.getChildCount();i++)collectIdentifiers(tree.getChild(i),names);
    }
    private static String key(String text) { return Identifiers.key(text); }
    private static String full(Unit unit, String name) { return unit.pkg.isEmpty() ? key(name) : unit.pkg + "." + key(name); }
    static CompilationException error(Token token, String message) {
        return new CompilationException(LocatedToken.source(token, "project") + ":" + token.getLine() + ":"
                + (token.getCharPositionInLine()+1) + ": " + message);
    }
    private ProgramContext resolveProgram(List<ProgramContext> trees) throws CompilationException {
        if (trees.isEmpty()) throw new CompilationException("Project contains no .bhash source files.");
        for (var tree : trees) { units.add(new Unit(tree)); collectSpellings(tree); }
        for (var unit : units) {
            boolean exported = false, fileOnly = false;
            for (int i=0; i<unit.tree.getChildCount(); i++) {
                ParseTree child = unit.tree.getChild(i);
                if (child instanceof TerminalNode t && t.getSymbol().getType() == BhashParser.PUBLIC) { exported = true; continue; }
                if (child instanceof TerminalNode t && t.getSymbol().getType() == BhashParser.PRIVATE) { fileOnly = true; continue; }
                if (child instanceof ConstantDeclContext c) registerConstant(unit, c, exported, fileOnly);
                else if (child instanceof ClassDeclContext c) register(unit, c, c.IDENTIFIER().getSymbol(), Kind.TYPE, exported);
                else if (child instanceof EnumDeclContext c) register(unit, c, c.IDENTIFIER().getSymbol(), Kind.TYPE, exported);
                else if (child instanceof InterfaceDeclContext c) register(unit, c, c.IDENTIFIER().getSymbol(), Kind.TYPE, exported);
                else if (child instanceof FunctionDeclContext f) register(unit, f, f.IDENTIFIER().getSymbol(), Kind.FUNCTION, exported);
                exported = fileOnly = false;
            }
        }
        for (var unit : units) resolveImports(unit);
        for (var constant : constants.values()) evaluate(constant);
        for (var unit : units)
            for (var constant : unit.privateConstants.values()) evaluate(constant);
        var combined = new ProgramContext(null, -1);
        combined.start = trees.get(0).start;
        for (var unit : units) {
            walk(unit.tree, unit, new ArrayDeque<>(), Set.of(), new Members(Set.of(),Set.of()));
            var lowered = lower(unit);
            for (int i=0;i<lowered.getChildCount();i++) {
                ParseTree child = lowered.getChild(i);
                if (child instanceof ParserRuleContext declaration) combined.addChild(declaration);
            }
        }
        var last = trees.get(trees.size()-1).EOF();
        combined.addChild(new TerminalNodeImpl(last.getSymbol()));
        combined.stop = last.getSymbol();
        return combined;
    }
    private void collectSpellings(ParseTree node) {
        if (node instanceof TerminalNode t) spellings.add(key(t.getText()));
        else for (int i=0;i<node.getChildCount();i++) collectSpellings(node.getChild(i));
    }
    private void registerConstant(Unit unit, ConstantDeclContext declaration, boolean exported, boolean fileOnly)
            throws CompilationException {
        Token token = declaration.IDENTIFIER().getSymbol();
        String name = key(token.getText());
        String full = full(unit, name);
        if (BUILTINS.contains(name) || CollectionTypes.builtin(name) || name.equals(key("अपवाद"))
                || name.equals(key("मुख्य")) || dev.bhash.stdlib.StandardLibrary.owns(full))
            throw error(token, "Reserved constant name: " + name);
        var table = fileOnly ? unit.privateConstants : constants;
        if (table.putIfAbsent(fileOnly ? name : full, new Constant(unit, declaration, exported)) != null)
            throw error(token, "Duplicate constant: " + full);
    }

    private Constant constant(Unit unit, String name, Token at) throws CompilationException {
        name = key(name);
        if (!name.contains(".")) {
            var local = unit.privateConstants.get(name);
            if (local != null) return local;
            name = unit.imports.getOrDefault(name, full(unit, name));
        }
        var constant = constants.get(name);
        if (constant != null && !constant.exported && !constant.unit.pkg.equals(unit.pkg))
            throw error(at, "Declaration is not public outside its package: " + name);
        return constant;
    }

    private Object evaluate(Constant constant) throws CompilationException {
        if (values.containsKey(constant)) return values.get(constant);
        var declaration = constant.declaration;
        if (!evaluating.add(constant))
            throw error(declaration.start, "Circular constant dependency: " + declaration.IDENTIFIER().getText());
        var evaluator = new ConstantExpression(name -> {
            var dependency = constant(constant.unit, name.getText(), name.start);
            if (dependency == null) throw error(name.start, "Unknown constant: " + name.getText());
            return evaluate(dependency);
        });
        Object value = evaluator.evaluate(declaration);
        evaluating.remove(constant);
        values.put(constant, value);
        return value;
    }

    private void register(Unit unit, ParserRuleContext declaration, Token name, Kind kind, boolean exported) throws CompilationException {
        String shortName = key(name.getText()), full = full(unit, shortName);
        if(dev.bhash.stdlib.StandardLibrary.owns(full)&&!dev.bhash.stdlib.StandardLibrary.reserved(LocatedToken.source(name,"")))
            throw error(name,"Reserved standard library declaration: "+full);
        if (kind == Kind.TYPE && (CollectionTypes.builtin(shortName) || shortName.equals(key("अपवाद")))) throw error(name,"Reserved built-in type: " + shortName);
        if (kind == Kind.FUNCTION && BUILTINS.contains(shortName)) {
            if (((FunctionDeclContext)declaration).typeParameters()!=null) throw error(name,"Reserved function cannot be generic: " + shortName);
            throw error(name, "Duplicate or reserved function: " + shortName);
        }
        var table = kind == Kind.TYPE ? types : functions;
        var old = table.get(full);
        if (old != null && kind == Kind.TYPE) {
            boolean plainClasses = old.declaration instanceof ClassDeclContext a && a.typeParameters()==null
                    && declaration instanceof ClassDeclContext b && b.typeParameters()==null;
            Token previous = old.declaration instanceof ClassDeclContext c ? c.IDENTIFIER().getSymbol()
                    : old.declaration instanceof EnumDeclContext e ? e.IDENTIFIER().getSymbol()
                    : ((InterfaceDeclContext) old.declaration).IDENTIFIER().getSymbol();
            throw error(name, (plainClasses ? "Duplicate class: " : "Duplicate type declaration: ") + full
                    + " — " + Identifiers.describe(name.getText()) + " matches " + Identifiers.describe(previous.getText())
                    + " at " + LocatedToken.source(previous,"project") + ":" + previous.getLine() + ":" + (previous.getCharPositionInLine()+1));
        }
        if (old != null && old.exported != exported) throw error(name, "Overloads must have identical package visibility: " + full);
        String lowered;
        if (old != null) lowered = old.lowered;
        else if (shortName.equals(key("मुख्य")) && kind == Kind.FUNCTION) lowered = "मुख्य";
        else {
            do { lowered = "संकुलित_" + next++; } while (!spellings.add(lowered));
        }
        if (old == null) table.put(full, new Symbol(full, lowered, kind, exported, unit, declaration));
        unit.replacements.put(name.getTokenIndex(), lowered);
    }
    private void resolveImports(Unit unit) throws CompilationException {
        for (var declaration : unit.tree.constantDecl()) {
            String name = key(declaration.IDENTIFIER().getText());
            String full = full(unit, name);
            if (types.containsKey(full) || functions.containsKey(full)
                    || unit.privateConstants.containsKey(name) && constants.containsKey(full))
                throw error(declaration.start, "Constant conflicts with declaration: " + full);
        }
        for (var declaration : unit.tree.importDecl()) {
            String name = key(declaration.qualifiedName().getText());
            Symbol type = types.get(name), function = functions.get(name);
            var imported = constants.get(name);
            if (imported != null && !imported.exported && !imported.unit.pkg.equals(unit.pkg))
                throw error(declaration.start, "Declaration is not public outside its package: " + name);
            if (type == null && function == null && imported == null) throw error(declaration.start, "Unknown import: " + name);
            if (type != null) accessible(type, unit, declaration.start);
            if (function != null) accessible(function, unit, declaration.start);
            String alias = declaration.IDENTIFIER() == null
                    ? name.substring(name.lastIndexOf('.')+1) : key(declaration.IDENTIFIER().getText());
            if (BUILTINS.contains(alias) || CollectionTypes.builtin(alias) || alias.equals(key("अपवाद")) || alias.equals(key("मुख्य"))) throw error(declaration.start, "Reserved import name: " + alias);
            if (unit.imports.putIfAbsent(alias, name) != null) throw error(declaration.start, "Duplicate or ambiguous import: " + alias);
            if (unit.privateConstants.containsKey(alias)
                    || constants.containsKey(full(unit, alias)) && !full(unit, alias).equals(name))
                throw error(declaration.start, "Import conflicts with constant: " + alias);
            for (var table : List.of(types, functions)) {
                var local = table.get(full(unit, alias));
                if (local != null && !local.full.equals(name)) throw error(declaration.start, "Import conflicts with package declaration: " + alias);
            }
        }
    }
    private static void accessible(Symbol symbol, Unit unit, Token at) throws CompilationException {
        if (!symbol.unit.pkg.equals(unit.pkg) && !symbol.exported)
            throw error(at, "Declaration is not public outside its package: " + symbol.full);
    }
    private Symbol lookup(Unit unit, String name, Kind kind, Token at) throws CompilationException {
        var table = kind == Kind.TYPE ? types : functions;
        name = key(name);
        Symbol symbol;
        if (name.contains(".")) symbol = table.get(name);
        else {
            String imported = unit.imports.get(name);
            symbol = table.get(imported == null ? full(unit,name) : imported);
            if(symbol==null && kind==Kind.TYPE && Set.of("कार्यफल","निरस्तीकरणचिह्न","निरस्तीकरणस्रोत").contains(name))symbol=table.get("मानक."+name);
        }
        if (symbol != null) accessible(symbol,unit,at);
        return symbol;
    }
    private Set<String> parameters(TypeParametersContext parameters, Set<String> outer) {
        var result = new HashSet<>(outer);
        if (parameters != null) for (var id : parameters.IDENTIFIER()) result.add(key(id.getText()));
        return result;
    }
    private String typeSpelling(ValueTypeContext type) {
        var name = new StringBuilder(type.IDENTIFIER().getText());
        for (var part : type.typeQualifier()) name.append('.').append(part.IDENTIFIER().getText());
        return name.toString();
    }
    private Members members(Unit unit, ParserRuleContext declaration, Set<ParserRuleContext> seen) throws CompilationException {
        var fields = new HashSet<String>();
        var methods = new HashSet<String>();
        var result = new Members(fields,methods);
        if (!seen.add(declaration)) return result;
        List<ValueTypeContext> parents = new ArrayList<>();
        if (declaration instanceof ClassDeclContext c) {
            for (var m : c.classMember()) {
                if (m.fieldDecl()!=null) fields.add(key(m.fieldDecl().IDENTIFIER().getText()));
                if (m.functionDecl()!=null) methods.add(key(m.functionDecl().IDENTIFIER().getText()));
            }
            if (c.valueType()!=null) parents.add(c.valueType());
        } else if (declaration instanceof InterfaceDeclContext c) {
            for (var f : c.functionDecl()) methods.add(key(f.IDENTIFIER().getText()));
            if (c.typeList()!=null) parents.addAll(c.typeList().valueType());
        }
        if (declaration instanceof ClassDeclContext c && c.RECORD()!=null && c.parameters()!=null)
            for (var parameter:c.parameters().parameter()) fields.add(key(parameter.IDENTIFIER().getText()));
        for (var parent : parents) if (parent.IDENTIFIER()!=null) {
            boolean shadowed=declaration instanceof ClassDeclContext c && c.typeParameters()!=null
                    && c.typeParameters().IDENTIFIER().stream().anyMatch(id->key(id.getText()).equals(key("अपवाद")));
            if (key(typeSpelling(parent)).equals(key("अपवाद")) && !shadowed) {
                fields.add(key("संदेश"));
                continue;
            }
            Symbol base = lookup(unit,typeSpelling(parent),Kind.TYPE,parent.start);
            if (base!=null) {
                var inherited = members(base.unit,base.declaration,seen);
                fields.addAll(inherited.fields); methods.addAll(inherited.methods);
            }
        }
        return result;
    }
    private boolean bound(Deque<Set<String>> scopes, Members members, String name, boolean call) {
        return members.fields.contains(name) || call && members.methods.contains(name)
                || scopes.stream().anyMatch(s -> s.contains(name));
    }
    private void walk(ParseTree node, Unit unit, Deque<Set<String>> scopes, Set<String> typeParameters, Members members) throws CompilationException {
        if(node instanceof MatchExpressionArmContext arm) {
            if(arm.matchPattern()!=null)walk(arm.matchPattern(),unit,scopes,typeParameters,members);
            var locals=new HashSet<String>();patternBindings(arm.matchPattern(),locals);scopes.push(locals);
            if(arm.guard!=null)walk(arm.guard,unit,scopes,typeParameters,members);
            walk(arm.result,unit,scopes,typeParameters,members);scopes.pop();return;
        }
        if(node instanceof MatchStatementArmContext arm) {
            if(arm.matchPattern()!=null)walk(arm.matchPattern(),unit,scopes,typeParameters,members);
            var locals=new HashSet<String>();patternBindings(arm.matchPattern(),locals);scopes.push(locals);
            if(arm.guard!=null)walk(arm.guard,unit,scopes,typeParameters,members);
            walk(arm.block(),unit,scopes,typeParameters,members);scopes.pop();return;
        }
        if(node instanceof PatternNameContext pattern) {
            var ids=new ArrayList<TerminalNode>();ids.add(pattern.IDENTIFIER(0));
            for(var q:pattern.typeQualifier())ids.add(q.IDENTIFIER());
            if(pattern.typeArguments()==null&&pattern.IDENTIFIER().size()>1)ids.add(pattern.IDENTIFIER(1));
            if(ids.size()!=1||!ids.get(0).getText().equals("_")) {
                Symbol found=null;int length=0;
                for(int count=ids.size();count>0;count--){String name=String.join(".",ids.subList(0,count).stream().map(ParseTree::getText).toList());found=lookup(unit,name,Kind.TYPE,pattern.start);if(found!=null){length=count;break;}}
                if(found==null)throw error(pattern.start,"Unknown pattern type: "+pattern.getText());
                replace(unit,ids.get(0).getSymbol(),ids.get(length-1).getSymbol(),found.lowered);
            }
        }
        if (node instanceof PackageDeclContext || node instanceof ImportDeclContext || node instanceof ConstantDeclContext) return;
        if (node instanceof TypeParametersContext parameters) {
            var scope=parameters(parameters,typeParameters);
            for(var constraint:parameters.typeConstraint())walk(constraint,unit,scopes,scope,members);
            return;
        }
        if (node instanceof ClassDeclContext c) {
            typeParameters = parameters(c.typeParameters(),typeParameters);
            members = members(unit,c,new HashSet<>());
        } else if (node instanceof InterfaceDeclContext c) {
            typeParameters = parameters(c.typeParameters(),typeParameters);
            members = members(unit,c,new HashSet<>());
        }
        if (node instanceof CatchClauseContext clause) {
            walk(clause.parameter().valueType(),unit,scopes,typeParameters,members);
            scopes.push(new HashSet<>(Set.of(key(clause.parameter().IDENTIFIER().getText()))));
            walk(clause.block(),unit,scopes,typeParameters,members);
            scopes.pop(); return;
        }
        if (node instanceof ForeachStatementContext loop) {
            for (var parameter:loop.parameter()) walk(parameter.valueType(),unit,scopes,typeParameters,members);
            walk(loop.expression(),unit,scopes,typeParameters,members);
            var locals=new HashSet<String>();
            for (var parameter:loop.parameter()) locals.add(key(parameter.IDENTIFIER().getText()));
            scopes.push(locals);
            walk(loop.block(),unit,scopes,typeParameters,members);
            scopes.pop();
            return;
        }
        boolean callable = node instanceof FunctionDeclContext || node instanceof ConstructorDeclContext || node instanceof LambdaExpressionContext;
        if (callable) {
            ParametersContext params = node instanceof FunctionDeclContext f ? f.parameters() : node instanceof LambdaExpressionContext l ? l.parameters() : ((ConstructorDeclContext)node).parameters();
            if (node instanceof FunctionDeclContext f) typeParameters = parameters(f.typeParameters(),typeParameters);
            var locals = new HashSet<String>();
            if (params!=null) for (var param : params.parameter()) locals.add(key(param.IDENTIFIER().getText()));
            scopes.push(locals);
        }
        boolean block = node instanceof BlockContext || node instanceof SwitchSectionContext;
        if (block) scopes.push(new HashSet<>());
        if (node instanceof ValueTypeContext type && type.IDENTIFIER()!=null) {
            String name = typeSpelling(type);
            if (!(type.typeQualifier().isEmpty() && (typeParameters.contains(key(name)) || CollectionTypes.builtin(name) || name.equals(key("अपवाद"))))) {
                Symbol symbol = lookup(unit,name,Kind.TYPE,type.start);
                if (symbol == null) {
                    boolean base = type.getParent() instanceof ClassDeclContext c && c.valueType()==type;
                    boolean construction = type.getParent() instanceof PrimaryContext p && p.NEW()!=null;
                    throw error(type.start,(base ? "Unknown base class: " : construction ? "Unknown class: " : "Unknown type: ") + name);
                }
                for(var ancestor=type.getParent();ancestor!=null;ancestor=ancestor.getParent())if(ancestor instanceof ClassDeclContext family&&family.unionKeyword()!=null){
                    var declaration=types.get(full(unit,key(family.IDENTIFIER().getText())));
                    if(declaration!=null&&declaration.exported&&!symbol.exported)throw error(type.start,"[BH3303] सार्वजनिक विकल्पसमूह का payload प्रकार भी सार्वजनिक होना चाहिए।");break;
                }
                replace(unit,type.IDENTIFIER().getSymbol(),type.typeQualifier().isEmpty() ? type.IDENTIFIER().getSymbol()
                        : type.typeQualifier(type.typeQualifier().size()-1).stop,symbol.lowered);
            }
        }
        if (node instanceof CaseValueContext label && label.qualifiedName()!=null) {
            var value = constant(unit, label.qualifiedName().getText(), label.start);
            if (value != null) {
                Object literal = values.get(value);
                if (literal instanceof Double) throw error(label.start, "Real constants cannot label a selection.");
                replace(unit, label.start, label.stop, ConstantExpression.literal(literal));
                return;
            }
            var ids=label.qualifiedName().IDENTIFIER();
            if (ids.size()<2) throw error(label.start,"Enum case requires Type.Member.");
            String path=String.join(".",ids.subList(0,ids.size()-1).stream().map(id->key(id.getText())).toList());
            Symbol symbol=lookup(unit,path,Kind.TYPE,label.start);
            if (symbol==null) throw error(label.start,"Unknown enum type: "+path);
            replace(unit,ids.get(0).getSymbol(),ids.get(ids.size()-2).getSymbol(),symbol.lowered);
        }
        if (node instanceof PostfixContext postfix) resolvePostfix(postfix,unit,scopes,members,typeParameters);
        if (!(node instanceof TerminalNode)) for (int i=0;i<node.getChildCount();i++) walk(node.getChild(i),unit,scopes,typeParameters,members);
        if (node instanceof VariableDeclContext variable && !scopes.isEmpty()) scopes.peek().add(key(variable.IDENTIFIER().getText()));
        if (block) scopes.pop();
        if (callable) scopes.pop();
    }
    private static void patternBindings(MatchPatternContext pattern,Set<String> names) {
        if(pattern==null)return;
        if(pattern.CONST()!=null)names.add(key(pattern.IDENTIFIER().getText()));
        for(var child:pattern.matchPattern())patternBindings(child,names);
    }
    private void resolvePostfix(PostfixContext postfix, Unit unit, Deque<Set<String>> scopes, Members members,
            Set<String> typeParameters) throws CompilationException {
        var p = postfix.primary();
        if (p.IDENTIFIER()==null) return;
        Token first = p.IDENTIFIER().getSymbol();
        String name = key(first.getText());
        if (bound(scopes,members,name,p.LPAREN()!=null)) return;
        if (p.LPAREN() == null && p.typeArguments() == null && !typeParameters.contains(name)) {
            var value = constant(unit, name, first);
            if (value != null) {
                replaceConstant(unit, postfix, first, value);
                return;
            }
        }
        // A visible short type name is a receiver, even if a root package has the same spelling.
        if (p.LPAREN()==null && !typeParameters.contains(name)) {
            Symbol receiver = lookup(unit,name,Kind.TYPE,first);
            if (receiver!=null) {
                unit.replacements.put(first.getTokenIndex(),receiver.lowered);
                return;
            }
        }
        // A qualified type receiver or function call consumes only its symbolic prefix, leaving member access intact.
        if (p.LPAREN()==null && p.typeArguments()==null && !postfix.postfixPart().isEmpty()) {
            String path = name;
            Symbol match = null;
            PostfixPartContext end = null;
            for (var part : postfix.postfixPart()) {
                if (part.IDENTIFIER()==null) break;
                path += "." + key(part.IDENTIFIER().getText());
                if (part.LPAREN() == null && part.typeArguments() == null && part.DOT() != null) {
                    var value = constant(unit, path, first);
                    if (value != null) {
                        replaceConstant(unit, postfix, part.stop, value);
                        return;
                    }
                }
                Symbol candidate = (part.LPAREN()==null ? types : functions).get(path);
                if(candidate==null && part.LPAREN()==null)candidate=functions.get(path);
                if (candidate!=null) { match=candidate; end=part; }
                if (part.LPAREN()!=null || part.typeArguments()!=null) break;
            }
            if (match!=null) {
                accessible(match,unit,first);
                replace(unit,first,end.IDENTIFIER().getSymbol(),match.lowered);
                return;
            }
        }
        Symbol symbol = lookup(unit,name,p.LPAREN()==null ? Kind.TYPE : Kind.FUNCTION,first);
        if (symbol==null && p.LPAREN()==null) symbol=lookup(unit,name,Kind.FUNCTION,first);
        if (symbol!=null && (p.LPAREN()!=null || !typeParameters.contains(name))) unit.replacements.put(first.getTokenIndex(),symbol.lowered);
        else if (name.equals(key("मुख्य")) && p.LPAREN()!=null) throw error(first,"Undefined function in this package: मुख्य");
    }
    private void replaceConstant(Unit unit, PostfixContext postfix, Token end, Constant constant)
            throws CompilationException {
        if (postfix.getParent() instanceof AssignmentContext && end == postfix.stop)
            throw error(postfix.start, "Cannot assign to constant: " + postfix.getText());
        String literal = ConstantExpression.literal(values.get(constant));
        replace(unit, postfix.start, end, "(" + literal + ")");
    }

    private void replace(Unit unit, Token first, Token last, String text) {
        unit.replacements.put(first.getTokenIndex(),text);
        for (int i=first.getTokenIndex()+1;i<=last.getTokenIndex();i++) unit.removed.add(i);
    }
    private ProgramContext lower(Unit unit) throws CompilationException {
        var text = new StringBuilder();
        var origins = new TreeMap<Integer,Token>();
        render(unit.tree,unit,text,origins);
        var parsed = Frontend.parse(LocatedToken.source(unit.tree.start,"project"),text.toString());
        if (!parsed.valid()) throw new CompilationException("Internal package resolution error: " + parsed.diagnostics());
        remap(parsed.tree(),origins);
        return parsed.tree();
    }
    private void render(ParseTree node, Unit unit, StringBuilder text, NavigableMap<Integer,Token> origins) throws CompilationException {
        if (node instanceof PackageDeclContext || node instanceof ImportDeclContext || node instanceof ConstantDeclContext) return;
        if (node instanceof ShiftOperatorContext operator) {
            origins.put(unit.renderedCodePoints,operator.start);
            String value=operator.getText();
            text.append(value).append(' ');unit.renderedCodePoints+=value.codePointCount(0,value.length())+1;
            return;
        }
        if (node instanceof TerminalNode t) {
            Token token = t.getSymbol();
            if (token.getType()==Token.EOF || unit.removed.contains(token.getTokenIndex())) return;
            if (t.getParent() instanceof ProgramContext &&
                    (token.getType()==BhashParser.PUBLIC || token.getType()==BhashParser.PRIVATE)) return;
            origins.put(unit.renderedCodePoints,token);
            String value=unit.replacements.getOrDefault(token.getTokenIndex(),token.getText());
            text.append(value).append(' ');unit.renderedCodePoints+=value.codePointCount(0,value.length())+1;
        } else {
            for (int i=0;i<node.getChildCount();i++) render(node.getChild(i),unit,text,origins);
        }
    }
    static void remap(ParseTree node, NavigableMap<Integer,Token> origins) {
        if (node instanceof TerminalNode t && t.getSymbol() instanceof LocatedToken token) {
            var origin = origins.floorEntry(token.getStartIndex());
            if (origin!=null) token.locate(origin.getValue());
        } else for (int i=0;i<node.getChildCount();i++) remap(node.getChild(i),origins);
    }
}
