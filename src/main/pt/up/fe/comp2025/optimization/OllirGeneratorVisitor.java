package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.AccessModifier;
import org.specs.comp.ollir.ClassUnit;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.stream.Collectors;

import static pt.up.fe.comp2025.ast.Kind.*;
import static pt.up.fe.comp2025.ast.TypeUtils.*;

import org.specs.comp.ollir.*;
import java.util.Collections;

/**
 * Generates OLLIR code from JmmNodes that are not expressions.
 */
public class OllirGeneratorVisitor extends AJmmVisitor<Void, String> {

    private ClassUnit classUnit;

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";
    private final String GOTO_STMT = ":\n";
    private final String NL = "\n";
    private final String L_BRACKET = " {\n";
    private final String R_BRACKET = "}\n";
    private final String S_BRACKET = "[";
    private final String T_BRACKET = "]";


    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    private final OllirExprGeneratorVisitor exprVisitor;

    public OllirGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
        exprVisitor = new OllirExprGeneratorVisitor(table);
    }

    public ClassUnit getOllirClass() {
        return this.classUnit;
    }


    @Override
    protected void buildVisitor() {

        addVisit(PROGRAM, this::visitProgram);
        addVisit(CLASS_DECL, this::visitClass);
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(VAR_DECL, this::visitVarDecl);
        addVisit(RETURN_STMT, this::visitReturn);
        addVisit(IMPORT_DECL, this::visitImport);
        addVisit(ASSIGNMENT_STMT, this::visitAssignStmt);
        addVisit(ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);
        addVisit(EXPR_STMT, this::visitExprStmt);
        addVisit(WHILE_STMT, this::visitWhileStmt);
        addVisit(IF_STMT, this::visitIfStmt);

        addVisit("value", this::visitFoldedValue);

        setDefaultVisit(this::defaultVisit);
    }

    private String visitVarDecl(JmmNode node, Void unused) {
        if(node.getParent().isInstance(CLASS_DECL)) {
            var typeCode = ollirTypes.toOllirType(node.getChild(0));
            var id = node.get("name");

            String code = ".field public" + SPACE + id + typeCode + END_STMT + NL;

            return code;
        } return "";

    }


    private String visitImport(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();

        var var_code = "import " + node.get("name");
        for(var subs : node.getChildren(SUB)){
            var_code += subs;
        }
        var_code += END_STMT;
        code.append(var_code);

        return code.toString();
    }

    private String visitFoldedValue(JmmNode node, Void unused) {
        String val = node.get("value");

        // Treat as boolean if it's a literal true/false
        if (val.equals("true") || val.equals("false")) {
            return (val.equals("true") ? "1" : "0") + ".bool";
        }

        // Default to integer literal
        return val + ".i32";
    }

    private String visitIfStmt(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        var if_cond = ollirTypes.nextTemp("if");
        var if_body = ollirTypes.nextTemp("if_body");
        var if_end = ollirTypes.nextTemp("endif");

        //visit if
        var condition = exprVisitor.visit(node.getChild(0));
        code.append(condition.getComputation());
        var if_code = "if (" + condition.getCode() + ") goto " + if_body + END_STMT;
        code.append(if_code);

        //visit else
        try{
            code.append(visit(node.getChild(2)));
            var else_code = "goto " + if_end + END_STMT;
            code.append(else_code);
            code.append(if_body);
            code.append(GOTO_STMT);
        } catch (Exception e){

        }
        code.append(visit(node.getChild(1)));
        code.append(if_end);
        code.append(GOTO_STMT);
        return code.toString();

    }

    private String visitWhileStmt(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        var while_cond = ollirTypes.nextTemp("while");
        var while_body = ollirTypes.nextTemp("while_body");
        var while_end = ollirTypes.nextTemp("while_end");

        code.append(while_cond);
        code.append(GOTO_STMT);

        //Process condition
        var condition = exprVisitor.visit(node.getChild(0));
        code.append(condition.getComputation());
        var condition_code = "if (" + condition.getCode() + ") goto " + while_body + END_STMT;
        code.append(condition_code);
        var else_code = "goto " + while_end + END_STMT;
        code.append(else_code);
        // Proccess body
        var body_code = while_body + GOTO_STMT;
        code.append(body_code);
        code.append(visit(node.getChild(1)));
        var leave_code = "goto " + while_cond + END_STMT;
        code.append(leave_code);
        code.append(while_end);
        code.append(GOTO_STMT);


        return code.toString();
    }

    private String visitEqualStmt(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        var lhs = exprVisitor.visit(node.getChild(0));
        var rhs = exprVisitor.visit(node.getChild(1));

        code.append(lhs.getComputation());
        return code.toString();
    }

    private String visitExprStmt(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        var lhs = node.getChild(0);
        var res = exprVisitor.visit(lhs);
        code.append(res.getComputation());
        return code.toString();
    }

    private String visitArrayAssignStmt(JmmNode node, Void unused) {
        var rhs = exprVisitor.visit(node.getChild(1));
        var mhs = exprVisitor.visit(node.getChild(0));

        StringBuilder code = new StringBuilder();

        // code to compute self
        // statement has type of lhs
        var parent = getParent("MethodDecl", node);

        var methodName = parent.get("name");
        var left = node.get("name");
        var thisType = getVariableType(left,methodName,table);
        String typeString = ollirTypes.toOllirType(thisType);


        if(TypeUtils.isClassField(left,table)){
            // code to compute the children
            var nextTemp = ollirTypes.nextTemp();
            var varCode = nextTemp + typeString + SPACE;
            code.append(varCode);
            code.append(ASSIGN);
            code.append(typeString);
            code.append(SPACE);
            var middleCode = "getfield(this, " + left + typeString + ");";
            code.append(middleCode);
            code.append(typeString);
            code.append(END_STMT);
        }

        code.append(mhs.getComputation());
        code.append(rhs.getComputation());

        var varCode = left + S_BRACKET + mhs.getCode() + T_BRACKET;
        code.append(varCode);
        var exprlType = getExprType(node.getChild(0));
        code.append(ollirTypes.toOllirType(exprlType));
        code.append(SPACE);
        var exprrType = getExprType(node.getChild(1));
        var ollirrType = ollirTypes.toOllirType(exprrType);
        var assign = ASSIGN + ollirrType + SPACE;
        code.append(assign);
        code.append(rhs.getCode());
        code.append(END_STMT);

        return code.toString();

    }


    private String visitAssignStmt(JmmNode node, Void unused) {

        String lhs = node.get("name");
        JmmNode rhsNode = node.getChild(0);

        // === Otimização i = i + 1 ===
        if (Kind.BINARY_OP_EXPR.check(rhsNode)) {
            String op = rhsNode.get("op");

            if ((op.equals("+") || op.equals("-")) &&
                    Kind.IDENTIFIER_EXPR.check(rhsNode.getChild(0)) &&
                    Kind.INT_LITERAL_EXPR.check(rhsNode.getChild(1))) {

                String leftName = rhsNode.getChild(0).get("name");
                String rhsValue = rhsNode.getChild(1).get("value");

            }
        }

        // Processamento normal
        OllirExprResult rhs = exprVisitor.visit(rhsNode);

        if (rhs == null || rhs.getCode() == null || rhs.getCode().isBlank()) {
            System.err.println("❌ MISSING RHS EXPRESSION for assignment to: " + lhs + ", kind: " + rhsNode.getKind());
        }

        StringBuilder code = new StringBuilder();

        var parent = getParent("MethodDecl", node);
        var methodName = parent.get("name");
        var thisType = getVariableType(lhs, methodName, table);
        String typeString = ollirTypes.toOllirType(thisType);

        boolean isInScope = parent.getChildren(VAR_DECL).stream().anyMatch(v -> v.get("name").equals(lhs))
                || parent.getChildren(PARAM).stream().anyMatch(p -> p.get("name").equals(lhs));

        if (TypeUtils.isClassField(lhs, table) && !isInScope) {
            code.append(rhs.getComputation());
            code.append("putfield(this, ").append(lhs).append(typeString)
                    .append(",").append(rhs.getCode()).append(").V").append(END_STMT);
        } else {
            var rhsres = rhs.getComputation();
            if (!rhsres.isEmpty()) {
                var aux = rhsres.split(NL);
                var tmp = rhs.getCode().split("\\.")[0];
                for (var a : aux) {
                    code.append(a.replace(tmp, lhs)).append(NL);
                }
            }
            else {
                code.append(lhs).append(typeString).append(SPACE)
                        .append(ASSIGN).append(typeString).append(SPACE)
                        .append(rhs.getCode()).append(END_STMT);
            }
            }

        return code.toString();
    }


    private String visitReturn(JmmNode node, Void unused) {
        Type retType;
        retType = TypeUtils.getExprType(node.getChild(0));
        StringBuilder code = new StringBuilder();


        var expr = node.getNumChildren() > 0 ? exprVisitor.visit(node.getChild(0)) : OllirExprResult.EMPTY;
        code.append(expr.getComputation());
        code.append("ret");
        code.append(ollirTypes.toOllirType(retType));
        code.append(SPACE);

        code.append(expr.getCode());


        code.append(END_STMT);

        return code.toString();
    }


    private String visitParam(JmmNode node, Void unused) {
        if(node.getParent().isInstance(CLASS_DECL)) {
            var typeCode = ollirTypes.toOllirType(node.getChild(0));
            var id = node.get("name");

            String code = ".field public" + SPACE + id + typeCode + END_STMT + NL;

            return code;
        } return "";
    }


    private String visitMethodDecl(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder(".method ");

        boolean isPublic = node.getBoolean("isPublic", false);

        if (isPublic) {
            code.append("public ");
        }

        boolean isStatic = node.getBoolean("isStatic", false);
        if (isStatic) {
            code.append("static ");
        }
        // name
        var name = node.get("name");
        code.append(name);

        // params
        int aux = 1;
        code.append("(");
        for(Symbol param : table.getParameters(name)) {
            if(aux == 0) code.append(",");
            code.append(param.getName()  + ollirTypes.toOllirType(param.getType()));
            aux--;
        }
        code.append(")");

        // type
        var retType = table.getReturnType(name);
        code.append(ollirTypes.toOllirType(retType));
        code.append(L_BRACKET);

        // var decl

        var varCode = node.getChildren(VAR_DECL).stream()
                .map(this::visit)
                .collect(Collectors.joining("\n   ", "   ", ""));

        code.append(varCode);
        code.append(NL);

        // rest of its children stmts
        var stmtsCode = node.getChildren(STMT).stream()
                .map(this::visit)
                .collect(Collectors.joining("\n   ", "   ", ""));

        code.append(stmtsCode);
        if(ollirTypes.toOllirType(retType).equals(".V")){code.append("ret.V;");}
        code.append(R_BRACKET);
        code.append(NL);

        return code.toString();
    }


    private String visitClass(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        code.append(NL);
        code.append(table.getClassName());

        if(table.getSuper() != null && !table.getSuper().equals("java.lang.Object")) {
            code.append(" extends " + table.getSuper());
        }
        
        code.append(L_BRACKET);
        code.append(NL);
        code.append(NL);

        for (var child : node.getChildren(VAR_DECL)) {
            var result = visit(child);
            code.append(result);
        }

        code.append(NL);

        code.append(buildConstructor());
        code.append(NL);



        for (var child : node.getChildren(METHOD_DECL)) {
            var result = visit(child);
            code.append(result);
        }

        code.append(R_BRACKET);

        return code.toString();
    }

    private String buildConstructor() {

        return """
                .construct %s().V {
                    invokespecial(this, "<init>").V;
                }
                """.formatted(table.getClassName());
    }


    private String visitProgram(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        node.getChildren().stream()
                .map(this::visit)
                .forEach(code::append);

        return code.toString();
    }

    /**
     * Default visitor. Visits every child node and return an empty string.
     *
     * @param node
     * @param unused
     * @return
     */
    private String defaultVisit(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        for (var child : node.getChildren()) {
            code.append(visit(child));
        }

        return code.toString();
    }



}
