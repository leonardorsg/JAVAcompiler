package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

public class ClassAnalysis extends AnalysisVisitor {
    @Override
    protected void buildVisitor() {
        addVisit(Kind.CLASS_DECL, this::visitClass);
    }

    private Void visitClass(JmmNode jmmNode, SymbolTable symbolTable) {
        if(jmmNode.hasAttribute("superclass")){
            var superclass = jmmNode.get("superclass");
            for(var imports: symbolTable.getImports()){
                String[] parts = imports.split("\\."); // Split using "." (escaped)
                String afterDot = parts[0]; // Get the part after "."
                if(imports.equals(afterDot)){
                    return null;
                }
            }
            // Create error report
            var message = String.format("Class %s extends non-recognized class.", jmmNode.get("name") );
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    jmmNode.getLine(),
                    jmmNode.getColumn(),
                    message,
                    null)
            );
        }
        return null;
    }
}
