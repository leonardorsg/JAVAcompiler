package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ConstantFoldingVisitor extends PreorderJmmVisitor<Map<String, String>, Void> {

    @Override
    protected void buildVisitor() {
        setDefaultVisit(this::defaultVisit);
        addVisit("BinaryOpExpr", this::visitBinaryOpExpr);
    }

    private Void visitBinaryOpExpr(JmmNode node, Map<String, String> constants) {
        // First fold children
        for (JmmNode child : node.getChildren()) {
            System.out.println("Folding children: " + child);
            visit(child, constants);
        }

        String op = node.get("op");
        JmmNode left = node.getChildren().get(0);
        JmmNode right = node.getChildren().get(1);

        if (isArithmeticOp(op) && isIntLiteral(left) && isIntLiteral(right)) {
            int l;

            if(left.getKind().equals("ParenthesizedExpr")){
                l = Integer.parseInt(left.getChild(0).get("value"));
            }
            else {
                l = Integer.parseInt(left.get("value"));
            }

            int r;

            if(right.getKind().equals("ParenthesizedExpr")){
                r = Integer.parseInt(right.getChild(0).get("value"));
            }
            else {
                r = Integer.parseInt(right.get("value"));
            }

            int result = switch (op) {
                case "+" -> l + r;
                case "-" -> l - r;
                case "*" -> l * r;
                case "/" -> l / r;
                default -> throw new IllegalStateException("Unexpected op " + op);
            };

            JmmNodeImpl lit = new JmmNodeImpl(List.of("IntLiteralExpr"));
            lit.put("value", String.valueOf(result));

            node.replace(lit);

            System.out.printf("Folded %d %s %d -> %d\n", l, op, r, result);
        }

        return null;
    }

    private boolean isIntLiteral(JmmNode node) {
        return node.getKind().equals("IntLiteralExpr") || (node.getKind().equals("ParenthesizedExpr") && node.getChild(0).getKind().equals("IntLiteralExpr"));
    }

    private boolean isArithmeticOp(String op) {
        return op.equals("+") || op.equals("-") || op.equals("*") || op.equals("/");
    }

    private Void defaultVisit(JmmNode node, Map<String, String> constants) {
        for (JmmNode child : node.getChildren()) {
            visit(child, constants);
        }
        return null;
    }
}