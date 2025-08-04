package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

public class ArrayInWhile extends AnalysisVisitor {

    private String currentMethodName;

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit("WhileStmt", this::visitMethod);
    }

    private Void visitMethodDecl(JmmNode jmmNode, SymbolTable symbolTable) {
        this.currentMethodName = jmmNode.get("name");
        return null;
    }

    private Void visitMethod(JmmNode node, SymbolTable table) {

        JmmNode j = node.getChild(0);

        Type expr = TypeUtils.getType(j);
        System.out.println(expr);
        if (expr.isArray()) {
            var message = String.format("You can't use an array in a while statement.", node.getKind());
            addReport(Report.newError(Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    message,
                    null)
            );
        }

        if(!expr.getName().equals("boolean") && !(j.getKind().equals("BinaryOpExpr") || j.getKind().equals("NegationExpr") ||
                j.getKind().equals("ParenthesizedExpr") || j.getKind().equals("FieldAccessExpr") ||
                j.getKind().equals("BooleanExpr") || j.getKind().equals("IdentifierExpr"))) {

            var message = String.format("Expr in while statement is incompatible", node.getKind());
            addReport(Report.newError(Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    message,
                    null)
            );
        }


        return null;
    }
}