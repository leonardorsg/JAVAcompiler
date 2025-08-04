package pt.up.fe.comp.cp2;

import org.junit.Test;
import org.specs.comp.ollir.ArrayOperand;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OperationType;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.type.BuiltinKind;
import pt.up.fe.comp.CpUtils;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsIo;

import java.lang.annotation.ElementType;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.stream.Collectors;

import static org.hamcrest.CoreMatchers.hasItem;
import static org.junit.Assert.*;

public class OllirTest {
    private static final String BASE_PATH = "pt/up/fe/comp/cp2/ollir/";

    static OllirResult getOllirResult(String filename) {
        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), Collections.emptyMap(), false);
    }

    public void compileBasic(ClassUnit classUnit) {
        // Test name of the class and super
        assertEquals("Class name not what was expected", "CompileBasic", classUnit.getClassName());
        assertEquals("Super class name not what was expected", "Quicksort", classUnit.getSuperClass());

        // Test method 1
        Method method1 = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals("method1"))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method1", method1);

        var retInst1 = method1.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method1", retInst1.isPresent());

        // Test method 2
        Method method2 = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals("method2"))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method2'", method2);

        var retInst2 = method2.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method2", retInst2.isPresent());
    }

    public void compileBasicWithFields(OllirResult ollirResult) {

        ClassUnit classUnit = ollirResult.getOllirClass();

        // Test name of the class and super
        assertEquals("Class name not what was expected", "CompileBasic", classUnit.getClassName());
        assertEquals("Super class name not what was expected", "Quicksort", classUnit.getSuperClass());

        // Test fields
        assertEquals("Class should have two fields", 2, classUnit.getNumFields());
        var fieldNames = new HashSet<>(Arrays.asList("intField", "boolField"));
        assertThat(fieldNames, hasItem(classUnit.getField(0).getFieldName()));
        assertThat(fieldNames, hasItem(classUnit.getField(1).getFieldName()));

        // Test method 1
        Method method1 = CpUtils.getMethod(ollirResult, "method1");
        assertNotNull("Could not find method1", method1);

        var method1GetField = CpUtils.getInstructions(GetFieldInstruction.class, method1);
        assertTrue("Expected 1 getfield instruction in method1, found " + method1GetField.size(), method1GetField.size() == 1);


        // Test method 2
        var method2 = CpUtils.getMethod(ollirResult, "method2");
        assertNotNull("Could not find method2'", method2);

        var method2GetField = CpUtils.getInstructions(GetFieldInstruction.class, method2);
        assertTrue("Expected 0 getfield instruction in method2, found " + method2GetField.size(), method2GetField.isEmpty());

        var method2PutField = CpUtils.getInstructions(PutFieldInstruction.class, method2);
        assertTrue("Expected 0 putfield instruction in method2, found " + method2PutField.size(), method2PutField.isEmpty());

        // Test method 3
        var method3 = CpUtils.getMethod(ollirResult, "method3");
        assertNotNull("Could not find method3'", method3);

        var method3PutField = CpUtils.getInstructions(PutFieldInstruction.class, method3);
        assertTrue("Expected 1 putfield instruction in method3, found " + method3PutField.size(), method3PutField.size() == 1);
    }

    public void compileArithmetic(ClassUnit classUnit) {
        // Test name of the class
        assertEquals("Class name not what was expected", "CompileArithmetic", classUnit.getClassName());

        // Test foo
        var methodName = "foo";
        Method methodFoo = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals(methodName))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method " + methodName, methodFoo);

        var binOpInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof AssignInstruction)
                .map(instr -> (AssignInstruction) instr)
                .filter(assign -> assign.getRhs() instanceof BinaryOpInstruction)
                .findFirst();

        assertTrue("Could not find a binary op instruction in method " + methodName, binOpInst.isPresent());

        var retInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method " + methodName, retInst.isPresent());
    }

    public void compileMethodInvocation(ClassUnit classUnit) {
        // Test name of the class
        assertEquals("Class name not what was expected", "CompileMethodInvocation", classUnit.getClassName());

        // Test foo
        var methodName = "foo";
        Method methodFoo = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals(methodName))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method " + methodName, methodFoo);

        var callInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof CallInstruction)
                .map(CallInstruction.class::cast)
                .findFirst();
        assertTrue("Could not find a call instruction in method " + methodName, callInst.isPresent());

        assertEquals("Invocation type not what was expected", InvokeStaticInstruction.class,
                callInst.get().getClass());
    }

    public void compileAssignment(ClassUnit classUnit) {
        // Test name of the class
        assertEquals("Class name not what was expected", "CompileAssignment", classUnit.getClassName());

        // Test foo
        var methodName = "foo";
        Method methodFoo = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals(methodName))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method " + methodName, methodFoo);

        var assignInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof AssignInstruction)
                .map(AssignInstruction.class::cast)
                .findFirst();
        assertTrue("Could not find an assign instruction in method " + methodName, assignInst.isPresent());

        assertEquals("Assignment does not have the expected type", BuiltinKind.INT32, CpUtils.toBuiltinKind(assignInst.get().getTypeOfAssign()));
    }

    @Test
    public void importAssume() {
        var result = getOllirResult("ImportAssumeType.jmm");
        System.out.println(result.getOllirCode());
    }


    @Test
    public void basicClass() {
        var result = getOllirResult("basic/BasicClass.jmm");

        compileBasic(result.getOllirClass());
    }

    @Test
    public void basicClassWithFields() {
        var result = getOllirResult("basic/BasicClassWithFields.jmm");
        System.out.println(result.getOllirCode());

        compileBasicWithFields(result);
    }

    @Test
    public void basicAssignment() {
        var result = getOllirResult("basic/BasicAssignment.jmm");

        compileAssignment(result.getOllirClass());
    }

    @Test
    public void basicMethodInvocation() {
        var result = getOllirResult("basic/BasicMethodInvocation.jmm");

        compileMethodInvocation(result.getOllirClass());
    }

    @Test
    public void testImportArrayAssignment() {
        var result = getOllirResult("imports/ImportArrayAssignment.jmm");
        System.out.println("OLLIR for ImportArrayAssignment:");
        System.out.println(result.getOllirCode());

        var method = CpUtils.getMethod(result, "main");

        String ollirCode = result.getOllirCode();
        assertTrue("Import class name 'X' should appear correctly in OLLIR",
                ollirCode.contains("X"));

        var callInstructions = CpUtils.getInstructions(CallInstruction.class, method);
        boolean hasInvokeVirtual = callInstructions.stream()
                .anyMatch(call -> call instanceof InvokeVirtualInstruction);
        assertTrue("Should use invokevirtual for instance method call x.foo()", hasInvokeVirtual);

        var assigns = CpUtils.assertInstExists(AssignInstruction.class, method, result);
        var arrayStores = assigns.stream()
                .filter(assign -> assign.getDest() instanceof ArrayOperand)
                .count();
        assertTrue("Should have array store operation for a[2] = x.foo()", arrayStores > 0);
    }

    @Test
    public void testImportMethodCall() {
        var result = getOllirResult("imports/ImportMethodCall.jmm");
        System.out.println("OLLIR for ImportMethodCall:");
        System.out.println(result.getOllirCode());

        var method = CpUtils.getMethod(result, "main");

        String ollirCode = result.getOllirCode();
        assertTrue("Import class name 'X' should appear correctly in OLLIR",
                ollirCode.contains("X"));

        var callInstructions = CpUtils.getInstructions(CallInstruction.class, method);
        boolean hasInvokeVirtual = callInstructions.stream()
                .anyMatch(call -> call instanceof InvokeVirtualInstruction);
        assertTrue("Should use invokevirtual for instance method call x.foo()", hasInvokeVirtual);
    }

    @Test
    public void testStaticMethodCall() {
        var result = getOllirResult("imports/StaticMethodCall.jmm");
        System.out.println("OLLIR for StaticMethodCall:");
        System.out.println(result.getOllirCode());

        var method = CpUtils.getMethod(result, "main");

        var callInstructions = CpUtils.getInstructions(CallInstruction.class, method);
        boolean hasInvokeStatic = callInstructions.stream()
                .anyMatch(call -> call instanceof InvokeStaticInstruction);
        assertTrue("Should use invokestatic for static method call X.staticMethod()", hasInvokeStatic);

        boolean hasInvokeVirtual = callInstructions.stream()
                .anyMatch(call -> call instanceof InvokeVirtualInstruction);
        assertFalse("Should NOT use invokevirtual for static method call", hasInvokeVirtual);
    }

    @Test
    public void testThisMethodCall() {
        var result = getOllirResult("imports/ThisMethodCall.jmm");
        System.out.println("OLLIR for ThisMethodCall:");
        System.out.println(result.getOllirCode());

        var method = CpUtils.getMethod(result, "test");

        var callInstructions = CpUtils.getInstructions(CallInstruction.class, method);
        boolean hasInvokeVirtual = callInstructions.stream()
                .anyMatch(call -> call instanceof InvokeVirtualInstruction);
        assertTrue("Should use invokevirtual for method call using 'this.foo()'", hasInvokeVirtual);

        boolean hasInvokeStatic = callInstructions.stream()
                .anyMatch(call -> call instanceof InvokeStaticInstruction);
        assertFalse("Should NOT use invokestatic for method call using 'this'", hasInvokeStatic);
    }

    @Test
    public void testMixedMethodCalls() {
        var result = getOllirResult("imports/MixedMethodCalls.jmm");
        System.out.println("OLLIR for MixedMethodCalls:");
        System.out.println(result.getOllirCode());

        var method = CpUtils.getMethod(result, "test");

        var callInstructions = CpUtils.getInstructions(CallInstruction.class, method);

        boolean hasInvokeStatic = callInstructions.stream()
                .anyMatch(call -> call instanceof InvokeStaticInstruction);
        assertTrue("Should use invokestatic for static method call X.staticMethod()", hasInvokeStatic);

        long invokeVirtualCount = callInstructions.stream()
                .filter(call -> call instanceof InvokeVirtualInstruction)
                .count();
        assertTrue("Should have at least 2 invokevirtual calls (x.foo() and this.instanceMethod())",
                invokeVirtualCount >= 2);

        assertTrue("Should have both invokestatic and invokevirtual in mixed calls",
                hasInvokeStatic && invokeVirtualCount > 0);
    }

    @Test
    public void testImportNaming() {
        var result = getOllirResult("imports/ImportNaming.jmm");
        System.out.println("OLLIR for ImportNaming:");
        System.out.println(result.getOllirCode());

        var method = CpUtils.getMethod(result, "main");
        String ollirCode = result.getOllirCode();

        assertTrue("Import class name 'MyUtil' should appear correctly in OLLIR",
                ollirCode.contains("MyUtil"));
        assertTrue("Import class name 'AnotherClass' should appear correctly in OLLIR",
                ollirCode.contains("AnotherClass"));

        var callInstructions = CpUtils.getInstructions(CallInstruction.class, method);

        boolean hasInvokeStatic = callInstructions.stream()
                .anyMatch(call -> call instanceof InvokeStaticInstruction);
        assertTrue("Should use invokestatic for static method call MyUtil.staticHelper()", hasInvokeStatic);

        boolean hasInvokeVirtual = callInstructions.stream()
                .anyMatch(call -> call instanceof InvokeVirtualInstruction);
        assertTrue("Should use invokevirtual for instance method calls", hasInvokeVirtual);
    }

    @Test
    public void basicMethodDeclarationArray() {
        var result = getOllirResult("basic/BasicMethodsArray.jmm");

        var method = CpUtils.getMethod(result, "func4");

        CpUtils.assertEquals("Method return type", "int[]", CpUtils.toString(method.getReturnType()), result);
    }

    @Test
    public void arithmeticSimpleAdd() {
        var ollirResult = getOllirResult("arithmetic/Arithmetic_add.jmm");

        compileArithmetic(ollirResult.getOllirClass());
    }

    @Test
    public void arithmeticSimpleAnd() {
        var ollirResult = getOllirResult("arithmetic/Arithmetic_and.jmm");
        var method = CpUtils.getMethod(ollirResult, "main");
        var numBranches = CpUtils.getInstructions(CondBranchInstruction.class, method).size();

        System.out.println("---------------------- OLLIR ----------------------");
        System.out.println(ollirResult.getOllirCode());
        System.out.println("---------------------- OLLIR ----------------------");


        CpUtils.assertTrue("Expected at least 2 branches, found " + numBranches, numBranches >= 2, ollirResult);
    }

    @Test
    public void arithmeticSimpleLess() {
        var ollirResult = getOllirResult("arithmetic/Arithmetic_less.jmm");

        var method = CpUtils.getMethod(ollirResult, "main");

        CpUtils.assertHasOperation(OperationType.LTH, method, ollirResult);

    }

    @Test
    public void controlFlowIfSimpleSingleGoTo() {

        var result = getOllirResult("control_flow/SimpleIfElseStat.jmm");

        var method = CpUtils.getMethod(result, "func");

        var branches = CpUtils.assertInstExists(CondBranchInstruction.class, method, result);
        CpUtils.assertEquals("Number of branches", 1, branches.size(), result);

        var gotos = CpUtils.assertInstExists(GotoInstruction.class, method, result);
        CpUtils.assertTrue("Has at least 1 goto", gotos.size() >= 1, result);
    }

    @Test
    public void controlFlowIfSwitch() {

        var result = getOllirResult("control_flow/SwitchStat.jmm");

        var method = CpUtils.getMethod(result, "func");

        var branches = CpUtils.assertInstExists(CondBranchInstruction.class, method, result);
        CpUtils.assertEquals("Number of branches", 6, branches.size(), result);

        var gotos = CpUtils.assertInstExists(GotoInstruction.class, method, result);
        CpUtils.assertTrue("Has at least 6 gotos", gotos.size() >= 6, result);
    }

    @Test
    public void controlFlowWhileSimple() {

        var result = getOllirResult("control_flow/SimpleWhileStat.jmm");

        var method = CpUtils.getMethod(result, "func");

        var branches = CpUtils.assertInstExists(CondBranchInstruction.class, method, result);

        CpUtils.assertTrue("Number of branches between 1 and 2", branches.size() > 0 && branches.size() < 3, result);
    }


    @Test
    public void arraysInitArray() {
        var result = getOllirResult("arrays/ArrayInit.jmm");

        var method = CpUtils.getMethod(result, "main");

        var calls = CpUtils.assertInstExists(CallInstruction.class, method, result);

        CpUtils.assertEquals("Number of calls", 3, calls.size(), result);

        // Get new
        var newCalls = calls.stream().filter(call -> call instanceof NewInstruction)
                .collect(Collectors.toList());

        CpUtils.assertEquals("Number of 'new' calls", 1, newCalls.size(), result);

        // Get length
        var lengthCalls = calls.stream().filter(call -> call instanceof ArrayLengthInstruction)
                .collect(Collectors.toList());

        CpUtils.assertEquals("Number of 'arraylenght' calls", 1, lengthCalls.size(), result);
    }

    /*checks if the access to the elements of array is correct*/
    @Test
    public void arraysAccessArray() {
        var result = getOllirResult("arrays/ArrayAccess.jmm");
        System.out.println(result.getOllirCode());

        var method = CpUtils.getMethod(result, "foo");

        var assigns = CpUtils.assertInstExists(AssignInstruction.class, method, result);
        var numArrayStores = assigns.stream().filter(assign -> assign.getDest() instanceof ArrayOperand).count();
        CpUtils.assertEquals("Number of array stores", 5, numArrayStores, result);

        var numArrayReads = assigns.stream()
                .flatMap(assign -> CpUtils.getElements(assign.getRhs()).stream())
                .filter(element -> element instanceof ArrayOperand).count();
        CpUtils.assertEquals("Number of array reads", 5, numArrayReads, result);


    }

    @Test
    public void testFieldArrayAccess() {
        var result = getOllirResult("arrays/FieldArrayAccess.jmm");
        System.out.println(result.getOllirCode());

        var method = CpUtils.getMethod(result, "accessField");

        // Confirma que está a usar getfield para data
        boolean usesGetfield = result.getOllirCode().contains("getfield(this, data.array.i32)");
        assertTrue("Should use getfield for array field 'data'", usesGetfield);

        // Confirma leitura do array
        var assigns = CpUtils.assertInstExists(AssignInstruction.class, method, result);
        long reads = assigns.stream()
                .flatMap(assign -> CpUtils.getElements(assign.getRhs()).stream())
                .filter(e -> e instanceof ArrayOperand).count();
        assertEquals("Should read from array field", 1, reads);
    }

    @Test
    public void testMethodReturnsArray() {
        var result = getOllirResult("arrays/ArrayReturn.jmm");
        System.out.println(result.getOllirCode());

        var method = CpUtils.getMethod(result, "build");

        // Confirma que o tipo de retorno é .array.i32
        System.out.println("Return type: " + method.getReturnType());

        // Confirma que há um return
        var returnInst = CpUtils.assertInstExists(ReturnInstruction.class, method, result);
        assertEquals("There should be one return instruction", 1, returnInst.size());
    }


    /*checks multiple expressions as indexes to access the elements of an array*/
    @Test
    public void arraysLoadComplexArrayAccess() {
        // Just parse
        var result = getOllirResult("arrays/ComplexArrayAccess.jmm");

        System.out.println("---------------------- OLLIR ----------------------");
        System.out.println(result.getOllirCode());
        System.out.println("---------------------- OLLIR ----------------------");

        var method = CpUtils.getMethod(result, "main");

        var assigns = CpUtils.assertInstExists(AssignInstruction.class, method, result);
        var numArrayStores = assigns.stream().filter(assign -> assign.getDest() instanceof ArrayOperand).count();
        CpUtils.assertEquals("Number of array stores", 5, numArrayStores, result);

        var numArrayReads = assigns.stream()
                .flatMap(assign -> CpUtils.getElements(assign.getRhs()).stream())
                .filter(element -> element instanceof ArrayOperand).count();
        CpUtils.assertEquals("Number of array reads", 6, numArrayReads, result);
    }

}
