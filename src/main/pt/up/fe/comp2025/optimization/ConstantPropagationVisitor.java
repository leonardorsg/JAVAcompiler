package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.*;

public class ConstantPropagationVisitor extends PreorderJmmVisitor<Map<String, String>, Void> {

    @Override
    protected void buildVisitor() {
        addVisit("AssignmentStmt", this::visitAssignment);
        addVisit("IdentifierExpr", this::visitIdentifier);
        addVisit("BinaryOpExpr", this::visitBinaryOp);
        addVisit("WhileStmt", this::visitWhile);
        addVisit("IfStmt", this::visitIf);
        setDefaultVisit(this::defaultVisit);
    }

    List<String> tainted = new ArrayList<>();
    private boolean hasChanges = false;

    public boolean performIterativeOptimization(JmmNode root, Map<String, String> constants) {
        boolean totalChanges = false;
        boolean iterationChanges;
        int maxIterations = 10; // Prevent infinite loops
        int iteration = 0;

        do {
            iterationChanges = false;
            hasChanges = false;

            System.out.println("[Iteration " + (++iteration) + "] Starting optimization pass");
            visit(root, constants);

            if (hasChanges) {
                iterationChanges = true;
                totalChanges = true;
                System.out.println("[Iteration " + iteration + "] Changes detected, continuing...");
            } else {
                System.out.println("[Iteration " + iteration + "] No changes, optimization complete");
            }

        } while (iterationChanges && iteration < maxIterations);

        return totalChanges;
    }

    private Void visitAssignment(JmmNode node, Map<String, String> constants) {
        String varName = node.get("name");
        JmmNode rhs = node.getChild(0);

        // First visit the RHS to potentially optimize it
        visit(rhs, constants);

        // Now check if RHS is a constant or can be evaluated to one
        String constantValue = evaluateToConstant(rhs, constants);

        if (constantValue != null) {
            // Check if we're inside an unexecuted branch
            var check = isInsideUnexecutedBranch(node);
            if (check == 1) {
                System.out.println("[Assignment] Skipping propagation of " + varName + " due to control flow");
            } else if (check == 0) {
                // Only update if the value actually changed
                String oldValue = constants.get(varName);
                if (!constantValue.equals(oldValue)) {
                    System.out.println("[Assignment] Propagating constant: " + varName + " = " + constantValue);
                    constants.put(varName, constantValue);
                    hasChanges = true;
                }
            } else if (check == 2) {
                if (!tainted.contains(varName)) {
                    tainted.add(varName);
                    hasChanges = true;
                }
            }
        } else {
            // RHS is not a constant, remove from constants if it was there
            if (constants.containsKey(varName)) {
                constants.remove(varName);
                hasChanges = true;
                System.out.println("[Assignment] Removing non-constant variable: " + varName);
            }
        }

        return null;
    }

    private String evaluateToConstant(JmmNode node, Map<String, String> constants) {
        switch (node.getKind()) {
            case "IntLiteralExpr":
                return node.get("value");
            case "BooleanExpr":
                return node.get("value");
            case "IdentifierExpr":
                String name = node.get("name");
                if (constants.containsKey(name) && !tainted.contains(name)) {
                    return constants.get(name);
                }
                return null;
            case "BinaryOpExpr":
                return evaluateBinaryOperation(node, constants);
            default:
                return null;
        }
    }

    private String evaluateBinaryOperation(JmmNode node, Map<String, String> constants) {
        JmmNode left = node.getChild(0);
        JmmNode right = node.getChild(1);
        String op = node.get("op");

        String leftVal = evaluateToConstant(left, constants);
        String rightVal = evaluateToConstant(right, constants);

        if (leftVal == null || rightVal == null) {
            return null; // Can't evaluate if either operand is not constant
        }

        try {
            switch (op) {
                case "+":
                    return String.valueOf(Integer.parseInt(leftVal) + Integer.parseInt(rightVal));
                case "-":
                    return String.valueOf(Integer.parseInt(leftVal) - Integer.parseInt(rightVal));
                case "*":
                    return String.valueOf(Integer.parseInt(leftVal) * Integer.parseInt(rightVal));
                case "/":
                    int rightInt = Integer.parseInt(rightVal);
                    if (rightInt == 0) return null; // Avoid division by zero
                    return String.valueOf(Integer.parseInt(leftVal) / rightInt);
                case "&&":
                    return String.valueOf(Boolean.parseBoolean(leftVal) && Boolean.parseBoolean(rightVal));
                case "||":
                    return String.valueOf(Boolean.parseBoolean(leftVal) || Boolean.parseBoolean(rightVal));
                case "<":
                    return String.valueOf(Integer.parseInt(leftVal) < Integer.parseInt(rightVal));
                case ">":
                    return String.valueOf(Integer.parseInt(leftVal) > Integer.parseInt(rightVal));
                case "<=":
                    return String.valueOf(Integer.parseInt(leftVal) <= Integer.parseInt(rightVal));
                case ">=":
                    return String.valueOf(Integer.parseInt(leftVal) >= Integer.parseInt(rightVal));
                case "==":
                    return String.valueOf(Integer.parseInt(leftVal) == Integer.parseInt(rightVal));
                case "!=":
                    return String.valueOf(Integer.parseInt(leftVal) != Integer.parseInt(rightVal));
                default:
                    return null;
            }
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Void visitBinaryOp(JmmNode node, Map<String, String> constants) {
        // Visit children first
        for (JmmNode child : node.getChildren()) {
            visit(child, constants);
        }

        // Try to fold this binary operation
        String result = evaluateBinaryOperation(node, constants);
        if (result != null) {
            // Replace this binary operation with a literal
            String kind = (result.equals("true") || result.equals("false")) ? "BooleanExpr" : "IntLiteralExpr";
            JmmNode replacement = new JmmNodeImpl(List.of(kind));
            replacement.put("value", result);
            node.replace(replacement);
            hasChanges = true;
            System.out.println("[BinaryOp] Folded operation to constant: " + result);
        }

        return null;
    }

    private int isInsideUnexecutedBranch(JmmNode node) {
        JmmNode parent = node.getParent();

        while (parent != null) {
            if (parent.getKind().equals("IfStmt")) {
                System.out.println("inside if");

                JmmNode cond = parent.getChild(0);

                if (cond.getKind().equals("BooleanExpr")) {
                    String value = cond.get("value");
                    boolean condValue = value.equals("true");
                    boolean isElseBranch = parent.getChild(2) == node || parent.getChild(2).getDescendants().contains(node);
                    boolean isThenBranch = parent.getChild(1) == node || parent.getChild(1).getDescendants().contains(node);

                    // If in else but condition is true: skip
                    // If in then but condition is false: skip
                    if ((condValue && isElseBranch) || (!condValue && isThenBranch)) {
                        return 1;
                    }
                } else {
                    return 2;
                }
            }
            parent = parent.getParent();
        }

        return 0;
    }

    private Void visitIdentifier(JmmNode node, Map<String, String> constants) {
        String name = node.get("name");
        if (constants.containsKey(name) && !tainted.contains(name)) {
            String val = constants.get(name);
            String kind = (val.equals("true") || val.equals("false")) ? "BooleanExpr" : "IntLiteralExpr";
            JmmNode replacement = new JmmNodeImpl(List.of(kind));
            replacement.put("value", val);
            node.replace(replacement);
            hasChanges = true;
            System.out.println("[Identifier] Replaced " + name + " with constant " + val);
        } else if (tainted.contains(name)) {
            System.out.println("tainted " + name);
        }
        return null;
    }

    private Void visitWhile(JmmNode node, Map<String, String> constants) {
        JmmNode condition = node.getChild(0);
        JmmNode bracket = node.getChild(1);
        visit(condition, new HashMap<>());
        Set<String> reassigned = new HashSet<>();
        for (JmmNode stmt : bracket.getChildren()) {
            if (stmt.getKind().equals("AssignmentStmt")) {
                reassigned.add(stmt.get("name"));
            }
        }
        visit(bracket, new HashMap<>());
        for (String var : reassigned) {
            if (constants.containsKey(var)) {
                constants.remove(var);
                hasChanges = true;
                System.out.println("[While] Variable reassigned, removing from constants: " + var);
            }
        }
        return null;
    }

    private Void visitIf(JmmNode node, Map<String, String> constants) {
        JmmNode cond = node.getChild(0);
        visit(cond, constants);

        if (cond.getKind().equals("BooleanExpr")) {
            String val = cond.get("value");
            System.out.println("[If] Static condition detected: " + val);

            // Static evaluation: only visit the chosen branch
            JmmNode chosenBranch = val.equals("true") ? node.getChild(1) : node.getChild(2);
            visit(chosenBranch, constants);

            // Replace the if-statement with the chosen branch
            JmmNode parent = node.getParent();
            int index = parent.getChildren().indexOf(node);
            parent.removeChild(index);
            for (JmmNode stmt : chosenBranch.getChildren()) {
                parent.add(stmt, index++);
            }
            hasChanges = true;
        } else {
            System.out.println("[If] Dynamic condition detected, analyzing both branches");

            // Create copies of constants for each branch
            Map<String, String> thenConstants = new HashMap<>(constants);
            Map<String, String> elseConstants = new HashMap<>(constants);

            // Visit then branch
            visit(node.getChild(1), thenConstants);

            // Visit else branch if it exists
            if (node.getChildren().size() > 2) {
                visit(node.getChild(2), elseConstants);
            }

            // Find all variables that are assigned in either branch
            Set<String> thenAssignments = new HashSet<>();
            Set<String> elseAssignments = new HashSet<>();

            collectAssignedVariables(node.getChild(1), thenAssignments);
            if (node.getChildren().size() > 2) {
                collectAssignedVariables(node.getChild(2), elseAssignments);
            }

            // Remove any variable that is assigned in either branch
            Set<String> allAssignments = new HashSet<>(thenAssignments);
            allAssignments.addAll(elseAssignments);

            for (String var : allAssignments) {
                if (constants.containsKey(var)) {
                    constants.remove(var);
                    hasChanges = true;
                    System.out.println("[If] Variable " + var + " assigned in conditional branch, removing from constants");
                }
            }
        }

        return null;
    }

    private void collectAssignedVariables(JmmNode node, Set<String> assignedVars) {
        if (node.getKind().equals("AssignmentStmt")) {
            assignedVars.add(node.get("name"));
        }
        for (JmmNode child : node.getChildren()) {
            collectAssignedVariables(child, assignedVars);
        }
    }

    private Void defaultVisit(JmmNode node, Map<String, String> constants) {
        for (JmmNode child : node.getChildren()) {
            visit(child, constants);
        }
        return null;
    }
}