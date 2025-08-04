/**
 * Copyright 2022 SPeCS.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License. under the License.
 */

package pt.up.fe.comp.cp3;

import org.junit.Test;
import pt.up.fe.comp.CpUtils;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.comp.jmm.jasmin.JasminResult;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.SpecsIo;
import pt.up.fe.specs.util.SpecsStrings;
import utils.ProjectTestUtils;

import java.util.Collections;

import static org.junit.Assert.*;

public class JasminTest {


    static JasminResult getJasminResult(String filename) {

        var resource = "pt/up/fe/comp/cp3/jasmin/" + filename;

        SpecsCheck.checkArgument(resource.endsWith(".ollir"), () -> "Expected resource to end with .ollir: " + resource);


        var ollirResult = new OllirResult(SpecsIo.getResource(resource), Collections.emptyMap());

        var result = TestUtils.backend(ollirResult);

        return result;

    }

    public static void testOllirToJasmin(String resource, String expectedOutput) {
        SpecsCheck.checkArgument(resource.endsWith(".ollir"), () -> "Expected resource to end with .ollir: " + resource);

        var ollirResult = new OllirResult(SpecsIo.getResource(resource), Collections.emptyMap());

        var result = TestUtils.backend(ollirResult);

        ProjectTestUtils.runJasmin(result, null);
    }

    public static void testOllirToJasmin(String resource) {
        testOllirToJasmin(resource, null);
    }


    private static final String JASMIN_METHOD_REGEX_PREFIX = "\\.method\\s+((public|private)\\s+)?(\\w+)\\(\\)";


    @Test
    /** PASSA */
    public void ollirToJasminBasic() {
        testOllirToJasmin("pt/up/fe/comp/cp3/jasmin/basic/OllirToJasminBasic.ollir");
    }


    /** PASSA */
    @Test
    public void ollirToJasminArithmetics() {
        testOllirToJasmin("pt/up/fe/comp/cp3/jasmin/arithmetic/OllirToJasminArithmetics.ollir");
    }
    /** PASSA */
    @Test
    public void ollirToJasminInvoke() {
        testOllirToJasmin("pt/up/fe/comp/cp3/jasmin/calls/OllirToJasminInvoke.ollir");
    }
    /** PASSA */
    @Test
    public void ollirToJasminFields() {
        testOllirToJasmin("pt/up/fe/comp/cp3/jasmin/basic/OllirToJasminFields.ollir");
    }
    /** PASSA */
    /*checks if method declaration is correct (array)*/
    @Test
    public void section1_Basic_Method_Declaration_Array() {
        JasminResult jasminResult = getJasminResult("basic/BasicMethodsArray.ollir");
        CpUtils.matches(jasminResult, JASMIN_METHOD_REGEX_PREFIX + "\\[I");
    }

    /** PASSA */
    /*checks if the index for loading a argument is correct (should be 1) */
    @Test
    public void section2_Arithmetic_BytecodeIndex_IloadArg() {
        var jasminResult = getJasminResult("arithmetic/ByteCodeIndexes1.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);
        System.out.println("JASMIN RESULT");
        System.out.println(jasminResult.getJasminCode());

        int iloadIndex = CpUtils.getBytecodeIndex("iload", methodCode);
        assertEquals(1, iloadIndex);
    }

    /** PASSA */
    /*checks if the index for storing a var is correct (should be > 1) */
    @Test
    public void section2_Arithmetic_BytecodeIndex_IstoreVar() {
        var jasminResult = getJasminResult("arithmetic/ByteCodeIndexes2.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);

        int istoreIndex = CpUtils.getBytecodeIndex("istore", methodCode);
        assertTrue("Expected index to be greater than one, is " + istoreIndex, istoreIndex > 1);
    }

    /** PASSA */
    @Test
    public void section2_Arithmetic_Simple_and() {
        CpUtils.runJasmin(getJasminResult("arithmetic/Arithmetic_and.ollir"), "0");
    }

    /** PASSA */
    @Test
    public void section2_Arithmetic_Simple_less() {
        CpUtils.runJasmin(getJasminResult("arithmetic/Arithmetic_less.ollir"), "1");
    }

    /** PASSA */
    /*checks if an addition is correct (more than 2 values)*/
    @Test
    public void section3_ControlFlow_If_Simple() {
        CpUtils.runJasmin(getJasminResult("control_flow/SimpleIfElseStat.ollir"), "Result: 5\nResult: 8");
    }

    /** PASSA */
    /*checks if an addition is correct (more than 2 values)*/
    @Test
    public void section3_ControlFlow_Inverted() {
        CpUtils.runJasmin(getJasminResult("control_flow/SimpleControlFlow.ollir"), "Result: 3");
    }

    /** PASSA */
    /*checks OLLIR code that uses >= for an inverted condition */
    @Test
    public void section3_ControlFlow_If_Not_Simple() {
        CpUtils.runJasmin(getJasminResult("control_flow/SimpleIfElseNot.ollir"), "10\n200");
    }

    /** PASSA */
    /*checks if the code of a simple WHILE statement is well executed */
    @Test
    public void section3_ControlFlow_While_Simple() {
        CpUtils.runJasmin(getJasminResult("control_flow/SimpleWhileStat.ollir"), "Result: 0\nResult: 1\nResult: 2");
    }

    /*checks if the code of a more complex IF ELSE statement (similar a switch statement) is well executed */
    @Test
    public void section3_ControlFlow_Mixed_Switch() {
        CpUtils.runJasmin(getJasminResult("control_flow/SwitchStat.ollir"),
                "Result: 1\nResult: 2\nResult: 3\nResult: 4\nResult: 5\nResult: 6\nResult: 7");
    }

    /** PASSA */
    /*checks if the code of a more complex IF ELSE statement (similar a switch statement) is well executed */
    @Test
    public void section3_ControlFlow_Mixed_Nested() {
        CpUtils.runJasmin(getJasminResult("control_flow/IfWhileNested.ollir"), "Result: 1\nResult: 2\nResult: 1");
    }

    /** PASSA */
    /*checks if the code of a call to a function with multiple arguments (using boolean expressions in the call) is
    well executed*/
    @Test
    public void section4_Calls_Misc_ConditionArgs() {
        CpUtils.runJasmin(getJasminResult("calls/ConditionArgsFuncCall.ollir"), "Result: 10");

    }

    /** PASSA */
    /*checks if an array is correctly initialized*/
    @Test
    public void section5_Arrays_Init_Array() {
        CpUtils.runJasmin(getJasminResult("arrays/ArrayInit.ollir"), "Result: 5");

    }

    /** PASSA */
    /*checks if the access to the elements of array is correct*/
    @Test
    public void section5_Arrays_Store_Array() {
        CpUtils.runJasmin(getJasminResult("arrays/ArrayAccess.ollir"),
                "Result: 1\nResult: 2\nResult: 3\nResult: 4\nResult: 5");

    }

    /** PASSA */
    /*checks multiple expressions as indexes to access the elements of an array*/
    @Test
    public void section5_Arrays_Load_ComplexArrayAccess() {
        CpUtils.runJasmin(getJasminResult("arrays/ComplexArrayAccess.ollir"),
                "Result: 1\nResult: 2\nResult: 3\nResult: 4\nResult: 5");

    }

    /** PASSA */
    /*checks if array has correct signature ?*/
    @Test
    public void section5_Arrays_Signature_ArrayAsArg() {
        var jasminResult = getJasminResult("arrays/ArrayAsArgCode.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);

        CpUtils.matches(methodCode, "invokevirtual\\s+ArrayAsArg(/|\\.)(\\w+)\\(\\[I\\)I");
    }

    /** PASSA */
    /*checks if array is being passed correctly as an argument to a function*/
    @Test
    public void section5_Arrays_As_Arg_Simple() {
        CpUtils.runJasmin(getJasminResult("arrays/ArrayAsArg.ollir"), "Result: 2");
    }

    /** PASSA */
    /*checks if array is being passed correctly as an argument to a function (index of aload > 1)*/
    @Test
    public void section5_Arrays_As_Arg_Aload() {
        var jasminResult = getJasminResult("arrays/ArrayAsArgCode.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);

        int aloadIndex = CpUtils.getBytecodeIndex("aload", methodCode);
        assertTrue("Expected aload index to be greater than 1, is " + aloadIndex + ":\n" + methodCode, aloadIndex > 1);
    }

    /** PASSA */
    /*checks if the .limits locals is not a const 99 value */
    @Test
    public void section6_Limits_Locals_Not_99() {
        var jasminResult = getJasminResult("limits/LocalLimits.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);
        var numLocals = Integer.parseInt(SpecsStrings.getRegexGroup(methodCode, CpUtils.getLimitLocalsRegex(), 1));
        assertTrue("limit locals should be less than 99:\n" + methodCode, numLocals >= 0 && numLocals < 99);

        // Make sure the code compiles
        jasminResult.compile();
    }

    /** PASSA */
    /*checks if the .limits locals is the expected value (with a tolerance of 2) */
    @Test
    public void section6_Limits_Locals_Simple() {

        var jasminResult = getJasminResult("limits/LocalLimits.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);
        var numLocals = Integer.parseInt(SpecsStrings.getRegexGroup(methodCode, CpUtils.getLimitLocalsRegex(), 1));

        // Find store or load with numLocals - 1
        var regex = CpUtils.getLocalsRegex(numLocals);
        CpUtils.matches(methodCode, regex);

        // Makes sure the code compiles
        jasminResult.compile();
    }

    /** PASSA */
    /*checks if the .limits stack is not a const 99 value */
    @Test
    public void section6_Limits_Stack_Not_99() {
        var jasminResult = getJasminResult("limits/LocalLimits.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);
        var numStack = Integer.parseInt(SpecsStrings.getRegexGroup(methodCode, CpUtils.getLimitStackRegex(), 1));
        assertTrue("limit stack should be less than 99:\n" + methodCode, numStack >= 0 && numStack < 99);

        // Make sure the code compiles
        jasminResult.compile();
    }

    /** PASSA */
    /*checks if the .limits stack is the expected value (with a tolerance of 2) */
    @Test
    public void section6_Limits_Stack_Simple() {

        var jasminResult = getJasminResult("limits/LocalLimits.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);
        var numStack = Integer.parseInt(SpecsStrings.getRegexGroup(methodCode, CpUtils.getLimitStackRegex(), 1));

        int expectedLimit = 3;
        int errorMargin = 2;
        int upperLimit = expectedLimit + errorMargin;

        assertTrue(
                "limit stack should be = " + expectedLimit + " (accepted if <= " + upperLimit
                        + "), but is " + numStack + ":\n" + methodCode,
                numStack <= upperLimit && numStack >= expectedLimit);

        // Make sure the code compiles
        jasminResult.compile();
    }

    /** PASSA */
    @Test
    public void section6_Limits_StackAndLocals_ArrayAccess() {
        var jasminResult = getJasminResult("arrays/ArrayAccess.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);

        // Verifica se .limit locals não é 99
        int locals = Integer.parseInt(SpecsStrings.getRegexGroup(methodCode, CpUtils.getLimitLocalsRegex(), 1));
        assertTrue("limit locals deve ser < 99:\n" + methodCode, locals >= 0 && locals < 99);

        // Verifica se .limit stack não é 99
        int stack = Integer.parseInt(SpecsStrings.getRegexGroup(methodCode, CpUtils.getLimitStackRegex(), 1));
        assertTrue("limit stack deve ser < 99:\n" + methodCode, stack >= 0 && stack < 99);

        jasminResult.compile();
    }


    /** NOVO */
    /* Verifies if a simple increment is optimized to iinc */
    @Test
    public void section7_Arithmetic_Increment_IincUsed() {
        var jasminResult = getJasminResult("arithmetic/IincOptimization.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);

        assertTrue("Expected iinc to be used:\n" + methodCode, methodCode.contains("iinc"));
    }

    /** NOVO */
    /* Checks if iflt is used instead of full compare for x < 0 */
    @Test
    public void section7_ControlFlow_IfLt_Optimized() {
        var jasminResult = getJasminResult("control_flow/IfLtOptimization.ollir");
        var methodCode = CpUtils.getJasminMethod(jasminResult);

        assertTrue("Expected iflt optimization (x < 0):\n" + methodCode, methodCode.contains("iflt"));
    }

    @Test
    public void testVarargs() {
        var jasminResult = getJasminResult("extra/Varargs.ollir");
        CpUtils.runJasmin(jasminResult, "Result: 35"); // output esperado, por exemplo
    }
    /** NOVO */
    /* Checks if varargs (int... nums) are compiled to array.i32 and invoked properly */
    @Test
    public void testVarargsInvocation() {
        var jasminResult = getJasminResult("extra/VarargsCall.ollir");

        var jasminCode = jasminResult.getJasminCode();
        System.out.println(jasminCode);

        // Verifica se há chamada para sum com argumento do tipo array de inteiros
        assertTrue("Expected method invocation with int array:\n" + jasminCode,
                jasminCode.contains("invokestatic VarargsExample/sum([I)I"));

        // Confirma que o código compila
        jasminResult.compile();
    }

    @Test
    public void testVarargsEmptyArray() {
        var jasminResult = getJasminResult("extra/VarargsZero.ollir");
        var code = jasminResult.getJasminCode();

        // Verifica que o método ainda recebe um [I
        assertTrue(code.contains("sum([I)I"));

        // Verifica que o array é criado com tamanho 0
        assertTrue(code.contains("iconst_0"));
        assertTrue(code.contains("newarray int"));

        // Verifica que arraylength é usado
        assertTrue(code.contains("arraylength"));

        jasminResult.compile();
    }

    @Test
    public void testVarargsSingleArg() {
        var jasminResult = getJasminResult("extra/VarargsSingle.ollir");
        var code = jasminResult.getJasminCode();

        System.out.println(code);

        assertTrue("Should use invokestatic with int array", code.contains("invokestatic VarargsExample/sum([I)I"));
        assertTrue("Should create array of size 1", code.contains("iconst_1") && code.contains("newarray int"));

        jasminResult.compile(); // Confirma compilação sem erros
    }


    @Test
    public void testVarargsTwoArgs() {
        var jasminResult = getJasminResult("extra/VarargsTwoArgs.ollir");
        var output = jasminResult.run();

        assertEquals("2", output.trim());

    }

}
