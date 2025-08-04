package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.Objects;

public class ArrayAccessOnInt extends AnalysisVisitor {

    private String currentMethodName;
    private String arrayType;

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

        JmmNode j = node.getChild(0);
        Type expr = TypeUtils.getType(j);

        String type = expr.getName();

        JmmNode child = node.getChild(1);
        Type newType = TypeUtils.getType(child);

        if(!expr.isArray()){

            if(newType!=null){

                if(Objects.equals(child.getKind(), "ArrayLiteralExpr")){

                    var message = String.format("ERRO: Assigning array to a variable that isn't an array.", node.getKind());
                    addReport(Report.newError(Stage.SEMANTIC,
                            node.getLine(),
                            node.getColumn(),
                            message,
                            null)
                    );
                }
            }

            return null;
        }

        if(newType == null || !newType.getName().equals(type)) {
            var message = String.format("ERRO: Array contains types not belonging to its assigned class.", node.getKind());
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