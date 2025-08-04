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

public class ArrayInitWrong extends AnalysisVisitor {

    private String currentMethod;


    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit("EqualStmt", this::visitMethod);
        addVisit("ArrayLiteralExpr", this::visitArrayLiteral);
        addVisit("AssignmentStmt", this::visitAssignment);

    }


    private Void visitAssignment(JmmNode node, SymbolTable table) {
        // Obtém a variável à esquerda da atribuição
        String varName = node.get("name");
        Type varType = TypeUtils.getVariableType(varName, this.currentMethod, table);

        // Obtém o tipo da expressão à direita
        JmmNode exprNode = node.getChild(0);
        Type exprType = TypeUtils.getType(exprNode);

        if (varType == null || exprType == null) {
            System.out.println("⚠️ ERRO: Tipo não identificado para variável ou expressão.");
            return null;
        }


        // Se a variável é int mas a expressão é um array, erro!
        if (!varType.isArray() && exprType.isArray()) {
            var message = String.format("ERRO: Não pode atribuir um array a uma variável do tipo '%s'.",
                    varType.getName());

            addReport(Report.newError(Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    message,
                    null));

            System.out.println("❌ ERRO DETECTADO: " + message);
        }

        return null;
    }


    private Void visitMethodDecl(JmmNode jmmNode, SymbolTable symbolTable) {
        this.currentMethod = jmmNode.get("name");
        return null;
    }

    private Void visitArrayLiteral(JmmNode node, SymbolTable table) {
        if (node.getNumChildren() == 0) return null; // Array vazio é permitido

        // Obtém o tipo do primeiro elemento
        Type firstElementType = TypeUtils.getType(node.getChild(0));
        String expectedType = firstElementType.getName();

        // Verifica cada elemento do array
        for (int i = 1; i < node.getNumChildren(); i++) {
            Type currentType = TypeUtils.getType(node.getChild(i));

            if (!currentType.getName().equals(expectedType) || currentType.isArray() != firstElementType.isArray()) {
                var message = String.format("ERRO: Array contém tipos misturados: esperado '%s', mas encontrou '%s'.",
                        expectedType, currentType.getName());

                addReport(Report.newError(Stage.SEMANTIC,
                        node.getLine(),
                        node.getColumn(),
                        message,
                        null));

                System.out.println("ERRO: " + message);
                break;
            }
        }

        return null;
    }


    private Void visitMethod(JmmNode node, SymbolTable table) {

        JmmNode j = node.getChild(0);
        Type expr = TypeUtils.getType(j);
        System.out.println(expr);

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