package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.*;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.specs.util.classmap.FunctionClassMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;
import pt.up.fe.specs.util.utilities.StringLines;

import javax.lang.model.type.TypeKind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static java.lang.Math.max;
import static org.specs.comp.ollir.OperandType.*;

/**
 * Generates Jasmin code from an OllirResult.
 * <p>
 * One JasminGenerator instance per OllirResult.
 */
public class JasminGenerator {

    private static final String NL = "\n";
    private static final String TAB = "   ";
    private static final String SPACE = " ";

    private final OllirResult ollirResult;

    List<Report> reports;

    String code;

    Method currentMethod;
    Map<String, String> classPath;

    private final JasminUtils types;
    private Limits limits;
    private boolean popping = true;

    private final FunctionClassMap<TreeNode, String> generators;

    public JasminGenerator(OllirResult ollirResult) {
        this.ollirResult = ollirResult;
        this.classPath = new HashMap<>();
        reports = new ArrayList<>();
        code = null;
        currentMethod = null;
        limits = null;

        ollirResult.getOllirClass().getImports().forEach(importEntry -> {
            int lastDot = importEntry.lastIndexOf('.');
            String simpleName = (lastDot == -1) ? importEntry: importEntry.substring(lastDot + 1);
            this.classPath.put(simpleName, importEntry.replace('.', '/'));
        });

        types = new JasminUtils(ollirResult);

        this.generators = new FunctionClassMap<>();
        generators.put(ClassUnit.class, this::generateClassUnit);
        generators.put(Method.class, this::generateMethod);
        generators.put(Field.class, this::generateField);
        generators.put(AssignInstruction.class, this::generateAssign);
        generators.put(SingleOpInstruction.class, this::generateSingleOp);
        generators.put(LiteralElement.class, this::generateLiteral);
        generators.put(Operand.class, this::generateOperand);
        generators.put(BinaryOpInstruction.class, this::generateBinaryOp);
        generators.put(UnaryOpInstruction.class, this::generateUnaryOp);
        generators.put(ReturnInstruction.class, this::generateReturn);
        generators.put(NewInstruction.class, this::generateNew);
        generators.put(InvokeSpecialInstruction.class, this::generateInvokeSpecial);
        generators.put(InvokeStaticInstruction.class, this::generateInvokeStatic);
        generators.put(ArrayLengthInstruction.class, this::generateArrayLength);
        generators.put(InvokeVirtualInstruction.class, this::generateInvokeVirtual);
        generators.put(SingleOpCondInstruction.class, this::generateSingleOpCond);
        generators.put(GotoInstruction.class, this::generateGoto);
        generators.put(OpCondInstruction.class, this::generateOpCond);
        generators.put(PutFieldInstruction.class, this::generatePutField);
        generators.put(GetFieldInstruction.class, this::generateGetField);
    }



    private String apply(TreeNode node) {
        var code = new StringBuilder();

        // Print the corresponding OLLIR code as a comment
        //code.append("; ").append(node).append(NL);

        code.append(generators.apply(node));

        return code.toString();
    }


    public List<Report> getReports() {
        return reports;
    }

    public String build() {

        // This way, build is idempotent
        if (code == null) {
            code = apply(ollirResult.getOllirClass());
        }

        return code;
    }


    private String generateClassUnit(ClassUnit classUnit) {
        StringBuilder code = new StringBuilder();

        // Gera declaração da classe com 'public'
        String className = ollirResult.getOllirClass().getClassName();
        code.append(".class ").append(className).append(NL).append(NL);

        // Define superclasse dinamicamente
        code.append(".super ");
        if (classUnit.getSuperClass() != null) {
            if (classPath.containsKey(classUnit.getSuperClass())) {
                code.append(classPath.get(classUnit.getSuperClass()));
            } else if ("Object".equals(classUnit.getSuperClass())) {
                code.append("java/lang/Object");
            } else {
                code.append(classUnit.getSuperClass());
            }
        } else {
            code.append("java/lang/Object");
        }
        code.append(NL);

        // Gera campos da classe
        for (var field : ollirResult.getOllirClass().getFields()) {
            code.append(generators.apply(field));
        }

        // Gera construtor padrão
        StringBuilder defaultConstructor = new StringBuilder("""
            ;default constructor
            .method public <init>()V
                aload_0
                invokespecial """);

        if (classUnit.getSuperClass() != null) {
            if (classPath.containsKey(classUnit.getSuperClass())) {
                defaultConstructor.append(SPACE);
                defaultConstructor.append(classPath.get(classUnit.getSuperClass()));
            } else if ("Object".equals(classUnit.getSuperClass())) {
                defaultConstructor.append(" java/lang/Object");
            } else {
                defaultConstructor.append(SPACE);
                defaultConstructor.append(classUnit.getSuperClass());
            }
        } else {
            defaultConstructor.append(" java/lang/Object");
        }


        defaultConstructor.append("/<init>()V").append(NL);
        defaultConstructor.append("""
                return
            .end method
            """);

        code.append(defaultConstructor);

        // Gera todos os métodos (exceto o construtor)
        for (var method : ollirResult.getOllirClass().getMethods()) {
            if (!method.isConstructMethod()) {
                code.append(generators.apply(method));
            }
        }

        return code.toString();
    }



    private String generateMethod(Method method) {
        currentMethod = method;
        limits = new Limits();

        StringBuilder code = new StringBuilder();

        // Modificadores de acesso
        StringBuilder modifier = new StringBuilder();
        modifier.append(types.getModifier(method.getMethodAccessModifier()));
        if (method.isStaticMethod()) {
            modifier.append("static ");
        }

        String methodName = method.getMethodName();

        // Assinatura de parâmetros
        String paramDesc = method.getParams().stream()
                .map(param -> {
                    if (!(param instanceof Operand operand)) {
                        throw new RuntimeException("Expected Operand, got " + param.getClass());
                    }
                    return types.getDescriptor(operand.getType(), method, classPath);
                })
                .collect(Collectors.joining());

        String returnDesc = types.getDescriptor(method.getReturnType(), method, classPath);

        code.append("\n.method ").append(modifier)
                .append(methodName)
                .append("(").append(paramDesc).append(")")
                .append(returnDesc).append(NL);

        // Atualiza limites de registradores locais com base nas variáveis
        for (Element param : method.getParams()) {
            if (param instanceof Operand operand) {
                int reg = method.getVarTable().get(operand.getName()).getVirtualReg();
                limits.updateLocals(reg);
            } else {
                throw new RuntimeException("Expected Operand parameter, got: " + param.getClass());
            }
        }

        for (var varInfo : method.getVarTable().values()) {
            limits.updateLocals(varInfo.getVirtualReg());
        }

        // Verifica se precisa contar 'this' manualmente
        if (!method.isStaticMethod() && !method.getVarTable().containsKey("this")) {
            limits.updateLocals(0); // registrador 0 reservado para 'this'
        }

        // Corpo das instruções com labels
        StringBuilder bodyCode = new StringBuilder();
        for (var inst : method.getInstructions()) {
            for (var entry : currentMethod.getLabels().entrySet()) {
                if (entry.getValue().equals(inst)) {
                    bodyCode.append(entry.getKey()).append(":").append(NL);
                }
            }

            String instCode = StringLines.getLines(apply(inst)).stream()
                    .collect(Collectors.joining(NL + TAB, TAB, NL));

            bodyCode.append(instCode);
        }

        // Limites
        code.append(TAB).append(".limit stack ").append(limits.getMaxStack()).append(NL);
        code.append(TAB).append(".limit locals ").append(limits.getMaxLocals()).append(NL);

        code.append(bodyCode);
        code.append(".end method\n");

        // Reset
        currentMethod = null;
        limits = null;

        return code.toString();
    }

    private String generateField(Field field) {
        StringBuilder code = new StringBuilder();

        code.append(".field ");
        var fieldName = field.getFieldName();


        //modifier
        var modifier = switch (field.getFieldAccessModifier()){
            case PUBLIC -> "public ";
            case PRIVATE -> "private ";
            case PROTECTED -> "protected ";
            case DEFAULT -> "public ";
        };

        if(!modifier.isEmpty()){
            code.append(modifier);
        }
        code.append("'" + fieldName + "' ");
        var type = types.getDescriptor(field.getFieldType(), currentMethod, classPath);
        code.append(type).append(NL);

        return code.toString();
    }

    private String generatePutField(PutFieldInstruction putFieldInstruction) {
        StringBuilder code = new StringBuilder();

        code.append("aload_0" + NL);

        //Carrega valor a ser atribuido
        var valueCode = generators.apply(putFieldInstruction.getValue());
        code.append(valueCode);

        //instrução putfield
        var className = currentMethod.getOllirClass().getClassName();
        var fieldName = putFieldInstruction.getField().getName();
        var fieldType = types.getDescriptor(putFieldInstruction.getField().getType(), currentMethod, classPath);

        code.append("putfield " + className + "/" + fieldName + SPACE + fieldType + NL);

        return code.toString();

    }

    private String generateGetField(GetFieldInstruction getFieldInstruction) {
        StringBuilder code = new StringBuilder();

        code.append("aload_0" + NL);

        var className = currentMethod.getOllirClass().getClassName();
        var fieldName = getFieldInstruction.getField().getName();
        var fieldType = types.getDescriptor(getFieldInstruction.getField().getType(), currentMethod, classPath);

        code.append("getfield " + className + "/" + fieldName + SPACE + fieldType + NL);

        limits.incrementStack(1);
        return code.toString();
    }

    private String generateNew(NewInstruction newInstruction) {
        var caller = newInstruction.getCaller().getType();
        if(caller instanceof ArrayType arrayType) {
            StringBuilder code = new StringBuilder();
            if(newInstruction.getArguments().size() < 1) {
                throw new IllegalArgumentException();
            }
            code.append(apply(newInstruction.getArguments().getFirst()));
            var newType = types.getArrayType(arrayType.getElementType());

            code.append("newarray " + newType + NL);
            limits.incrementStack(1);

            return code.toString();
        }
        else if(caller instanceof ClassType classType) {
            StringBuilder code = new StringBuilder();

            var className = classPath.getOrDefault(classType.getName(), classType.getName());
            code.append("new " + className + NL);
            popping = false;
            limits.incrementStack(1);

            return code.toString();
        }


        throw new NotImplementedException();
    }

    private String generateAssign(AssignInstruction assign) {
        var code = new StringBuilder();

        var target = assign.getDest();


        if (!(target instanceof Operand destOperand)) {
            System.err.println("Expected Operand, got: " + target.getClass());
            throw new NotImplementedException(target.getClass());
        }

        // iinc otimizado: x = x + c
        if (assign.getRhs() instanceof BinaryOpInstruction binOp) {
            var left = binOp.getLeftOperand();
            var right = binOp.getRightOperand();
            var opType = binOp.getOperation().getOpType();

            if (left instanceof Operand leftOperand &&
                    destOperand.getName().equals(leftOperand.getName()) &&
                    (opType == OperationType.ADD || opType == OperationType.SUB) &&
                    right instanceof LiteralElement literalRight) {

                int regIndex = currentMethod.getVarTable().get(leftOperand.getName()).getVirtualReg();
                String value = literalRight.getLiteral();

                code.append("iinc ").append(regIndex).append(SPACE)
                        .append(opType == OperationType.SUB ? "-" : "").append(value).append(NL);
                return code.toString();
            } else if( right instanceof Operand rightOperand && destOperand.getName().equals(rightOperand.getName()) &&
                    (opType == OperationType.ADD || opType == OperationType.SUB) && left instanceof LiteralElement literalLeft) {

                int regIndex = currentMethod.getVarTable().get(rightOperand.getName()).getVirtualReg();
                String value = literalLeft.getLiteral();

                code.append("iinc ").append(regIndex).append(SPACE)
                        .append(opType == OperationType.SUB ? "-" : "").append(value).append(NL);
                return code.toString();
            }
        }

        // a[i] = x
        if (target instanceof ArrayOperand arrayRef) {
            code.append(generators.apply(arrayRef));
            code.append(generators.apply(assign.getRhs()));
            code.append("iastore").append(NL);
            limits.decrementStack(3);
            return code.toString();
        }

        // x = new int[5]
        if (assign.getRhs() instanceof NewInstruction newInstr &&
                newInstr.getCaller().getType() instanceof ArrayType) {

            code.append(generators.apply(newInstr));
            code.append(types.storeToRegister(destOperand, currentMethod)).append(NL);
            limits.decrementStack(1);
            return code.toString();
        }

        // x = a[i]
        if (assign.getRhs() instanceof SingleOpInstruction singleOp &&
                singleOp.getSingleOperand() instanceof ArrayOperand arrayOperand) {

            code.append(generators.apply(arrayOperand)); // array + index
            code.append("iaload").append(NL);
            limits.decrementStack(2);
            code.append(types.storeToRegister(destOperand, currentMethod)).append(NL);
            limits.decrementStack(1);
            return code.toString();
        }

        // Caso geral: x = y, x = 3, x = y + z, etc
        code.append(generators.apply(assign.getRhs()));
        code.append(types.storeToRegister(destOperand, currentMethod)).append(NL);
        limits.decrementStack(1);
        return code.toString();
    }



    private String generateArrayLength(ArrayLengthInstruction arrayLengthInstruction) {
        StringBuilder code = new StringBuilder();

        //Primeiro carrega ref do array
        var arrayRef = arrayLengthInstruction.getOperands().get(0);
        var loadArrayRef = generators.apply(arrayRef);
        code.append(loadArrayRef);

        code.append("arraylength " + NL);

        if(popping) {
            limits.decrementStack(1);
        }

        return code.toString();
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateLiteral(LiteralElement literal) {
        StringBuilder code = new StringBuilder();

        var raw = literal.getLiteral();
        int num = Integer.parseInt(raw);

        var opcode = types.resolveIntLoadOpcode(num);
        code.append(opcode).append(NL);

        limits.incrementStack(1);

        return code.toString();
    }

    private String generateInvokeStatic(InvokeStaticInstruction invokeStatic) {
        StringBuilder code = new StringBuilder();

        Element caller = invokeStatic.getCaller();
        if(!(caller instanceof Operand operand)){
            throw new NotImplementedException(caller.getClass());
        }

        String className;
        className = classPath.getOrDefault(operand.getName(), operand.getName());



        String methodName = types.extractMethodName(invokeStatic);

        for(var arg : invokeStatic.getArguments()) {
            code.append(generators.apply(arg));
        }

        String returnType = types.getDescriptor(invokeStatic.getReturnType(), currentMethod, classPath);

        code.append("invokestatic " + className + "/" + methodName + "(");
        code.append(invokeStatic.getArguments().stream()
                .map(arg -> types.getDescriptor(arg.getType(), currentMethod,classPath)).collect(Collectors.joining())).append(")");
        code.append(returnType).append(NL);

        limits.decrementStack(invokeStatic.getArguments().size());

        if (!invokeStatic.getReturnType().equals(VOID)) {
            limits.incrementStack(1);
            if (popping) {
                limits.decrementStack(1);
                popping = true;
            }
        }

        return code.toString();
    }

    private String generateInvokeSpecial(InvokeSpecialInstruction invokeSpecial) {
        StringBuilder code = new StringBuilder();

        Element caller = invokeSpecial.getCaller();
        if(!(caller instanceof Operand operand)){
            throw new NotImplementedException(caller.getClass());
        }

        String className;
        if(caller.getType() instanceof ClassType classType) {
            className = classPath.getOrDefault(classType.getName(), classType.getName());
        } else {
            className = classPath.getOrDefault(operand.getName(), operand.getName());

        }

        String methodName = types.extractMethodName(invokeSpecial);

        //Carrega o objeto this
        code.append(generators.apply(invokeSpecial.getOperands().get(0)));

        for(var arg : invokeSpecial.getArguments()) {
            code.append(generators.apply(arg));
        }

        String returnType = types.getDescriptor(invokeSpecial.getReturnType(), currentMethod, classPath);

        code.append("invokespecial " + className + "/" + methodName + "(");
        code.append(invokeSpecial.getArguments().stream()
                .map(arg -> types.getDescriptor(arg.getType(), currentMethod,classPath)).collect(Collectors.joining())).append(")");
        code.append(returnType).append(NL);

        limits.decrementStack(invokeSpecial.getArguments().size() - 1);

        if (!invokeSpecial.getReturnType().equals(VOID)) {
            limits.incrementStack(1);
            if (popping) {
                limits.decrementStack(1);
                popping = true;
            }
        }

        return code.toString();

    }

    private String generateInvokeVirtual(InvokeVirtualInstruction invokeInstruction) {
        StringBuilder code = new StringBuilder();

        Element caller = invokeInstruction.getCaller();
        if(!(caller instanceof Operand operand)){
            throw new NotImplementedException(caller.getClass());
        }

        String className;
        if(caller.getType() instanceof ClassType classType) {
            className = classPath.getOrDefault(classType.getName(), classType.getName());
        } else {
            className = classPath.getOrDefault(operand.getName(), operand.getName());

        }

        String methodName = types.extractMethodName(invokeInstruction);

        //Carrega o objeto this
        code.append(generators.apply(invokeInstruction.getOperands().get(0)));

        for(var arg : invokeInstruction.getArguments()) {
            code.append(generators.apply(arg));
        }

        String returnType = types.getDescriptor(invokeInstruction.getReturnType(), currentMethod, classPath);

        code.append("invokevirtual " + className + "/" + methodName + "(");
        code.append(invokeInstruction.getArguments().stream()
                .map(arg -> types.getDescriptor(arg.getType(), currentMethod,classPath)).collect(Collectors.joining())).append(")");
        code.append(returnType).append(NL);

        limits.decrementStack(invokeInstruction.getArguments().size());

        if (!invokeInstruction.getReturnType().equals(VOID)) {
            limits.incrementStack(1);
            if (popping) {
                limits.decrementStack(1);
                popping = true;
            }
        }

        return code.toString();
    }

    private String generateOperand(Operand operand) {
        StringBuilder code = new StringBuilder();

        if (operand instanceof ArrayOperand arrayRef) {
            int arrayReg = currentMethod.getVarTable().get(arrayRef.getName()).getVirtualReg();
            String arrayLoad = types.getALoad(arrayReg);
            code.append(arrayLoad).append(NL);
            limits.incrementStack(1);

            var index = arrayRef.getIndexOperands().get(0);
            code.append(generators.apply(index));

            // NÃO adiciona `iaload` aqui. Só carrega array + índice.
            return code.toString();
        }



        String name = operand.getName();
        Type kind = operand.getType();

        if(kind instanceof BuiltinType builtinType){
            switch (builtinType.getKind()){
                case INT32, BOOLEAN: {
                    int reg = currentMethod.getVarTable().get(name).getVirtualReg();
                    code.append(types.getILoad(reg)).append(NL);
                    break;
                }
                case STRING: {
                    if(operand.getName().equals("this")){
                        limits.incrementStack(1);
                        return "aload_0" + NL;
                    }
                    int reg = currentMethod.getVarTable().get(name).getVirtualReg();
                    var aload = types.getALoad(reg);
                    code.append(aload).append(NL);

                    break;
                }
                default: throw new NotImplementedException(kind);
            }
        } else if(kind instanceof ClassType classType){
            switch (classType.getKind()) {
                case OBJECTREF, CLASS:{
                    if(operand.getName().equals("this")){
                        limits.incrementStack(1);
                        return "aload_0" + NL;
                    }
                    int reg = currentMethod.getVarTable().get(name).getVirtualReg();
                    var aload = types.getALoad(reg);
                    code.append(aload).append(NL);
                    break;
                }
                case THIS: {
                    code.append("aload_0" + NL);
                    break;
                }
                default: throw new NotImplementedException(kind);
            }
        } else if(kind instanceof ArrayType arrayType){
            if(operand.getName().equals("this")){
                limits.incrementStack(1);
                return "aload_0" + NL;
            }
            int reg = currentMethod.getVarTable().get(name).getVirtualReg();
            var aload = types.getALoad(reg);
            code.append(aload).append(NL);
        }

        limits.incrementStack(1);

        return code.toString();

    }

    private String generateBinaryOp(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();

        var left = binaryOp.getLeftOperand();
        var right = binaryOp.getRightOperand();
        var opType = binaryOp.getOperation().getOpType();

        code.append(generators.apply(left));

        boolean isZeroComp = types.isZeroLiteral(right) && types.isConditionalOp(opType);

        if(!isZeroComp){
            code.append(generators.apply(right));
        }

        String jasminInstr = types.resolveOperation(opType,isZeroComp);

        if(types.isConditionalOp(opType)){
            code.append(jasminInstr + types.emitBranchLabels(binaryOp, currentMethod));
        } else{
            code.append(jasminInstr + NL);
        }

        limits.decrementStack(1);

        return code.toString();
    }

    private String generateReturn(ReturnInstruction returnInst) {
        var code = new StringBuilder();

        Type retType = currentMethod.getReturnType();
        if (retType instanceof BuiltinType builtinType ) {
            if (builtinType.getKind() == BuiltinKind.VOID) {
                code.append("return").append(NL);
            } else if(builtinType.getKind() == BuiltinKind.INT32 || builtinType.getKind() == BuiltinKind.BOOLEAN){
                code.append(generators.apply(returnInst.getOperand().get()));
                limits.decrementStack(1);
                code.append("ireturn").append(NL);
            }
        } else {
            code.append(generators.apply(returnInst.getOperand().get()));
            limits.decrementStack(1);
            code.append("areturn").append(NL);
        }
        //System.out.println("METHOD GENERATED:\n" + code);
        return code.toString();
    }

    private String generateSingleOpCond(SingleOpCondInstruction singleOpCondInstruction) {
        StringBuilder code = new StringBuilder();

        var condCode = generators.apply(singleOpCondInstruction.getCondition());
        code.append(condCode);
        code.append("ifne " + singleOpCondInstruction.getLabel() + NL);
        limits.decrementStack(1);

        return code.toString();
    }

    private String generateOpCond(OpCondInstruction opCondInstruction) {
        StringBuilder code = new StringBuilder();

        var condCode = generators.apply(opCondInstruction.getCondition());
        code.append(condCode);
        code.append("ifne " + opCondInstruction.getLabel() + NL);
        limits.decrementStack(1);

        return code.toString();
    }

    private String generateUnaryOp(UnaryOpInstruction unaryOpInstruction) {
        StringBuilder code = new StringBuilder();

        var operand  = unaryOpInstruction.getOperand();
        code.append(generators.apply(operand));

        var op = unaryOpInstruction.getOperation().getOpType();

        if(op == OperationType.NOTB){
            String labelCode = types.emitBranchLabels(unaryOpInstruction, currentMethod);
            code.append("ifeq " + labelCode + NL);
            limits.decrementStack(1);

        }

        return code.toString();
    }

    private String generateGoto(GotoInstruction gotoInstruction) {
        StringBuilder code = new StringBuilder();

        code.append("goto ").append(gotoInstruction.getLabel()).append(NL);

        return code.toString();
    }

}