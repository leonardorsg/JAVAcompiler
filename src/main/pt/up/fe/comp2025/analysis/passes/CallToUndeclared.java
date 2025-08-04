package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.Objects;

import static pt.up.fe.comp2025.ast.TypeUtils.getExprType;

public class CallToUndeclared extends AnalysisVisitor {

    private String className;

    @Override
    protected void buildVisitor(){
        addVisit("NewObjectExpr", this::getClass);
        addVisit("MethodCallExpr", this::visitFunction);
    }

    private Void visitMethodDecl(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }

    private Void getClass(JmmNode jmmNode, SymbolTable symbolTable) {

        className = jmmNode.get("object");
        return null;
    }

    private Void visitFunction(JmmNode jmmNode, SymbolTable symbolTable) {

        String methodName = jmmNode.get("methodName");
        String thisClass = symbolTable.getClassName();
        String superClass = symbolTable.getSuper();

        String exp = jmmNode.get("exp");
        String result = exp.split("\\(")[0].trim();

        if(result.equals("IdentifierExpr")) {

            JmmNode j = jmmNode.getChild(0);
            String name = j.get("name");

            Type type = TypeUtils.getVariableType(name, methodName, symbolTable);
            for (var i : symbolTable.getImports()) {
                String[] parts = i.split("\\."); // Split by "."
                String imports = parts[parts.length - 1]; // Get last part
                if(Objects.equals(type.getName(), imports))return null;
            }
        }

        boolean defined;
        defined = false;
        for(var a: symbolTable.getMethods()){

            if(a.equals(methodName)){
                defined = true;
                break;
            }
        }


        if(!defined){
            var objType = getExprType(jmmNode.getChild(0));

            System.out.println(objType);
            var objTypeName = objType.getName();

            if(objTypeName.equals(className) && !className.equals(thisClass)){

                System.out.println(objTypeName + " | " + className + " | " + thisClass);
                return null;
            }

            for(var i : symbolTable.getImports()){
                if(i.contains(objTypeName)){
                    return null;
                }

                if(superClass.equals(i)){
                    return null;
                }
            }

            var message = String.format("Undeclared method %s.", methodName);
            addReport(Report.newError(Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
        }

        return null;
    }


}
