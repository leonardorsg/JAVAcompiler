package pt.up.fe.comp.cp2;

import org.junit.Test;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.optimization.RegisterAllocator;
import pt.up.fe.specs.util.SpecsIo;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;


import java.util.Collections;
import java.util.Map;

import static org.junit.Assert.fail;

public class RegAllocRealisticTest {

    private OllirResult loadResult(String filename, int r) {
        String code = SpecsIo.getResource("pt/up/fe/comp/cp2/optimizations/ollir_graph/" + filename);
        Map<String, String> config = Map.of("register", String.valueOf(r));
        JmmSemanticsResult dummy = new JmmSemanticsResult(null, null, Collections.emptyList(), config);
        return new OllirResult(dummy, code, Collections.emptyList());
    }


    @Test(expected = RuntimeException.class)
    public void multipleVarsFailsWithTwoRegisters() {
        var result = loadResult("MultipleVars.ollir", 2 );
        result.getOllirClass().buildCFGs();
        new RegisterAllocator(result, 1).allocate();
    }

    @Test
    public void multipleVarsWorksWithFourRegisters() {
        var result = loadResult("MultipleVars.ollir", 4);
        result.getOllirClass().buildCFGs();
        new RegisterAllocator(result, 4).allocate();
    }

    @Test
    public void shortLivedReuseWorksWithTwoRegisters() {
        var result = loadResult("ShortLivedReuse.ollir", 2);
        result.getOllirClass().buildCFGs();
        new RegisterAllocator(result, 2).allocate();
    }


    @Test
    public void noAllocationWithMinusOne() {
        var result = loadResult("ShortLivedReuse.ollir", -1);
        result.getOllirClass().buildCFGs();

        // Isto deve correr sem lançar erro
        new RegisterAllocator(result, -1).allocate();
    }
    @Test
    public void shortLivedReuseWorksWithZeroRegisters_Minimal() {
        var result = loadResult("ShortLivedReuse.ollir", 0);
        result.getOllirClass().buildCFGs();
        new RegisterAllocator(result, 0).allocate();
    }

    @Test(expected = RuntimeException.class)
    public void clique6FailsWithFiveRegisters() {
        var result = loadResult("Clique6.ollir", 5);
        result.getOllirClass().buildCFGs();
        new RegisterAllocator(result, 5).allocate(); // Deve falhar
    }

    @Test
    public void clique6WorksWithSixRegisters() {
        var result = loadResult("Clique6.ollir", 6);
        result.getOllirClass().buildCFGs();
        new RegisterAllocator(result, 6).allocate(); // Deve passar
    }
}
