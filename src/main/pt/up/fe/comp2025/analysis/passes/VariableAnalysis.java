package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;

public class VariableAnalysis extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit("VarDecl", this::visitVarDecl);
        addVisit("Param", this::visitParam);
    }

    private Void visitVarDecl(JmmNode jmmNode, SymbolTable symbolTable) {
        JmmNode typeNode = jmmNode.getChild(0);

        if (typeNode.getKind().equals("VoidType")) {
            String varName = jmmNode.get("name");
            var message = String.format("ERROR: Variable '%s' cannot have void type.", varName);
            addReport(Report.newError(Stage.SEMANTIC, jmmNode.getLine(), jmmNode.getColumn(), message, null));
        }

        return null;
    }

    private Void visitParam(JmmNode jmmNode, SymbolTable symbolTable) {
        JmmNode typeNode = jmmNode.getChild(0);

        if (typeNode.getKind().equals("VoidType")) {
            String paramName = jmmNode.get("name");
            var message = String.format("ERROR: Parameter '%s' cannot have void type.", paramName);
            addReport(Report.newError(Stage.SEMANTIC, jmmNode.getLine(), jmmNode.getColumn(), message, null));
        }

        return null;
    }
}