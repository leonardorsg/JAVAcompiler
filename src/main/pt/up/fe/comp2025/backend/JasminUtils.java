package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.CallInstruction;
import org.specs.comp.ollir.inst.Instruction;
import org.specs.comp.ollir.type.*;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.lang.annotation.ElementType;
import java.util.*;

import static org.specs.comp.ollir.OperandType.*;

public class JasminUtils {

    private final OllirResult ollirResult;
    private static final String NL = "\n";

    public JasminUtils(OllirResult ollirResult) {
        // Can be useful to have if you expand this class with more methods
        this.ollirResult = ollirResult;
    }

    public String storeToRegister(Operand operand, Method currentMethod){
        StringBuilder builder = new StringBuilder();

        //Se o operando é um acesso a array, tratamos como inst especial
        if(operand instanceof ArrayOperand){
            builder.append("iastore");

            return builder.toString();
        }

        String varName = operand.getName();
        var varInfo = currentMethod.getVarTable().get(varName);
        int regIndex = varInfo.getVirtualReg();
        var type = varInfo.getVarType();


        if(type instanceof BuiltinType builtinType){
            switch (builtinType.getKind()){
                case INT32, BOOLEAN:{
                    builder.append(getIStore(regIndex));
                    break;
                }
                case STRING:{
                    builder.append(getAStore(regIndex));
                    break;
                }
                default: throw new NotImplementedException();
            }
        } else if(type instanceof ClassType classType){
            if(classType.getKind() == ClassKind.OBJECTREF){
                builder.append(getAStore(regIndex));
            } else throw new NotImplementedException();
        } else if(type instanceof ArrayType arrayType){
            builder.append(getAStore(regIndex));
        }


            return builder.toString();
    }

    public String getAStore(int index) {
        return index >= 0 && index <= 3 ? "astore_" + index  : "astore " + index ;

    }

    public String getIStore(int index) {
        return index >= 0 && index <= 3 ? "istore_" + index : "istore " + index;

    }

    public String getILoad(int index) {
        return index >= 0 && index <= 3 ? "iload_" + index : "iload " + index;
    }

    public String getALoad(int index) {
        return index >= 0 && index <= 3 ? "aload_" + index : "aload " + index;

    }

    public boolean isZeroLiteral(Element el) {
        return el instanceof LiteralElement literal && "0".equals(literal.getLiteral());
    }

    public boolean isConditionalOp(OperationType op) {
        return switch (op) {
            case LTH, GTH, EQ, NEQ, LTE, GTE -> true;
            default -> false;
        };
    }

    public String resolveOperation(OperationType op, boolean singleOperand) {
        if (singleOperand) {
            return switch (op) {
                case LTH -> "iflt";
                case GTH -> "ifgt";
                case EQ  -> "ifeq";
                case NEQ -> "ifne";
                case LTE -> "ifle";
                case GTE -> "ifge";
                default -> throw new NotImplementedException("Unimplemented conditional op: " + op);
            };
        }

        return switch (op) {
            case ADD -> "iadd";
            case SUB -> "isub";
            case MUL -> "imul";
            case DIV -> "idiv";
            case ANDB -> "iand";
            case LTH -> "if_icmplt";
            case GTE -> "if_icmpge";
            case EQ, NEQ, GTH, LTE -> throw new NotImplementedException("Not supported as non-zero comparison: " + op);
            default -> throw new NotImplementedException("Unsupported binary op: " + op);
        };
    }

    public String emitBranchLabels(Instruction instr, Method currentMethod) {
        int labelId = currentMethod.getLabels().size();

        String trueLabel = "j_true_" + labelId;
        String exitLabel = "j_false_" + labelId;

        // Registra os rótulos no método
        currentMethod.addLabel(trueLabel, instr);
        currentMethod.addLabel(exitLabel, instr);

        List<String> codeLines = new ArrayList<>();
        codeLines.add(" " + trueLabel);
        codeLines.add("iconst_0");          // valor falso
        codeLines.add("goto " + exitLabel);
        codeLines.add(trueLabel + ":");
        codeLines.add("iconst_1");          // valor verdadeiro
        codeLines.add(exitLabel + ":" + NL);

        return String.join(NL, codeLines);
    }





    public String getModifier(AccessModifier accessModifier) {
        return accessModifier != AccessModifier.DEFAULT ?
                accessModifier.name().toLowerCase() + " " :
                "";
    }

    public String getArrayType(Type type) {
        if(type instanceof BuiltinType builtinType) {
            switch (builtinType.getKind()) {
                case INT32: return "int";
                case BOOLEAN: return "boolean";
                case STRING: return "java/lang/String";
                default: throw new NotImplementedException("Unsupported type: " + type);
            }
        }
        else if(type instanceof ClassType classType) {
            switch (classType.getKind()) {
                case CLASS: return "java/lang/Object";
                case OBJECTREF: return "java/lang/Object";
                default: throw new NotImplementedException("Unsupported type: " + type);
            }
        }

        throw new NotImplementedException("Unsupported type: " + type);
    }

    public String getDescriptor(Type type, Method currentMethod, Map<String, String> classPath) {
        if (type instanceof ArrayType array) {
            return "[" + getDescriptor(array.getElementType(), currentMethod, classPath);
        }
        if(type instanceof BuiltinType builtinType) {
            switch (builtinType.getKind()) {
                case INT32: return "I";
                case BOOLEAN: return "Z";
                case STRING: return "Ljava/lang/String;";
                case VOID: return "V";
                default: throw new NotImplementedException("Unsupported type: " + type);
            }
        }

        if(type instanceof ClassType classType) {
            switch (classType.getKind()) {
                case CLASS: return "L" + currentMethod.getClass().getName().toLowerCase() +  ";";
                case OBJECTREF: {
                    String className = ((ClassType) type).getName();
                    String fullPath = classPath.getOrDefault(className, className);
                    return  "L" + fullPath + ";";
                }
                case THIS: return "L" + currentMethod.getOllirClass().getClassName().toLowerCase() +  ";";
                default: throw new NotImplementedException("Unsupported type: " + type);
            }
        }
        throw new NotImplementedException("Unsupported type: " + type);
    }

    public String extractMethodName(CallInstruction call) {
        Optional<Element> maybeMethod = call.getMethodNameTry();

        if (maybeMethod.isEmpty()) {
            return "<init>";
        }

        Element methodElem = maybeMethod.get();

        if (methodElem instanceof LiteralElement literalElem) {
            String raw = literalElem.getLiteral();
            return cleanQuotes(raw);
        }

        return methodElem.toString();
    }

    private String cleanQuotes(String input) {
        if (input.length() >= 2 && input.startsWith("\"") && input.endsWith("\"")) {
            return input.substring(1, input.length() - 1);
        }
        return input;
    }

    public String resolveIntLoadOpcode(int n) {
        if (n >= -1 && n <= 5) {
            return "iconst_" + n + NL;
        }
        if (n >= -128 && n <= 127) {
            return "bipush " + n + NL;
        }
        if (n >= -32768 && n <= 32767) {
            return "sipush " + n + NL;
        }
        return "ldc " + n + NL;
    }

}

