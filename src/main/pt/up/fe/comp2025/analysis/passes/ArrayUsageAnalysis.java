package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCheck;

import static pt.up.fe.comp2025.ast.TypeUtils.getExprType;
import static pt.up.fe.comp2025.ast.TypeUtils.getVariableType;

public class ArrayUsageAnalysis extends AnalysisVisitor {

    private String methodName;
    private String arrayName;
    private int arraySize;
    @Override
    protected void buildVisitor(){
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit("NewArrayExpr", this::visitArrayDecl);
        addVisit("ArrayAccessExpr", this::visitArrayName);
        addVisit("ArrayAssignStmt", this::visitArrayAssign);

    }

    private Void visitArrayAssign(JmmNode jmmNode, SymbolTable symbolTable) {

        String arrayVarName = jmmNode.get("name");
        JmmNode indexExpr = jmmNode.getChild(0);
        JmmNode valueExpr = jmmNode.getChild(1);

        var indexType = TypeUtils.getExprType(indexExpr);
        var valueType = TypeUtils.getExprType(valueExpr);

        if (!indexType.getName().equals("int")) {
            var message = String.format("Array index must be of type int.");
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
        }

        // Look up the array's declared type in the current method
        var arraySymbol = symbolTable.getLocalVariables(methodName).stream()
                .filter(sym -> sym.getName().equals(arrayVarName))
                .findFirst()
                .orElseGet(() -> symbolTable.getParameters(methodName).stream()
                        .filter(sym -> sym.getName().equals(arrayVarName))
                        .findFirst()
                        .orElseGet(() -> symbolTable.getFields().stream()
                                .filter(sym -> sym.getName().equals(arrayVarName))
                                .findFirst()
                                .orElse(null)));

        if (arraySymbol == null) {
            var message = String.format("ERRO: Variable '%s' not found.", arrayVarName);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
            return null;
        }

        if (!arraySymbol.getType().isArray()) {
            var message = String.format("ERRO: Variable '%s' is not an array.", arrayVarName);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
            return null;
        }

        String expectedType = arraySymbol.getType().getName();

        if (!valueType.getName().equals(expectedType)) {
            var message = String.format(
                    "ERRO: Cannot assign value of type '%s' to array of '%s'.",
                    valueType.getName(),
                    expectedType
            );
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
        }

        return null;
    }


    private Void visitArrayDecl(JmmNode jmmNode, SymbolTable symbolTable) {

        System.out.println("Declaration");

        var parent = jmmNode.getParent();

        if(parent != null) {return null;}

        while(true){
            if(parent.getKind().equals("AssignmentStmt") && parent.get("exp").contains("NewArrayExpr")) break;
            parent = parent.getParent();
        }
        this.arrayName = parent.get("name");
        var aux = jmmNode.getChild(0);
        this.arraySize = Integer.parseInt(aux.get("value"));

        return null;
    }

    private Void visitMethodDecl(JmmNode jmmNode, SymbolTable symbolTable) {
        methodName = jmmNode.get("name");
        return null;
    }

    private Void visitArrayName(JmmNode jmmNode, SymbolTable symbolTable) {

        System.out.println("Access");

        System.out.println(jmmNode.getChild(0).getKind());

        var n = jmmNode.getChild(0);
        var arrayName = "";

        if(jmmNode.getChild(0).getKind().equals("MethodCallExpr")) {

            if(!TypeUtils.getExprType(n).isArray()){
                var message = String.format("Trying to index something that isnt an array.", arrayName);
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        jmmNode.getLine(),
                        jmmNode.getColumn(),
                        message,
                        null)
                );
            };

            return null;
        }
        else{
            arrayName = n.get("name");
        };


        var arrayIndex = jmmNode.getChild(1);
        boolean nameWrong = true;
        boolean indexWrong = true;

        System.out.println("visit = " + TypeUtils.getExprType(arrayIndex).getName());

        if(!TypeUtils.getExprType(arrayIndex).getName().equals("int")) {
            var message = String.format("Array Index must be an integer.", arrayName);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
        }


        SpecsCheck.checkNotNull(methodName, () -> "Expected current method to be set");

        for(var field : symbolTable.getFields()){
            if(field.getName().equals(arrayName)){
                if(field.getType().isArray() || field.getType().getObject("isVarargs").equals(true)){
                    nameWrong = false;
                }
            }

        }

        for(var local : symbolTable.getLocalVariables(methodName)){
            if(local.getName().equals(arrayName)){
                if(local.getType().isArray() || local.getType().getObject("isVarargs").equals(true)){
                    nameWrong = false;
                }
            }

        }

        for(var param : symbolTable.getParameters(methodName)){
            if(param.getName().equals(arrayName)){
                if(param.getType().isArray() || param.getType().getObject("isVarargs").equals(true)){
                    nameWrong = false;
                }
            }
        }



        // Create error report
        if(nameWrong) {
            var message = String.format("ERRO: Variable '%s' is not an array.", arrayName);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
        }

        if(!arrayIndex.getKind().equals("IntLiteralExpr")){
            if(arrayIndex.getKind().equals("IdentifierExpr")){
                var indexName = arrayIndex.get("name");

                for(var field : symbolTable.getFields()){
                    if(field.getName().equals(indexName)){
                        if(field.getType().getName().equals("int")){
                            indexWrong = false;
                        }
                    }

                }

                for(var local : symbolTable.getLocalVariables(methodName)){
                    if(local.getName().equals(indexName)){
                        if(local.getType().getName().equals("int")){
                            indexWrong = false;
                        }
                    }

                }

                for(var param : symbolTable.getParameters(methodName)){
                    if(param.getName().equals(indexName)){
                        if(param.getType().getName().equals("int")){
                            indexWrong = false;
                        }
                    }

                }


            }
            else if(arrayIndex.getKind().equals("BinaryOpExpr")) {
                var left = arrayIndex.getChild(0);
                var right = arrayIndex.getChild(1);
                var op = arrayIndex.get("op");

                // Só aceitamos operações aritméticas como índices válidos
                boolean leftIsInt = isIntegerExpression(left, symbolTable);
                boolean rightIsInt = isIntegerExpression(right, symbolTable);

                if(leftIsInt && rightIsInt) {
                    indexWrong = false;
                }

            }
        }else if(arrayIndex.getKind().equals("IntLiteralExpr")) indexWrong = false;

        if(arrayIndex.isInstance("MethodCallExpr")){
            var thisMethod = arrayIndex.get("methodName");
            for(var method: symbolTable.getMethods()){
                if(method.equals(thisMethod)){
                    if(symbolTable.getReturnType(method).getName().equals("int")) indexWrong = false;
                }
            }
            var importedName = getExprType(arrayIndex.getChild(0)).getName();
            for(var imports : symbolTable.getImports()){
                if(importedName.contains(imports)) indexWrong = false;
            }
        }

        if(arrayIndex.isInstance("ArrayAccessExpr")) indexWrong = false;

        if(indexWrong) {
            // Create error report
            var message = String.format("ERRO: Variable '%s' index is not an int.", arrayName);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
        }

        return null;


    }

    private boolean isIntegerExpression(JmmNode expr, SymbolTable symbolTable) {
        if(expr.getKind().equals("IntLiteralExpr")) {
            return true;
        }
        if(expr.getKind().equals("LengthAccessExpr")) return true;
        if(expr.getKind().equals("IdentifierExpr")) {
            var name = expr.get("name");

            for(var field : symbolTable.getFields()){
                if(field.getName().equals(name) && field.getType().getName().equals("int")) {
                    return true;
                }
            }
            for(var local : symbolTable.getLocalVariables(methodName)){
                if(local.getName().equals(name) && local.getType().getName().equals("int")) {
                    return true;
                }
            }
            for(var param : symbolTable.getParameters(methodName)){
                if(param.getName().equals(name) && param.getType().getName().equals("int")) {
                    return true;
                }
            }
        }
        if(expr.getKind().equals("BinaryOpExpr")) {
            return isIntegerExpression(expr.getChild(0), symbolTable) &&
                    isIntegerExpression(expr.getChild(1), symbolTable);
        }
        return false;
    }

}
