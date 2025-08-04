package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp2025.ast.Kind;

public class ObjectAssignmentFail extends AnalysisVisitor {

    private String currentMethodName;

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit("EqualStmt", this::visitMethod);
    }

    private Void visitMethodDecl(JmmNode jmmNode, SymbolTable symbolTable) {
        this.currentMethodName = jmmNode.get("name");
        return null;
    }

    private Void visitMethod(JmmNode node, SymbolTable table) {

        JmmNode first = node.getChild(0);
        JmmNode second = node.getChild(1);

        System.out.println(first.getClass());
        System.out.println(second.getClass());

        if(first.getClass() != second.getClass()){
            var message = String.format("Assigning array to a variable that isn't an array.", node.getKind());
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