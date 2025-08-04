package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

public class WhileNotBoolean extends AnalysisVisitor {


    @Override
    protected void buildVisitor() {
        addVisit("WhileStmt", this::visitMethod);
    }

    private Void visitMethod(JmmNode node, SymbolTable table) {
        JmmNode cond = node.getChild(0);
        Type exprType = TypeUtils.getType(cond);

        System.out.println(exprType.getName());

        if(!exprType.getName().equals("boolean")) {
            var message = "While condition must be boolean.";
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    message,
                    null)
            );
        }

        return null;
    }
}