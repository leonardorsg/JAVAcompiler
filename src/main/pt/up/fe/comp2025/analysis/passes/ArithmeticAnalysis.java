package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;


public class ArithmeticAnalysis extends AnalysisVisitor {

    private String currentMethodName;

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit("BinaryOpExpr", this::visitBinary);
    }

    private Void visitMethodDecl(JmmNode jmmNode, SymbolTable symbolTable) {
        this.currentMethodName = jmmNode.get("name");
        return null;
    }

    private Void visitBinary(JmmNode jmmNode, SymbolTable symbolTable) {

        String op = jmmNode.get("op");
        JmmNode firstOperand = jmmNode.getChild(0);
        JmmNode secondOperand = jmmNode.getChild(1);

        // Handle boolean logical operators
        if (op.equals("&&") || op.equals("||")) {
            var type1 = TypeUtils.getType(firstOperand);
            if (!type1.getName().equals("boolean")) {
                addReport(newError(jmmNode, "Invalid operand type: expected boolean, received " + type1.getName()));
            }
            var type2 = TypeUtils.getType(secondOperand);
            if (!type2.getName().equals("boolean")) {
                addReport(newError(jmmNode, "Invalid operand type: expected boolean, received " + type2.getName()));
            }
            return null;
        }

        // Determine expected type for arithmetic/comparison
        var expectedType = "";

        if (firstOperand.isInstance("IdentifierExpr")) {

            var expr1 = TypeUtils.getVariableType(firstOperand.get("name"), currentMethodName, symbolTable);
            expectedType = expr1.getName();
            if (expr1.isArray() && !firstOperand.getKind().equals("LengthAccessExpr")) {
                addReport(newError(jmmNode, "Array cannot be used in arithmetic operations1."));
            }

        } else if (firstOperand.isInstance("IntLiteralExpr")) {
            expectedType = "int";
        } else if (firstOperand.isInstance("BooleanLiteralExpr")) {
            addReport(newError(jmmNode, "Boolean cannot be used as an operand in arithmetic."));
            expectedType = "boolean";
        } else if (firstOperand.isInstance("ArrayAccessExpr") || firstOperand.isInstance("LengthAccessExpr")) {
            expectedType = "int";
        } else if (firstOperand.isInstance("NegationExpr")) {
            expectedType = "boolean";
        } else if (firstOperand.isInstance("MethodCallExpr")) {
            var expr1 = TypeUtils.getType(firstOperand);
            expectedType = expr1.getName();
            if (expr1.isArray()) {
                addReport(newError(jmmNode, "Array cannot be used in arithmetic operations2."));
            }
        } else if (firstOperand.isInstance("FieldAccessExpr")) {
            var expr1 = TypeUtils.getVariableType(firstOperand.get("field"), currentMethodName, symbolTable);
            expectedType = expr1.getName();
            if (expr1.isArray()) {
                addReport(newError(jmmNode, "Array cannot be used in arithmetic operations."));
            }
        } else if (firstOperand.isInstance("ParenthesizedExpr")) {
            var expr1 = TypeUtils.getType(firstOperand.getChild(0));
            expectedType = expr1.getName();
            if (expr1.isArray()) {
                addReport(newError(jmmNode, "Array cannot be used in arithmetic operations3."));
            }
        } else if (firstOperand.isInstance("BinaryOpExpr")) {
            var expr1 = TypeUtils.getType(firstOperand);
            expectedType = expr1.getName();
            if (!expectedType.equals("int")) {
                addReport(newError(jmmNode, "Invalid operand type: expected int, received " + expectedType));
            }
        } else {
            // Unknown operand type for binary expression
            addReport(newError(jmmNode, "Unsupported operand type: " + firstOperand.getKind()));
        }

        // Validate second operand type
        if (secondOperand.isInstance("IdentifierExpr")) {
            var expr2 = TypeUtils.getVariableType(secondOperand.get("name"), currentMethodName, symbolTable);

            System.out.println("Second operand type:" + secondOperand.getKind());
            System.out.println("First operand type:" + firstOperand.getKind());

            if (expr2.isArray() && (!secondOperand.getKind().equals("LengthAccessExpr") && !secondOperand.getKind().equals("ArrayAccessExpr"))) {
                addReport(newError(jmmNode, "Array cannot be used in arithmetic operations4."));
            }


            if (!expectedType.equals(expr2.getName())) {
                addReport(newError(jmmNode, "Invalid operand type: expected " + expectedType + ", received " + expr2.getName()));
            }

        } else if (secondOperand.isInstance("IntLiteralExpr")) {
            if (secondOperand.get("value").equals("0") && op.equals("/")) {
                addReport(newError(jmmNode, "Division by zero"));
            }
            if (!expectedType.equals("int")) {
                addReport(newError(jmmNode, "Invalid operand type: expected " + expectedType + ", received int"));
            }
        } else if (secondOperand.isInstance("BooleanLiteralExpr")) {
            addReport(newError(jmmNode, "Boolean cannot be used as an operand in arithmetic."));
        } else if (secondOperand.isInstance("ArrayAccessExpr") || secondOperand.isInstance("LengthAccessExpr")) {
            if (!expectedType.equals("int")) {
                addReport(newError(jmmNode, "Invalid operand type: expected " + expectedType + ", received int"));
            }
        } else if (secondOperand.isInstance("NegationExpr")) {
            addReport(newError(jmmNode, "Boolean cannot be used as an operand in arithmetic."));
        } else if (secondOperand.isInstance("MethodCallExpr")) {
            var expr2 = TypeUtils.getType(secondOperand);
            if (expr2.isArray()) {
                addReport(newError(jmmNode, "Array cannot be used in arithmetic operations."));
            }
            if (!expectedType.equals(expr2.getName())) {
                addReport(newError(jmmNode, "Invalid operand type: expected " + expectedType + ", received " + expr2.getName()));
            }
        } else if (secondOperand.isInstance("FieldAccessExpr")) {
            var expr2 = TypeUtils.getVariableType(secondOperand.get("field"), currentMethodName, symbolTable);
            if (expr2.isArray()) {
                addReport(newError(jmmNode, "Array cannot be used in arithmetic operations."));
            }
            if (!expectedType.equals(expr2.getName())) {
                addReport(newError(jmmNode, "Invalid operand type: expected " + expectedType + ", received " + expr2.getName()));
            }
        } else if (secondOperand.isInstance("ParenthesizedExpr")) {
            var expr2 = TypeUtils.getType(secondOperand.getChild(0));
            if (expr2.isArray()) {
                addReport(newError(jmmNode, "Array cannot be used in arithmetic operations."));
            }
            if (!expectedType.equals(expr2.getName())) {
                addReport(newError(jmmNode, "Invalid operand type: expected " + expectedType + ", received " + expr2.getName()));
            }
        } else if (secondOperand.isInstance("BinaryOpExpr")) {
            var expr2 = TypeUtils.getType(secondOperand);
            if (!expectedType.equals(expr2.getName())) {
                addReport(newError(jmmNode, "Invalid operand type: expected " + expectedType + ", received " + expr2.getName()));
            }
        }

        return null;
    }
}
