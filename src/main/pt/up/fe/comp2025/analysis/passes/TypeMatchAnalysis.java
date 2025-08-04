package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.Objects;

public class TypeMatchAnalysis extends AnalysisVisitor {

    private String currentMethodName;
    private String extension;

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit("AssignmentStmt", this::MatchType);
    }

    private Void visitMethodDecl(JmmNode jmmNode, SymbolTable symbolTable) {
        this.currentMethodName = jmmNode.get("name");
        var parent = jmmNode.getParent();
        while(true) {
            if(parent.getKind().equals("ClassDecl")) break;
            parent = parent.getParent();
        }

        try {
            extension = parent.get("superclass");
        }catch(Exception e) {extension = "";}

        return null;
    }


    private Void MatchType(JmmNode jmmNode, SymbolTable symbolTable){

        String varName = jmmNode.get("name");
        Type type = TypeUtils.getVariableType(varName, this.currentMethodName, symbolTable);

        JmmNode j = jmmNode.getChild(0);
        Type expr = TypeUtils.getExprType(j);


        if(expr == null)return null;

        if(!Objects.equals(type.getName(), expr.getName())) {


            //Check if they're not imports
            int check = 0;
            for(var imp : symbolTable.getImports()){
                System.out.println("import : " + imp + "| expr: " + expr.getName() + " " + type.getName());
                if(Objects.equals(imp, type.getName())){check += 1;}
                if(Objects.equals(imp, expr.getName())){check += 1;}

                if(check == 2)return null;
            }

            //Check if they're not extensions
            if(type.getName().equals(extension) || expr.getName().equals(extension)) {
                return null;
            }


            // Create error report
            var message = String.format("Variable '%s' has incorrect type assignment", varName);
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
