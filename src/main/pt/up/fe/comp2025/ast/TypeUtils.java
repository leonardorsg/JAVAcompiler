package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmNode;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmVisitor;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Utility methods regarding types.
 */
public class TypeUtils {


    private final JmmSymbolTable table;

    public TypeUtils(SymbolTable table) {
        this.table = (JmmSymbolTable) table;
    }

    public static Type newIntType() {
        var type = new Type("int", false);
        type.putObject("isVarargs", false);
        return type;
    }

    public static Type newBoolType() {
        var type = new Type("boolean", false);
        type.putObject("isVarargs", false);
        return type;
    }

    public static Type newStringType() {
        var type = new Type("String", false);
        type.putObject("isVarargs", false);
        return type;
    }

    public static Type newArrayType() {
        var type = new Type("int", true);
        type.putObject("isVarargs", false);
        return type;
    }

    public static Type newVarargType() {
        var type = new Type("int", false);
        type.putObject("isVarargs", true);
        return type;
    }

    public static Type newClassType(String name) {
        var type = new Type(name, false);
        type.putObject("isVarargs", false);
        type.putObject("isClass", true);
        return type;
    }

    public static Type newStringArrayType() {
        var type = new Type("String", true);
        type.putObject("isVarargs", false);
        return type;

    }

    public static Type newStringVarargsType() {
        var type = new Type("String", true);
        type.putObject("isVarargs", true);
        return type;

    }

    public static Type newVoidType() {
        var type = new Type("void", false);
        type.putObject("isVarargs", false);
        return type;
    }

    public static Type convertType(JmmNode type) {

        if (type.getKind().equals("ArrayType")) {return newArrayType();}
        if (type.getKind().equals("ClassType")) {return newClassType(type.get("className"));}
        if (type.getKind().equals("VarargsType")) {return newVarargType();}
        if (type.getKind().equals("IntType")) {return newIntType();}
        if (type.getKind().equals("StringType")) {return newStringType();}
        if (type.getKind().equals("BooleanType")) {return newBoolType();}
        if (type.getKind().equals("StringVarargsType")) {return newStringVarargsType();}

        return null;
    }


    public static JmmNode getParent(String parent, JmmNode child){
        JmmNode result = child.getParent();
        while(true){
            if(result.getKind().equals(parent)) break;
            result = result.getParent();
        }
        return result;
    }
    /**
     * Gets the {@link Type} of an arbitrary expression.
     *
     * @param expr
     * @return
     */
    public static Type getExprType(JmmNode expr) {
        return getType(expr);
    }

    public static Type getType(JmmNode expr) {

        List<JmmNode> nodes = expr.getChildren();
        int size = nodes.size();

        System.out.println("expr: " + expr.getKind() + " " + expr.getLine() + " " + expr.getColumn());

        List<Type> types = new ArrayList<>(size);
        Type returnType = null;

        if(expr.isInstance("MethodCallExpr")){
            JmmNode parent = expr.getParent();
            if(parent.isInstance(RETURN_STMT) && isImport(expr.getChild(0))){
                var method = getParent("MethodDecl", expr);
                Type methodType = null;
                for( var type : method.getChildren(TYPE)){
                    methodType = convertType(type);
                }
                return methodType;
            }

            parent = getParent("ClassDecl", expr);


            for(var method : parent.getChildren(METHOD_DECL)){
                if(method.get("name").equals(expr.get("methodName"))){
                    for(var type : method.getChildren(TYPE)) {
                        if (type.getKind().equals("ArrayType")) {
                            return newArrayType();
                        }
                        if (type.getKind().equals("ClassType")) {return newClassType(type.get("className"));}
                        if (type.getKind().equals("VarargsType")) {return newVarargType();}
                        if (type.getKind().equals("IntType")) {return newIntType();}
                        if (type.getKind().equals("StringType")) {return newStringType();}
                        if (type.getKind().equals("BooleanType")) {return newBoolType();}
                        if (type.getKind().equals("StringVarargsType")) {return newStringVarargsType();}

                    }
                }
            }
        }
        if (expr.getKind().equals("ArrayLiteralExpr")) {
            return new Type("int", true); // Retorna int[]
        }

        if(expr.isInstance("BooleanExpr")){
            returnType = newBoolType();
        }
        if(expr.isInstance("LengthAccessExpr")){
            return newIntType();
        }

        if(expr.isInstance("NewArrayExpr")){
            return newArrayType() ;
        }

        if(expr.isInstance("FieldAccessExpr")){
            var field = expr.get("field");
            return findVarType(expr, field);
        }

        if(expr.isInstance("BinaryOpExpr")){
            var op = expr.get("op");
            if(op.equals("<") || op.equals(">") || op.equals("<=") || op.equals(">=")){
                return newBoolType();
            } else if(op.equals("*") || op.equals("/") || op.equals("-") || op.equals("+")){
                return newIntType();
            } else if(op.equals("==") || op.equals("!=")){
                return getExprType(expr.getChild(0));
            }
        }

        if(expr.isInstance("ArrayAccessExpr")){
            return newIntType();
        }

        if(expr.isInstance("NewObjectExpr")){
            return newClassType(expr.get("object"));
        }



        if (size == 0) {

            if(expr.isInstance("BooleanExpr")){
                returnType = newBoolType();
            }

            if(expr.isInstance("IntLiteralExpr")){
                returnType = newIntType();
            }

            if(expr.isInstance("StringLiteralExpr")){
                returnType = newStringType();
            }

            if(expr.getKind().equals("ArrayLiteralExpr")){
                return newArrayType();
            }

            if(expr.isInstance("IdentifierExpr")){

                returnType = findVarType(expr, expr.get("name"));
            }

            if(expr.isInstance("ThisExpr")){
                JmmNode parent = expr.getParent();
                while(true){
                    if(parent.getKind().equals("ClassDecl")) break;
                    parent = parent.getParent();
                }
                return newClassType(parent.get("name"));
            }


            return returnType;
        }
        else {
            var parent = expr.getParent();

            if(parent != null && (Objects.equals(parent.getKind(), "AssignmentStmt"))){
                return findVarType(parent, parent.get("name"));
            }

            if(parent != null && (Objects.equals(parent.getKind(), "ArrayAssignStmt"))){
                return new Type("int", false);
            }

            for(JmmNode node : nodes){
                Type type = getType(node);

                types.add(type);
                returnType = type;
            }
            System.out.println("Tipo não identificado em getType(): " + expr.getKind());

            return returnType;
        }
    }

    public static JmmNode getChild(JmmNode expr) {
        try{
        var child = expr.getChild(0);
        while(child != null){
            if(child.getKind().equals("IntLiteralExpr")){ return child; }
            if(child.getKind().equals("BooleanExpr")){ return child; }
            if(child.getKind().equals("IdentifierExpr")){ return child; }
            if(child.getKind().equals("ThisExpr")){ return getChild(child.getParent().getChild(1)); }
            if(child.getKind().equals("NewObjectExpr")){ return child; }

            child = child.getChild(0);
        }
        return null;}
        catch(Exception e){
            return expr;
        }
    }

    public static boolean isImport(JmmNode node) {
        var child = getChild(node);
        if(!child.isInstance(IDENTIFIER_EXPR)) return false;
        var classdecl = getParent("ClassDecl", node);
        for(var imports : classdecl.getChildren(IMPORT_DECL)){
            if(imports.get("name").contains(child.get("name"))) return true;
        }


        return false;
    }

    private static Type findVarType(JmmNode ancestor, String name) {
        JmmNode parent = ancestor.getParent();
        JmmNode method = ancestor;
        boolean notFound = true;
        while(true){
            if(parent.getKind().equals("MethodDecl") && notFound){notFound = false; method = parent;
               }
            if(parent.getKind().equals("ClassDecl")) break;
            parent = parent.getParent();
        }


        if(parent.get("name").equals(name)){ return newClassType(parent.get("name"));}

        for (JmmNode node : parent.getChildren("VarDecl")){
            if(node.get("name").equals(name)){
                if(node.get("typeNode").equals("ArrayType")) { return newArrayType(); }
                if(node.getChild(0).getKind().equals("ClassType")) {return newClassType(node.getChild(0).get("className")); }
                if(node.get("typeNode").equals("VarargsType")) { return newVarargType(); }
                if(node.get("typeNode").equals("IntType")) { return newIntType();}
                if(node.get("typeNode").equals("StringType")) { return newStringType(); }
                if(node.get("typeNode").equals("BooleanType")) { return newBoolType(); }
                if (node.get("typeNode").equals("StringVarargsType")) {return newStringVarargsType();}

            }
        }

        for (JmmNode node : method.getChildren("Param")){
            if(node.get("name").equals(name)){
                if(node.get("typeNode").equals("ArrayType")) { return newArrayType(); }
                if(node.getChild(0).getKind().equals("ClassType")) {return newClassType(node.getChild(0).get("className")); }
                if(node.get("typeNode").equals("VarargsType")) { return newVarargType(); }
                if(node.get("typeNode").equals("IntType")) { return newIntType();}
                if(node.get("typeNode").equals("StringType")) { return newStringType(); }
                if(node.get("typeNode").equals("BooleanType")) { return newBoolType(); }
                if (node.get("typeNode").equals("StringVarargsType")) {return newStringVarargsType();}

            }
        }




        for (JmmNode node : method.getChildren("VarDecl")){
            if(node.get("name").equals(name)){
                if(node.get("typeNode").equals("ArrayType")) { return newArrayType(); }
                if(node.getChild(0).getKind().equals("ClassType")) {return newClassType(node.getChild(0).get("className")); }
                if(node.get("typeNode").equals("VarargsType")) { return newVarargType(); }
                if(node.get("typeNode").equals("IntType")) { return newIntType();}
                if(node.get("typeNode").equals("StringType")) { return newStringType(); }
                if(node.get("typeNode").equals("BooleanType")) { return newBoolType(); }
                if (node.get("typeNode").equals("StringVarargsType")) {return newStringVarargsType();}

            }
        }


        return null;
    }

    public static Symbol getSymbol(JmmNode node,String name) {
        if(node.get(name).equals("IntType")){
            var newSymbol = new Symbol(TypeUtils.newIntType(), node.get("name"));
            return newSymbol;
        } else if(node.get(name).equals("BooleanType")){
            var newSymbol = new Symbol(TypeUtils.newBoolType(), node.get("name"));
            return newSymbol;
        } else if(node.get(name).equals("StringType")){
            var newSymbol = new Symbol(TypeUtils.newStringType(), node.get("name"));
            return newSymbol;
        } else if(node.get(name).equals("ArrayType")){
            var newSymbol = new Symbol(TypeUtils.newArrayType(), node.get("name"));
            return newSymbol;
        } else if(node.get(name).equals("VarargsType")){
            var newSymbol = new Symbol(TypeUtils.newVarargType(), node.get("name"));
            return newSymbol;
        } else if(node.get(name).equals("StringArrayType")){
            var newSymbol = new Symbol(TypeUtils.newStringArrayType(), node.get("name"));
            return newSymbol;
        } else if(node.get(name).equals("StringVarargsType")){
            var newSymbol = new Symbol(TypeUtils.newStringVarargsType(), node.get("name"));
            return newSymbol;
        } else if(node.get(name).equals("VoidType")){
            var newSymbol = new Symbol(TypeUtils.newVoidType(), node.get("name"));
            return newSymbol;
        }
        else {
            var newSymbol = new Symbol(TypeUtils.newClassType(node.getChild(0).get("className")), node.get("name"));
            return newSymbol;
        }
    }

    public static Type getVariableType(String varName, String methodName, SymbolTable symbolTable) {

        if (methodName == null) {
            System.out.println("ERRO: methodName está nulo em getVariableType()!");
            return new Type("unknown", false);
        }

        List<String> imports = symbolTable.getImports();
        if(imports != null) {
            for (String imported : imports) {
                String[] parts = imported.split("\\."); // Split by "."
                String result = parts[parts.length - 1]; // Get last part
                if (result.equals(varName)) {
                    return new Type(result, false);
                }
            }
        }
        // 1️⃣ Verifica primeiro nas variáveis locais do método
        List<Symbol> localVars = symbolTable.getLocalVariables(methodName);
        if (localVars != null) {
            for (Symbol var : localVars) {
                if (var.getName().equals(varName)) {
                    return var.getType();
                }
            }
        }


        // 2️⃣ Se não encontrou, verifica nos parâmetros do método
        List<Symbol> params = symbolTable.getParameters(methodName);
        if (params != null) {
            for (var param : params) {
                if (param.getName().equals(varName)) {
                    return param.getType();
                }
            }
        }

        // 3️⃣ Se não encontrou, verifica nos campos da classe
        List<Symbol> fields = symbolTable.getFields();
        if(fields != null) {
            for (Symbol field : fields) {
                if (field.getName().equals(varName)) {
                    return field.getType();
                }
            }
        }


        // 4️⃣ Se não encontrou em nenhum lugar, retorna "unknown"
        return new Type("unknown", false);
    }

    public static boolean isClassField(String varName, SymbolTable symbolTable) {
        for(var field : symbolTable.getFields()) {
            if(field.getName().equals(varName)) {
                return true;
            }
        }

        return false;
    }

}
