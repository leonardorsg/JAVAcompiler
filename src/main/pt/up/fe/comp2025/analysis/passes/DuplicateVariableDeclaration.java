package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.HashSet;
import java.util.Set;

public class DuplicateVariableDeclaration extends AnalysisVisitor {

    private final Set<String> declaredVariables;

    public DuplicateVariableDeclaration() {
        this.declaredVariables = new HashSet<>();
    }

    @Override
    protected void buildVisitor() {
        addVisit("MethodDecl", this::visitMethodDecl);
        addVisit("VarDecl", this::visitVarDecl);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        declaredVariables.clear(); // reset para cada metodo
        return null;
    }

    private Void visitVarDecl(JmmNode varDecl, SymbolTable table) {
        String varName = varDecl.get("name");

        if (declaredVariables.contains(varName)) {
            addReport(newError(varDecl, "Variável '" + varName + "' já foi declarada neste escopo."));
        } else {
            declaredVariables.add(varName);
        }

        return null;
    }
}
