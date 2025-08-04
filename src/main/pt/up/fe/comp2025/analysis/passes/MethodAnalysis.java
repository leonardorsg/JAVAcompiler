package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static pt.up.fe.comp2025.ast.Kind.METHOD_DECL;
import static pt.up.fe.comp2025.ast.Kind.RETURN_STMT;
import static pt.up.fe.comp2025.ast.TypeUtils.getParent;

public class MethodAnalysis extends AnalysisVisitor {

    private String methodName;
    @Override
    protected void buildVisitor() {
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit("MethodCallExpr", this::visitArguments);
        addVisit("SimpleMethodCallExpr", this::visitArguments);
        addVisit("ReturnStmt", this::visitReturns);
    }

    private Void visitReturns(JmmNode jmmNode, SymbolTable symbolTable) {
        JmmNode returnExpr = jmmNode.getChild(0); // Obtém a expressão de retorno

        Type methodReturnType = symbolTable.getReturnType(methodName);
        Type returnType = TypeUtils.getType(returnExpr);

        if(methodReturnType.equals(returnType)) {
            return null;
        }

        // Caso especial: return this;
        if (returnExpr.getKind().equals("ThisExpr")) {
            String currentClass = symbolTable.getClassName();
            if (methodReturnType.getName().equals(currentClass)) {
                return null; //Retorno correto, sem erro
            }


            var message = String.format("ERRO: 'this' retornado, mas método espera %s.", methodReturnType.getName());
            addReport(Report.newError(Stage.SEMANTIC, jmmNode.getLine(), jmmNode.getColumn(), message, null));
            return null;
        }
        String kind = returnExpr.getKind();
        if(kind.equals("MethodCallExpr")) {
            String exp = returnExpr.get("exp");
            String result = exp.split("\\(")[0].trim();

            if (result.equals("IdentifierExpr")) {
                JmmNode actualExp = returnExpr.getChild(0);

                String name = actualExp.get("name");

                Type type = TypeUtils.getVariableType(name, methodName, symbolTable);

                for (var i : symbolTable.getImports()) {
                    String[] parts = i.split("\\."); // Split by "."
                    String imports = parts[parts.length - 1]; // Get last part
                    if(Objects.equals(type.getName(), imports))return null;
                }
            }
        }

        if(kind.equals("IdentifierExpr")) {

            String name = returnExpr.get("name");

            Type type = TypeUtils.getVariableType(name, methodName, symbolTable);

            for(var i : symbolTable.getImports()){
                String[] parts = i.split("\\."); // Split by "."
                String imports = parts[parts.length - 1]; // Get last part
                if(Objects.equals(type.getName(), imports))return null;
            }
        }


        //Verificação geral de retorno incompatível
        if (!methodReturnType.equals(returnType)) {
            var message = String.format(
                    "ERRO: Tipo de retorno incorreto. Esperado: %s, encontrado: %s.",
                    methodReturnType.getName(),
                    returnType.getName()
            );
            addReport(Report.newError(Stage.SEMANTIC, jmmNode.getLine(), jmmNode.getColumn(), message, null));
        }

        return null;
    }

    private Void visitMethodDecl(JmmNode jmmNode, SymbolTable symbolTable) {
        methodName = jmmNode.get("name");
        int count = 0;
        List<String> params = new ArrayList<>();
        var classdecl = getParent("ClassDecl", jmmNode);

        for(var method : classdecl.getChildren(METHOD_DECL)){
            if(method.get("name").equals(methodName) ) count++;

            if(count > 1){
                var message = String.format(
                        "ERROR: duplicate method name. %s.",
                        methodName
                );
                addReport(Report.newError(Stage.SEMANTIC, jmmNode.getLine(), jmmNode.getColumn(), message, null));
            }
        }

        for(var param : symbolTable.getParameters(methodName)){
            if(params.contains(param.getName())) {
                var message = String.format(
                        "ERROR: duplicate parameter name. %s.",
                        param.getName()
                );
                addReport(Report.newError(Stage.SEMANTIC, jmmNode.getLine(), jmmNode.getColumn(), message, null));
            } else{
                params.add(param.getName());
            }
        }

        int countReturns=0;
        for(var returns : jmmNode.getChildren(RETURN_STMT)){
            if(countReturns > 0){
                var message = String.format(
                        "ERROR: multiple return statements on %s.",
                        methodName
                );
                addReport(Report.newError(Stage.SEMANTIC, jmmNode.getLine(), jmmNode.getColumn(), message, null));
            }
            countReturns++;
        }

        // Validate main method signature
        if (methodName.equals("main")) {
            validateMainMethod(jmmNode, symbolTable);
        }

        return null;
    }

    private void validateMainMethod(JmmNode methodNode, SymbolTable symbolTable) {
        // Check parameters (should have exactly one parameter: String[] args)
        List<Symbol> parameters = symbolTable.getParameters("main");
        if (parameters.size() != 1) {
            var message = "ERROR: main method must have exactly one parameter of type String[].";
            addReport(Report.newError(Stage.SEMANTIC, methodNode.getLine(), methodNode.getColumn(), message, null));
        } else {
            Symbol param = parameters.get(0);
            Type paramType = param.getType();

            // Check if parameter is String array
            if (!paramType.getName().equals("String") || !paramType.isArray()) {
                var message = "ERROR: main method parameter must be String[].";
                addReport(Report.newError(Stage.SEMANTIC, methodNode.getLine(), methodNode.getColumn(), message, null));
            }
        }
    }

    private Void visitArguments(JmmNode jmmNode, SymbolTable symbolTable) {
        String methodName;
        List<Type> args = new ArrayList<>();

        // Extract method name and argument list depending on the node kind
        if (jmmNode.getKind().equals("MethodCallExpr")) {
            methodName = jmmNode.get("methodName");

            // Check receiver type
            JmmNode receiver = jmmNode.getChild(0);
            Type receiverType = TypeUtils.getType(receiver);

            // Allow imported types
            if (!isValidReceiverType(receiverType, symbolTable)) {
                var message = String.format("ERRO: call to method in type %s.", receiverType.getName());
                addReport(Report.newError(Stage.SEMANTIC, jmmNode.getLine(), jmmNode.getColumn(), message, null));
            }

            // Arguments start from child 1
            for (int i = 1; i < jmmNode.getNumChildren(); i++) {
                args.add(TypeUtils.getType(jmmNode.getChild(i)));
            }

            // For MethodCallExpr on imported types or types that extend imported classes,
            // we should not check if the method exists in our symbol table since we don't
            // have the imported class definitions
            if (isImportedType(receiverType, symbolTable) || extendsImportedClass(receiverType, symbolTable)) {
                return null; // Skip method validation for imported types or classes extending imported types
            }

        } else if (jmmNode.getKind().equals("SimpleMethodCallExpr")) {
            methodName = jmmNode.get("methodName");

            // All children are arguments
            for (JmmNode argNode : jmmNode.getChildren()) {
                args.add(TypeUtils.getType(argNode));
            }

        } else {
            // Not a method call node — should never happen if dispatcher is correct
            return null;
        }

        // Now check the method signature (only for methods in current class)
        if (!symbolTable.getMethods().contains(methodName)) {
            var message = String.format("ERRO: method %s is not defined.", methodName);
            addReport(Report.newError(Stage.SEMANTIC, jmmNode.getLine(), jmmNode.getColumn(), message, null));
            return null;
        }

        List<Symbol> params = symbolTable.getParameters(methodName);
        int fixedParamCount = 0;
        boolean hasVarargs = false;

        for (Symbol param : params) {
            if (Boolean.TRUE.equals(param.getType().getObject("isVarargs"))) {
                hasVarargs = true;
                break;
            }
            fixedParamCount++;
        }

        // Validate arguments
        boolean valid = true;

        if (!hasVarargs) {
            if (args.size() != params.size()) {
                valid = false;
            } else {
                for (int i = 0; i < args.size(); i++) {
                    if (!typesAreEqual(args.get(i), params.get(i).getType())) {
                        valid = false;
                        break;
                    }
                }
            }
        } else {
            if (args.size() < fixedParamCount) {
                valid = false;
            } else {
                for (int i = 0; i < fixedParamCount; i++) {
                    if (!typesAreEqual(args.get(i), params.get(i).getType())) {
                        valid = false;
                        break;
                    }
                }
                // Varargs: all remaining args should be of the vararg type
                Type varargType = params.get(fixedParamCount).getType();
                for (int i = fixedParamCount; i < args.size(); i++) {
                    if (!typesAreEqual(args.get(i), varargType)) {
                        valid = false;
                        break;
                    }
                }
            }
        }

        if (!valid) {
            var message = String.format("ERRO: Incompatible arguments in method %s.", methodName);
            addReport(Report.newError(Stage.SEMANTIC, jmmNode.getLine(), jmmNode.getColumn(), message, null));
        }

        return null;
    }

    private boolean isValidReceiverType(Type type, SymbolTable symbolTable) {
        if (type == null) {
            return true; // Assume valid for imported types that we can't resolve
        }

        String name = type.getName();
        if (name.equals("int") || name.equals("boolean") || name.equals("String")) return false;

        for (String imp : symbolTable.getImports()) {
            String[] parts = imp.split("\\.");
            if (parts[parts.length - 1].equals(name)) return true;
        }

        return true; // assume user-defined class
    }

    private boolean isImportedType(Type type, SymbolTable symbolTable) {
        if (type == null) {
            return true; // Assume it's an imported type if we can't resolve it
        }

        String name = type.getName();

        for (String imp : symbolTable.getImports()) {
            String[] parts = imp.split("\\.");
            if (parts[parts.length - 1].equals(name)) return true;
        }

        return false;
    }

    private boolean extendsImportedClass(Type type, SymbolTable symbolTable) {
        if (type == null) {
            return false; // Can't extend if type is null
        }

        String typeName = type.getName();

        // Check if this type is the current class and if it has a superclass
        if (typeName.equals(symbolTable.getClassName())) {
            String superClass = symbolTable.getSuper();
            if (superClass != null) {
                // Check if the superclass is an imported type
                for (String imp : symbolTable.getImports()) {
                    String[] parts = imp.split("\\.");
                    if (parts[parts.length - 1].equals(superClass)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean typesAreEqual(Type a, Type b) {
        return a.getName().equals(b.getName()) && a.isArray() == b.isArray();
    }

}