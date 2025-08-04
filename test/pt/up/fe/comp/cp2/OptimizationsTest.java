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

package pt.up.fe.comp.cp2;

import org.junit.Test;
import pt.up.fe.comp.CpUtils;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.ConfigOptions;
import pt.up.fe.specs.util.SpecsIo;

import java.util.*;

public class OptimizationsTest {
    private static final String BASE_PATH = "pt/up/fe/comp/cp2/optimizations/";

    static OllirResult getOllirResult(String filename) {
        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), Collections.emptyMap(), false);
    }

    static OllirResult getOllirResultOpt(String filename) {
        Map<String, String> config = new HashMap<>();
        config.put(ConfigOptions.getOptimize(), "true");

        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), config, true);
    }

    static OllirResult getOllirResultRegalloc(String filename, int maxRegs) {
        Map<String, String> config = new HashMap<>();
        config.put(ConfigOptions.getRegister(), Integer.toString(maxRegs));


        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), config, true);
    }

    @Test
    public void regAllocSimple() {

        String filename = "reg_alloc/regalloc_no_change.jmm";
        int expectedTotalReg = 4;
        int configMaxRegs = 2;

        OllirResult optimized = getOllirResultRegalloc(filename, configMaxRegs);

        int actualNumReg = CpUtils.countRegisters(CpUtils.getMethod(optimized, "soManyRegisters"));

        CpUtils.assertTrue("Expected number of locals in 'soManyRegisters' to be equal to " + expectedTotalReg + ", is " + actualNumReg,
                actualNumReg == expectedTotalReg,
                optimized);


        var varTable = CpUtils.getMethod(optimized, "soManyRegisters").getVarTable();
        var aReg = varTable.get("a").getVirtualReg();
        CpUtils.assertNotEquals("Expected registers of variables 'a' and 'b' to be different", aReg, varTable.get("b").getVirtualReg(), optimized);
    }

    @Test
    public void constPropInIfElse() {
        // foo() returns either 10 or 20 depending on a constant boolean
        String filename = "const_prop_fold/PropIfElse.jmm";

        var original  = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);

        CpUtils.assertNotEquals("Expected code to change with -o flag\n\nOriginal:\n"
                        + original.getOllirCode(),
                original.getOllirCode(), optimized.getOllirCode(), optimized);

        var method = CpUtils.getMethod(optimized, "foo");

        CpUtils.assertLiteralReturn("10", method, optimized);
        CpUtils.assertLiteralCount("20", method, optimized, 0);
    }



    @Test
    public void constPropIterativeSequence() {

        String filename = "const_prop_fold/PropIterativeSequence.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);

        CpUtils.assertNotEquals("Expected code to change with -o flag\n\nOriginal:\n"
                        + original.getOllirCode(),
                original.getOllirCode(), optimized.getOllirCode(), optimized);

        var method = CpUtils.getMethod(optimized, "compute");

        // Should find the final folded constants
        CpUtils.assertFindLiteral("20", method, optimized); // b should be 20
        CpUtils.assertFindLiteral("40", method, optimized); // c should be 40

    }

    @Test
    public void constPropIterativeChain() {

        String filename = "const_prop_fold/PropIterativeChain.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);

        CpUtils.assertNotEquals("Expected code to change with -o flag\n\nOriginal:\n"
                        + original.getOllirCode(),
                original.getOllirCode(), optimized.getOllirCode(), optimized);

        var method = CpUtils.getMethod(optimized, "compute");

        // Check for the final computed constants
        CpUtils.assertFindLiteral("10", method, optimized); // y = 10
        CpUtils.assertFindLiteral("13", method, optimized); // z = 13
        CpUtils.assertFindLiteral("12", method, optimized); // w = 12
    }

    @Test
    public void constPropIterativeWithReturn() {

        String filename = "const_prop_fold/PropIterativeReturn.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);

        CpUtils.assertNotEquals("Expected code to change with -o flag\n\nOriginal:\n"
                        + original.getOllirCode(),
                original.getOllirCode(), optimized.getOllirCode(), optimized);

        var method = CpUtils.getMethod(optimized, "compute");

        // The final return should be the fully computed constant
        CpUtils.assertLiteralReturn("20", method, optimized);

        // Should still have intermediate literals for assignments
        CpUtils.assertFindLiteral("10", method, optimized); // b = 10
    }

    @Test
    public void constPropIterativePartial() {

        String filename = "const_prop_fold/PropIterativePartial.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);

        CpUtils.assertNotEquals("Expected code to change with -o flag\n\nOriginal:\n"
                        + original.getOllirCode(),
                original.getOllirCode(), optimized.getOllirCode(), optimized);

        var method = CpUtils.getMethod(optimized, "compute");

        // Should still have the constant 10 for variable a
        CpUtils.assertFindLiteral("10", method, optimized);
        // Should still have the constant 5 being added to c
        CpUtils.assertFindLiteral("5", method, optimized);
        // But b and c cannot be fully constant-folded due to the parameter dependency
    }

    @Test
    public void constPropIterativeWithBranches() {

        String filename = "const_prop_fold/PropIterativeBranches.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);

        CpUtils.assertNotEquals("Expected code to change with -o flag\n\nOriginal:\n"
                        + original.getOllirCode(),
                original.getOllirCode(), optimized.getOllirCode(), optimized);

        var method = CpUtils.getMethod(optimized, "compute");


        CpUtils.assertFindLiteral("15", method, optimized); // First constant propagated
        CpUtils.assertFindLiteral("25", method, optimized); // Second constant propagated
    }

    @Test
    public void constFoldIterativeArithmetic() {

        String filename = "const_prop_fold/FoldIterativeArithmetic.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);

        CpUtils.assertTrue("Expected code to change with -o flag\n\nOriginal:\n"
                        + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "compute");

        // Should find the final folded result
        CpUtils.assertLiteralReturn("31", method, optimized);

        CpUtils.assertLiteralCount("5", method, optimized, 0);
        CpUtils.assertLiteralCount("3", method, optimized, 0);
        CpUtils.assertLiteralCount("7", method, optimized, 0);
        CpUtils.assertLiteralCount("2", method, optimized, 0);
    }

    @Test
    public void constFoldArithmeticChain() {
        String filename = "const_prop_fold/FoldComplex.jmm";

        var original  = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);

        CpUtils.assertTrue("Expected code to change with -o flag\n\nOriginal:\n"
                        + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "compute");

        CpUtils.assertLiteralReturn("15", method, optimized);
    }


    @Test
    public void regAllocSequence() {

        String filename = "reg_alloc/regalloc.jmm";
        int expectedTotalReg = 3;
        int configMaxRegs = 1;

        OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultRegalloc(filename, configMaxRegs);

        int originalNumReg = CpUtils.countRegisters(CpUtils.getMethod(original, "soManyRegisters"));
        int actualNumReg = CpUtils.countRegisters(CpUtils.getMethod(optimized, "soManyRegisters"));

        CpUtils.assertNotEquals("Expected number of registers to change with -r flag\n\nOriginal regs:" + originalNumReg + "\nNew regs: " + actualNumReg,
                originalNumReg, actualNumReg,
                optimized);

        CpUtils.assertTrue("Expected number of locals in 'soManyRegisters' to be equal to " + expectedTotalReg + ", is " + actualNumReg,
                actualNumReg == expectedTotalReg,
                optimized);


        var varTable = CpUtils.getMethod(optimized, "soManyRegisters").getVarTable();
        var aReg = varTable.get("a").getVirtualReg();
        CpUtils.assertEquals("Expected registers of variables 'a' and 'b' to be the same", aReg, varTable.get("b").getVirtualReg(), optimized);
        CpUtils.assertEquals("Expected registers of variables 'a' and 'c' to be the same", aReg, varTable.get("c").getVirtualReg(), optimized);
        CpUtils.assertEquals("Expected registers of variables 'a' and 'd' to be the same", aReg, varTable.get("d").getVirtualReg(), optimized);

    }


    @Test
    public void constPropSimple() {

        String filename = "const_prop_fold/PropSimple.jmm";

        OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultOpt(filename);

        CpUtils.assertNotEquals("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                original.getOllirCode(), optimized.getOllirCode(),
                optimized);

        var method = CpUtils.getMethod(optimized, "foo");
        CpUtils.assertLiteralReturn("1", method, optimized);
    }

    @Test
    public void constPropWithLoop() {

        String filename = "const_prop_fold/PropWithLoop.jmm";

        OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultOpt(filename);

        CpUtils.assertNotEquals("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                original.getOllirCode(), optimized.getOllirCode(),
                optimized);

        var method = CpUtils.getMethod(optimized, "foo");
        CpUtils.assertLiteralCount("3", method, optimized, 3);
            CpUtils.assertLiteralCount("0", method, optimized, 1);
    }

    @Test
    public void constFoldSimple() {

        String filename = "const_prop_fold/FoldSimple.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);


        CpUtils.assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "main");
        CpUtils.assertFindLiteral("30", method, optimized);
    }

    @Test
    public void constFoldSequence() {

        String filename = "const_prop_fold/FoldSequence.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);


        CpUtils.assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "main");
        CpUtils.assertFindLiteral("14", method, optimized);
    }

    @Test
    public void constPropAnFoldSimple() {

        String filename = "const_prop_fold/PropAndFoldingSimple.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);

        CpUtils.assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "main");
        CpUtils.assertFindLiteral("15", method, optimized);
    }

    //Testes extra regAlloc
    @Test
    public void regAllocEnoughRegisters() {
        String filename = "reg_alloc/regalloc.jmm";
        int configMaxRegs = 10;

        OllirResult optimized = getOllirResultRegalloc(filename, configMaxRegs);

        int actualNumReg = CpUtils.countRegisters(CpUtils.getMethod(optimized, "soManyRegisters"));

        // Verifica apenas se o número de regs usados não excede o limite (boa prática)
        CpUtils.assertTrue("Number of registers should be less than or equal to the limit",
                actualNumReg <= configMaxRegs, optimized);

        // Alternativamente: apenas verificar se a alocação não interfere
        var varTable = CpUtils.getMethod(optimized, "soManyRegisters").getVarTable();
        var aReg = varTable.get("a").getVirtualReg();
        var bReg = varTable.get("b").getVirtualReg();

        // Permitir que eles partilhem o registo
        CpUtils.assertTrue("Register allocated should be consistent (a <= b <= c <= d)",
                aReg == bReg && bReg == varTable.get("c").getVirtualReg() && bReg == varTable.get("d").getVirtualReg(),
                optimized);
    }


}
