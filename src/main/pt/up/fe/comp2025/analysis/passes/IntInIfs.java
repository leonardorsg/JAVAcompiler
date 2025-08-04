package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

public class IntInIfs extends AnalysisVisitor {

    private String currentMethodName;

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit("IfStmt", this::visitMethod);
    }

    private Void visitMethodDecl(JmmNode jmmNode, SymbolTable symbolTable) {
        this.currentMethodName = jmmNode.get("name");
        return null;
    }

    private Void visitMethod(JmmNode node, SymbolTable table) {
        JmmNode conditionExpr = node.getChild(0);
        Type exprType = TypeUtils.getType(conditionExpr);

        if (exprType.getName().equals("boolean")) {
            return null;
        }

        if (conditionExpr.getKind().equals("BinaryOpExpr")) {
            String op = conditionExpr.get("op");

            // Operadores que resultam em boolean
            if (op.equals("<") || op.equals(">") || op.equals("<=") || op.equals(">=") || op.equals("==") || op.equals("!=")) {
                return null; // É booleano, então está correto
            }
        }

        var message = "The condition of an if statement must be a boolean expression.";
        addReport(Report.newError(
                Stage.SEMANTIC,
                node.getLine(),
                node.getColumn(),
                message,
                null)
        );

        return null;
    }
}