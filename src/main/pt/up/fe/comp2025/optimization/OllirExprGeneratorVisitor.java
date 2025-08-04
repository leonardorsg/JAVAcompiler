package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static pt.up.fe.comp2025.ast.Kind.*;
import static pt.up.fe.comp2025.ast.TypeUtils.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends PreorderJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";
    private final String GOTO_STMT = ":\n";
    private final String NL = "\n";
    private final String L_BRACKET = " {\n";
    private final String R_BRACKET = "}\n";
    private final String S_BRACKET = "[";
    private final String T_BRACKET = "]";
    private final String INIT = "\"<init>\"";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    public OllirExprGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
    }


    @Override
    protected void buildVisitor() {
        addVisit(IDENTIFIER_EXPR, this::visitVarRef);
        addVisit(BINARY_OP_EXPR, this::visitBinExpr);
        addVisit(INT_LITERAL_EXPR, this::visitInteger);
        addVisit(METHOD_CALL_EXPR, this::visitMethodCall);
        addVisit(NEW_ARRAY_EXPR, this::visitNewArray);
        addVisit(LOGICAL_EXPR, this::visitBinExpr);
        addVisit(BOOLEAN_EXPR, this::visitBoolean);
        addVisit(LENGTH_ACCESS_EXPR, this::visitLengthAccess);
        addVisit(NEW_OBJECT_EXPR, this::visitNewObject);
        addVisit(ARRAY_ACCESS_EXPR, this::visitArrayAccess);
        addVisit(NEGATIVE_INTEGER_EXPR, this::visitNegativeInteger);
        addVisit(NEGATION_EXPR, this::visitNegationExpr);
        addVisit(INT_LITERAL_EXPR, this::visitIntLiteralExpr);
        addVisit(BOOLEAN_LITERAL_EXPR, this::visitBooleanLiteralExpr);
        addVisit(THIS_EXPR, this::visitThisExpr);
        addVisit(ARRAY_LITERAL_EXPR, this::visitArrayLiteral);
        addVisit(PARENTHESIZED_EXPR, this::visitParenthesis);
        addVisit(FIELD_ACCESS_EXPR, this::visitFieldAccessExpr);
        setDefaultVisit(this::defaultVisit); // optional but helpful
    }

    private OllirExprResult visitParenthesis(JmmNode jmmNode, Void unused) {

        return visit(jmmNode.getChild(0));
    }

    private OllirExprResult visitArrayLiteral(JmmNode node, Void unused) {
        //| '[' ( expr ( ',' expr )* )? ']'# ArrayLiteralExpr
        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();

        var type = getExprType(node);
        var ollirType = ollirTypes.toOllirType(type);

        var var_code = ollirTypes.nextTemp() + ollirType;
        code.append(var_code);

        var var_comp = code + SPACE + ASSIGN + ollirType + SPACE +
                "new(array, " + node.getChildren().size() +
                ".i32)" + ollirType + END_STMT;
        computation.append(var_comp);

        int count = 0;
        for (var child : node.getChildren()) {
            var child_result = visit(child);
            var_comp = ollirTypes.nextTemp() + S_BRACKET + count + ".i32" + T_BRACKET + ".i32"
                    + SPACE + ASSIGN + ".i32" + SPACE + child_result.getCode() + END_STMT;
            computation.append(var_comp);
        }

        return new OllirExprResult(code.toString(), computation.toString());

    }

    private OllirExprResult visitFieldAccessExpr(JmmNode jmmNode, Void unused) {

        if(Objects.equals(jmmNode.get("field"), "length")){
            return visitLengthAccess(jmmNode, unused);
        }

        return defaultVisit(jmmNode, unused);
    }



    private OllirExprResult visitThisExpr(JmmNode node, Void unused) {
        var parent = node.getParent();
        while(true){
            if(parent.isInstance(CLASS_DECL)) break;
            parent = parent.getParent();
        }

        var className = parent.get("name");

        return new OllirExprResult("this." + className);


    }

    private OllirExprResult visitNegationExpr(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();
        var lhs = visit(node.getChild(0));
        var expr = getExprType(node);
        var ollir_type = ollirTypes.toOllirType(expr);
        var var_code = ollirTypes.nextTemp() + ollir_type;
        code.append(var_code);
        var var_comp = code + SPACE + ASSIGN + ollir_type + SPACE + "!" +
                ollir_type + SPACE + lhs.getCode() + END_STMT;
        computation.append(var_comp);

        return new OllirExprResult(code.toString(), computation.toString());
    }


    private OllirExprResult visitNegativeInteger(JmmNode node, Void unused) {
        var lhs = visit(node.getChild(0));
        return new OllirExprResult("-" + lhs.getCode());
    }

    private OllirExprResult visitIntLiteralExpr(JmmNode node, Void unused) {
        return new OllirExprResult(node.get("value") + ".i32");
    }

    private OllirExprResult visitBooleanLiteralExpr(JmmNode node, Void unused) {
        String value = node.get("value").equals("true") ? "1" : "0";
        return new OllirExprResult(value + ".bool");
    }

    private OllirExprResult visitArrayAccess(JmmNode node, Void unused) {
    //    | arrayName=expr '[' arrayIndex=expr ']'              # ArrayAccessExpr
        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();

        var lhs = visit(node.getChild(0));
        var index = visit(node.getChild(1));

        var lhsType = ollirTypes.toOllirType(getExprType(node.getChild(0)));
        var indexType = ollirTypes.toOllirType(getExprType(node.getChild(1)));
        var ollirType = ollirTypes.toOllirType(getExprType(node));

        var nextTemp = ollirTypes.nextTemp();
        var var_code = nextTemp + ollirType;
        code.append(var_code);

        var var_comp = lhs.getComputation() + index.getComputation();
        computation.append(var_comp);
        var_comp = code + SPACE + ASSIGN + ollirType + SPACE;
        computation.append(var_comp);
        var_comp = ollirTypes.removeType(lhs.getCode()) + lhsType + "[" + index.getCode() + "]" + ollirType + END_STMT;
        computation.append(var_comp);

        return new OllirExprResult(code.toString(), computation.toString());

    }

    private OllirExprResult visitNewObject(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();

        var objectName = node.get("object");
        var nextTemp = ollirTypes.nextTemp();
        var ollirType = "." + objectName;

        var var_code = nextTemp + ollirType;
        code.append(var_code);

        var var_comp = code + SPACE + ASSIGN + ollirType + " new(" + objectName + ")"
                + ollirType + END_STMT;
        computation.append(var_comp);
        var_comp = "invokespecial(" + code + ", " + INIT + ").V" + END_STMT;
        computation.append(var_comp);




        return new OllirExprResult(code.toString(), computation.toString());
    }

    private OllirExprResult visitLengthAccess(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();
        var lhs = visit(node.getChild(0));
        var ollirType = ".i32";

        var nextTemp = ollirTypes.nextTemp();
        var var_code = nextTemp + ollirType;
        code.append(var_code);
        var var_comp = lhs.getComputation() + code + SPACE + ASSIGN + ollirType + SPACE
                + "arraylength(" + lhs.getCode() + ")" + ollirType + END_STMT;
        computation.append(var_comp);
        return new OllirExprResult(code.toString(),computation.toString());
    }

    private OllirExprResult visitBoolean(JmmNode node, Void unused) {
        var boolType = TypeUtils.newBoolType();
        String ollirIntType = ollirTypes.toOllirType(boolType);
        int boolValue;
        if(node.get("value").equals("true")) {boolValue = 1;}
        else boolValue = 0;
        String code = boolValue + ollirIntType;
        return new OllirExprResult(code);

    }

    private OllirExprResult visitNewArray(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();

        var expr = visit(node.getChild(0));

        var nextTemp = ollirTypes.nextTemp();
        var var_code = nextTemp + ".array.i32";
        code.append(var_code);

        computation.append(expr.getComputation());
        var var_comp = code + SPACE + ASSIGN + ".array.i32" + SPACE;
        computation.append(var_comp);
        var_comp = "new(array, " + expr.getCode() + ").array.i32" + END_STMT;
        computation.append(var_comp);


        return new OllirExprResult(code.toString(),computation.toString());
    }

    private OllirExprResult visitMethodCall(JmmNode node, Void unused) {
        StringBuilder result = new StringBuilder();
        StringBuilder instructions = new StringBuilder();
        List<String> argTemps = new ArrayList<>();

        int expectedParams = -1;
        boolean usesVarargs = false;
        boolean isExternal = false;
        boolean isStaticCall = false;

        String arrayInitCode = "";
        String methodName = node.get("methodName");
        String invokeInstr = "";

        // Evaluate object/target of method call
        var targetExpr = visit(node.getChild(0));
        String targetCode = targetExpr.getCode();
        instructions.append(targetExpr.getComputation());

        // Check if target is imported or the current class
        for (String imp : table.getImports()) {
            if (imp.contains(targetCode)) {
                isExternal = true;
                isStaticCall = true;
                break;
            }
        }
        if (table.getClassName().equals(targetCode)) {
            isStaticCall = true;
        }

        invokeInstr += isStaticCall ? "invokestatic(" : "invokevirtual(";
        invokeInstr += targetCode;

        // Process arguments
        for (int i = 1; i < node.getChildren().size(); i++) {
            var argNode = node.getChild(i);
            var argExpr = visit(argNode);
            instructions.append(argExpr.getComputation());
            argTemps.add(argExpr.getCode());
        }

        // Varargs logic (if applicable)
        if (!isExternal && table.getParameters(methodName) != null && !table.getParameters(methodName).isEmpty()) {
            var methodParams = table.getParameters(methodName);
            expectedParams = methodParams.size();

            var lastParam = methodParams.getLast();
            usesVarargs = Boolean.TRUE.equals(lastParam.getType().getObject("isVarargs"));

            int givenArgs = node.getChildren().size() - 1;

            if (usesVarargs && (argTemps.isEmpty() || !(argTemps.get(givenArgs - 1).contains("array") && expectedParams == givenArgs))) {
                int extraArgsCount = givenArgs - expectedParams + 1;
                var arrayCode = ollirTypes.generateOllirArray(ollirTypes.toOllirType(lastParam.getType()), extraArgsCount);
                instructions.append(arrayCode.getComputation());

                arrayInitCode = arrayCode.getCode();
                String[] split = arrayInitCode.split("\\.");
                String suffix = "." + split[split.length - 1];

                for (int i = 0; i < extraArgsCount; i++) {
                    String assignLine = arrayInitCode + S_BRACKET + i + ".i32" + T_BRACKET + suffix + SPACE + ASSIGN + suffix + SPACE + argTemps.get(i + expectedParams - 1) + END_STMT;
                    instructions.append(assignLine);
                }
            } else {
                usesVarargs = false;
            }
        }

        var retType = getExprType(node);
        String ollirRetType = ollirTypes.toOllirType(retType);

        if (isExternal) {
            if (node.getParent().isInstance(ASSIGNMENT_STMT) || node.getParent().isInstance("ArrayAssignStmt")) {
                String lhsName = node.getParent().get("name");
                JmmNode parentNode = node.getParent();
                while (!parentNode.isInstance(METHOD_DECL)) {
                    parentNode = parentNode.getParent();
                }
                var expectedType = getVariableType(lhsName, parentNode.get("name"), table);
                ollirRetType = ollirTypes.toOllirType(expectedType);
            } else {
                ollirRetType = ".V";
            }
        }

        // If method returns value and it's not a statement, generate a temp
        if (!ollirRetType.equals(".V") && !node.getParent().isInstance(EXPR_STMT)) {
            String temp = ollirTypes.nextTemp();
            result.append(temp).append(ollirRetType);
            instructions.append(result).append(SPACE).append(ASSIGN).append(ollirRetType).append(SPACE);
        }

        instructions.append(invokeInstr).append(", \"").append(methodName).append("\"");

        if (usesVarargs) {
            for (int i = 0; i < expectedParams - 1; i++) {
                instructions.append(",").append(argTemps.get(i));
            }
            instructions.append(",").append(arrayInitCode);
        } else {
            for (String tmp : argTemps) {
                instructions.append(",").append(tmp);
            }
        }

        instructions.append(")").append(ollirRetType).append(END_STMT);

        return new OllirExprResult(result.toString(), instructions.toString());
    }



    private OllirExprResult visitInteger(JmmNode node, Void unused) {
        var intType = TypeUtils.newIntType();
        String ollirIntType = ollirTypes.toOllirType(intType);

        String code = node.get("value") + ollirIntType;
        return new OllirExprResult(code);
    }


    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {
        String op = node.get("op");

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));
        Type resType = getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        if(node.get("op").equals("<") || node.get("op").equals(">") || node.get("op").equals("<=") || node.get("op").equals(">=") || node.get("op").equals("&&") || node.get("op").equals("||"))
            resOllirType = ".bool";

        StringBuilder computation = new StringBuilder();

        if(op.equals("&&") || op.equals("||")){
            computation.append(lhs.getComputation());
            String tempResult = ollirTypes.nextTemp() + ".bool";
            String trueLabel = ollirTypes.nextTemp("trueLabel");
            String falseLabel = ollirTypes.nextTemp("falseLabel");
            String endLabel = ollirTypes.nextTemp("endLabel");

            if(op.equals("&&")){
                var var_comp = "if (" + lhs.getCode() + SPACE +  "==" + resOllirType + " 0.bool) goto " + falseLabel + END_STMT;
                computation.append(var_comp);
                var_comp = rhs.getComputation() + "if (" + rhs.getCode() + SPACE + "==" + resOllirType + " 0.bool) goto " + falseLabel + END_STMT;
                computation.append(var_comp);
                var_comp = tempResult + SPACE + ASSIGN + resOllirType + " 1.bool" + END_STMT;
                computation.append(var_comp);
                var_comp = "goto " + endLabel + END_STMT;
                computation.append(var_comp);
                var_comp = falseLabel + ":" + NL;
                computation.append(var_comp);
                var_comp = tempResult + SPACE + ASSIGN + resOllirType + " 0.bool" + END_STMT;
                computation.append(var_comp);
                var_comp = endLabel + ":" + NL;
                computation.append(var_comp);
            } else {
                var var_comp = "if (" + lhs.getCode() + " != " + resOllirType + "0.bool) goto " + trueLabel + END_STMT;
                computation.append(var_comp);
                var_comp = rhs.getComputation() + "if (" + rhs.getCode() + " != " + resOllirType + "0.bool) goto " + trueLabel + END_STMT;
                computation.append(var_comp);
                var_comp = tempResult + SPACE + ASSIGN + resOllirType + " 0.bool" + END_STMT;
                computation.append(var_comp);
                var_comp = "goto " + endLabel + END_STMT;
                computation.append(var_comp);
                var_comp = trueLabel + ":" + NL;
                computation.append(var_comp);
                var_comp = tempResult + SPACE + ASSIGN + resOllirType + " 1.bool" + END_STMT;
                computation.append(var_comp);
                var_comp = endLabel + ":" + NL;
                computation.append(var_comp);
            }

            return new OllirExprResult(tempResult, computation);
        }

        // code to compute the children
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());

        // code to compute self

        String code = ollirTypes.nextTemp() + resOllirType;

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append(lhs.getCode()).append(SPACE);

        Type type = getExprType(node);
        if(node.get("op").equals("<") || node.get("op").equals(">") || node.get("op").equals("<=") || node.get("op").equals(">=") || node.get("op").equals("&&") || node.get("op").equals("||"))
            type = TypeUtils.newBoolType();
        computation.append(node.get("op")).append(ollirTypes.toOllirType(type)).append(SPACE)
                .append(rhs.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }


    private OllirExprResult visitVarRef(JmmNode node, Void unused) {

        var id = node.get("name");
        Type type = getExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        var parent = getParent("MethodDecl", node);
        boolean isInScope = false;
        for(var vardecl : parent.getChildren(VAR_DECL)){
            if(vardecl.get("name").equals(id)){isInScope = true; break;}
        }

        for(var params :parent.getChildren(PARAM)){
            if(params.get("name").equals(id)){isInScope = true; break;}
        }

        if(isClassField(id,table) && !isInScope){
            StringBuilder code = new StringBuilder();
            StringBuilder computation = new StringBuilder();
            var var_code = ollirTypes.nextTemp() + ollirType;
            code.append(var_code);
            var var_comp = code + SPACE + ASSIGN + ollirType + SPACE + "getfield(this, "
            + id + ollirType + ")" + ollirType + END_STMT;
            computation.append(var_comp);
            return new OllirExprResult(code.toString(), computation.toString());
        } else return new OllirExprResult(id + ollirType);

    }

    /**
     * Default visitor. Visits every child node and return an empty result.
     *
     * @param node
     * @param unused
     * @return
     */
    private OllirExprResult defaultVisit(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();

        for (var child : node.getChildren()) {
            var result = visit(child);
            code.append(result.getCode());
            computation.append(result.getComputation());
        }

        return new OllirExprResult(code.toString(), computation.toString());
    }

}
