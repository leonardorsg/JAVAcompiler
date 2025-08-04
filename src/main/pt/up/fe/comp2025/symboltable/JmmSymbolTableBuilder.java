package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static pt.up.fe.comp2025.ast.Kind.*;

public class JmmSymbolTableBuilder {

    // In case we want to already check for some semantic errors during symbol table building.
    private List<Report> reports;

    public List<Report> getReports() {
        return reports;
    }

    private static Report newError(JmmNode node, String message) {
        return Report.newError(
                Stage.SEMANTIC,
                node.getLine(),
                node.getColumn(),
                message,
                null);
    }

    public JmmSymbolTable build(JmmNode root) {

        reports = new ArrayList<>();

        var classDecl = root.getObject("classNode", JmmNode.class);
        SpecsCheck.checkArgument(Kind.CLASS_DECL.check(classDecl), () -> "Expected a class declaration: " + classDecl);
        String className = classDecl.get("name");
        var methods = buildMethods(classDecl);
        var returnTypes = buildReturnTypes(classDecl);
        var params = buildParams(classDecl);
        var locals = buildLocals(classDecl);
        var imports = buildImports(root);
        var supers = buildSuper(classDecl);
        var fields = buildFields(classDecl);

        JmmSymbolTable symbolTable = new JmmSymbolTable(className, methods, returnTypes, params, locals, imports, supers, fields);

        return symbolTable;
    }

    private List<Symbol> buildFields(JmmNode classDecl) {
        List<Symbol> fields = new ArrayList<>();
        for (var child : classDecl.getChildren(VAR_DECL)){
            var symbol = TypeUtils.getSymbol(child, "typeNode");
            fields.add(symbol);

        }
        return fields;
    }

    private String buildSuper(JmmNode classDecl) {
        String superName = "java.lang.Object";

        if(classDecl.hasAttribute("superclass")) {
            superName = classDecl.get("superclass");
        }

        return superName;
    }

    private List<String> buildImports(JmmNode classDecl) {
        var result = new ArrayList<String>();
        for (var child : classDecl.getChildren()) {
            if(child.getKind().equals("ImportDecl")) {
                String imports = child.get("name").substring(0, child.get("name").length());

                for(var subImport : child.getChildren("Sub")){
                    imports += "." + subImport.get("subImport");
                }

                result.add(imports);
            }

        }
        return result;

    }


    private Map<String, Type> buildReturnTypes(JmmNode classDecl) {
        Map<String, Type> map = new HashMap<>();
        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            Type type = getMethodReturnType(method);
            map.put(name, type);
        }
        return map;
    }

    private Type getMethodReturnType(JmmNode method) {
        boolean isArray = false;
        String returnType = "void";  // Valor padrão seguro


        for (var ret : method.getChildren("Type")) {

            switch (ret.getKind()) {
                case "ArrayType": returnType = "int"; isArray = true; break;
                case "VarargsType": returnType = "int"; break;
                case "StringType": returnType = "String"; break;
                case "IntType": returnType = "int"; break;
                case "BooleanType": returnType = "boolean"; break;
                case "StringArrayType": returnType = "String"; isArray = true; break;
                case "ClassType":
                    if (ret.hasAttribute("className")) {
                        returnType = ret.get("className");
                    } else {
                        System.out.println("ERRO: Tipo `ClassType` sem className em " + method.get("name"));
                    }
                    break;
                default:
                    break;
            }
        }


        if (returnType == null) {
            System.out.println("ERRO: Tipo de retorno não encontrado para método " + method.get("name"));
            return new Type("unknown", false);  // Retorna um tipo seguro
        }

        return new Type(returnType, isArray);
    }



    private Map<String, List<Symbol>> buildParams(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            List<Symbol> params = new ArrayList<>();

            for(var param : method.getChildren(PARAM)) {

                var symbol = TypeUtils.getSymbol(param, "typeNode");
                params.add(symbol);
            }

            map.put(name, params);
        }

        return map;
    }

    private Map<String, List<Symbol>> buildLocals(JmmNode classDecl) {

        var map = new HashMap<String, List<Symbol>>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");

            List<Symbol> locals = new ArrayList<>();
            for (var varDecl : method.getChildren(VAR_DECL)) {
                var symbol = TypeUtils.getSymbol(varDecl, "typeNode");
                locals.add(symbol);
            }

            map.put(name, locals);
        }

        return map;
    }

    private List<String> buildMethods(JmmNode classDecl) {

        var methods = classDecl.getChildren(METHOD_DECL).stream()
                .map(method -> method.get("name"))
                .toList();

        return methods;
    }


}
