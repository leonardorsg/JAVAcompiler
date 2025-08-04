package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;

import java.util.List;

public class VarargsAnalysis extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit("MethodDecl", this::visitMethod);
    }

    private Void visitMethod(JmmNode node, SymbolTable table) {
        List<JmmNode> params = node.getChildren("Param");
        boolean foundVararg = false;

        for (int i = 0; i < params.size(); i++) {
            JmmNode param = params.get(i);
            String paramType = param.hasAttribute("typeNode") ? param.get("typeNode") : "";
            if (paramType.equals("VarargsType")) {
                if (foundVararg) {
                    var message = String.format("ERRO: Um método não pode ter mais de um parâmetro vararg.");
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            node.getLine(),
                            node.getColumn(),
                            message,
                            null)
                    );
                }
                if (i != params.size() - 1) {
                    var message = String.format("ERRO: O parâmetro vararg deve ser o último na lista de parâmetros.");
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            node.getLine(),
                            node.getColumn(),
                            message,
                            null)
                    );
                }
                foundVararg = true;
            }
        }

        return null;
    }
}