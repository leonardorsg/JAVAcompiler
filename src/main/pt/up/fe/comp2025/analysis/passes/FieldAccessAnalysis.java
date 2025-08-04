package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;

public class FieldAccessAnalysis extends AnalysisVisitor {

    private boolean inStaticMethod = false;

    @Override
    protected void buildVisitor() {
        // Method declaration: track static context
        addVisit("MethodDecl", this::visitMethodDecl);
        // Qualified field access: obj.field
        addVisit("FieldAccessExpr", this::visitFieldAccessExpr);
        // Assignment statement: name = expr;
        addVisit("AssignmentStmt", this::visitAssignmentStmt);
        // Identifier expressions: plain variable usage
        addVisit("IdentifierExpr", this::visitIdentifierExpr);
    }

    private Void visitMethodDecl(JmmNode node, SymbolTable table) {

        // Parser sets this attribute when STATIC keyword is present
        inStaticMethod = "true".equals(node.get("isStatic"));

        // Recurse into children to analyze their contexts
        for (var child : node.getChildren()) {
            visit(child, table);
        }

        inStaticMethod = false;
        return null;
    }

    private Void visitFieldAccessExpr(JmmNode node, SymbolTable table) {

        if (inStaticMethod) {
            String fieldName = node.get("field");
            if (table.getFields().stream().anyMatch(f -> f.getName().equals(fieldName))) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        node.getLine(),
                        node.getColumn(),
                        "Cannot access instance field '" + fieldName + "' from a static method.",
                        null
                ));
            }
        }
        return null;
    }

    private Void visitAssignmentStmt(JmmNode node, SymbolTable table) {

        if (inStaticMethod) {
            String var = node.get("name");
            if (table.getFields().stream().anyMatch(f -> f.getName().equals(var))) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        node.getLine(),
                        node.getColumn(),
                        "Cannot access instance field '" + var + "' from a static method.",
                        null
                ));
            }
        }
        return null;
    }

    private Void visitIdentifierExpr(JmmNode node, SymbolTable table) {

        if (inStaticMethod) {
            String id = node.get("name");
            if (table.getFields().stream().anyMatch(f -> f.getName().equals(id))) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        node.getLine(),
                        node.getColumn(),
                        "Cannot access instance field '" + id + "' from a static method.",
                        null
                ));
            }
        }
        return null;
    }
}