package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;

public class ThisUsageAnalysis extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit("ThisExpr", this::visitThis);
    }


    private Void visitThis(JmmNode node, SymbolTable table) {

        JmmNode methodNode = node.getAncestor("MethodDecl").orElse(null);
        if (methodNode != null && methodNode.hasAttribute("isStatic") && methodNode.get("isStatic").equals("true")) {
            addReport(newError(node, "Uso inválido de 'this' dentro de um método estático."));
        }


        return null;
    }
}