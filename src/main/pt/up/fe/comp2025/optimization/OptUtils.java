package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.collections.AccumulatorMap;

import static pt.up.fe.comp2025.ast.Kind.TYPE;

public class OptUtils {

    private final AccumulatorMap<String> temporaries;
    private final TypeUtils types;

    public OptUtils(TypeUtils types) {
        this.types = types;
        this.temporaries = new AccumulatorMap<>();
    }

    public OllirExprResult generateOllirArray(String ollirType, int n){
        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();

        var tmp = nextTemp();
        code.append(tmp);
        code.append(ollirType);
        var computationCode = code + " :=" + ollirType + " new(array, " + n + ".i32)" + ollirType + ";\n";
        computation.append(computationCode);

        return new OllirExprResult(code.toString(), computation.toString());
    }


    public String nextTemp() {
        return nextTemp("tmp");
    }

    public String nextTemp(String prefix) {
        var nextTempNum = temporaries.add(prefix) - 1;
        return prefix + nextTempNum;
    }

    public String toOllirType(JmmNode typeNode) {
        TYPE.checkOrThrow(typeNode);
        return toOllirType(types.convertType(typeNode));
    }

    public String toOllirType(Type type) {
        StringBuilder code = new StringBuilder();
        if(type == null) return "";
        if(type.isArray()) code.append(".array");
        if(type.hasAttribute("isVarargs") && type.getObject("isVarargs").equals(true)) code.append(".array");
        if(type.hasAttribute("isClass") && type.getObject("isClass").equals(true)) code.append(".").append(type.getName());
        else code.append(toOllirType(type.getName()));
        return code.toString();
    }

    public boolean isBooleanConstant(String code) {
        return "0.bool".equals(code) || "1.bool".equals(code);
    }

    public String toOllirType(String typeName) {
        return "." + switch (typeName) {
            case "int" -> "i32";
            case "boolean" -> "bool";
            case "String" -> "String";
            case "void" -> "V";
            default -> typeName;
        };
    }

    public String removeType(String typeName) {
        String[] split = typeName.split("\\.");
        boolean isArray = false;

        if(typeName.contains("array")) isArray=true;

        if(split.length < 3 || split.length == 3 && isArray) return split[0];
        return split[0] + "." + split[1];
    }


}
