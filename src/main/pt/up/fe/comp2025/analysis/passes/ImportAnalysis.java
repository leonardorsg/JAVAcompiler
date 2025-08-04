package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;

import java.util.HashMap;
import java.util.Map;

public class ImportAnalysis extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit("Program", this::visitProgram);
    }

    private Void visitProgram(JmmNode jmmNode, SymbolTable symbolTable) {
        Map<String, String> importedClasses = new HashMap<>(); // className -> fullImportPath
        Map<String, JmmNode> importNodes = new HashMap<>(); // className -> import node for error reporting

        // Process all import declarations
        for (JmmNode child : jmmNode.getChildren()) {
            if (child.getKind().equals("ImportDecl")) {
                String fullImportPath = buildImportPath(child);
                String className = getClassNameFromImport(fullImportPath);

                if (importedClasses.containsKey(className)) {
                    // Found duplicate import
                    String existingImport = importedClasses.get(className);
                    var message = String.format(
                            "ERROR: Duplicate import for class '%s'. Already imported as '%s', attempting to import as '%s'.",
                            className, existingImport, fullImportPath
                    );
                    addReport(Report.newError(Stage.SEMANTIC, child.getLine(), child.getColumn(), message, null));
                } else {
                    importedClasses.put(className, fullImportPath);
                    importNodes.put(className, child);
                }
            }
        }

        return null;
    }

    private String buildImportPath(JmmNode importNode) {
        StringBuilder path = new StringBuilder();
        path.append(importNode.get("name"));

        // Add all sub-imports
        for (JmmNode child : importNode.getChildren()) {
            if (child.getKind().equals("Sub")) {
                path.append(".").append(child.get("subImport"));
            }
        }

        return path.toString();
    }

    private String getClassNameFromImport(String fullImportPath) {
        String[] parts = fullImportPath.split("\\.");
        return parts[parts.length - 1]; // Return the last part (class name)
    }
}