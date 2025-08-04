package pt.up.fe.comp.cp2;

import org.junit.Test;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.optimization.RegisterAllocator;
import pt.up.fe.specs.util.SpecsIo;

import java.util.Collections;
import java.util.Map;

public class RegAllocColoringTest {

    private OllirResult loadResult(String filename, int r) {
        String code = SpecsIo.getResource("pt/up/fe/comp/cp2/optimizations/ollir_graph/" + filename);
        JmmSemanticsResult dummy = new JmmSemanticsResult(null, null, Collections.emptyList(), Map.of("register", String.valueOf(r)));
        return new OllirResult(dummy, code, Collections.emptyList());
    }

    @Test(expected = RuntimeException.class)
    public void failsWithTwoRegisters() {
        var result = loadResult("ColorTest.ollir", 1);
        result.getOllirClass().buildCFGs();
        RegisterAllocator allocator = new RegisterAllocator(result, 1);
        allocator.allocate(); // Deve falhar
    }

    @Test
    public void worksWithThreeRegisters() {
        var result = loadResult("ColorTest.ollir", 3);
        result.getOllirClass().buildCFGs();
        RegisterAllocator allocator = new RegisterAllocator(result, 3);
        allocator.allocate(); // Deve passar
    }

    @Test
    public void worksWithZeroRegisters_Minimum() {
        var result = loadResult("ColorTest.ollir", 0);
        result.getOllirClass().buildCFGs();
        RegisterAllocator allocator = new RegisterAllocator(result, 0);
        allocator.allocate(); // Deve passar e usar 3 registos
    }

    @Test
    public void keepsOriginalWithMinusOne() {
        var result = loadResult("ColorTest.ollir", 3);
        result.getOllirClass().buildCFGs();
        RegisterAllocator allocator = new RegisterAllocator(result, -1);
        allocator.allocate(); // Não faz nada
    }

    @Test(expected = RuntimeException.class)
    public void clique4FailsWithThreeRegisters() {
        var result = loadResult("Clique4.ollir", 3);
        result.getOllirClass().buildCFGs();
        new RegisterAllocator(result, 3).allocate(); // Deve falhar
    }

    @Test
    public void clique4WorksWithSixRegisters() {
        var result = loadResult("Clique4.ollir", 6);
        result.getOllirClass().buildCFGs();
        new RegisterAllocator(result, 6).allocate(); // Deve passar
    }

    @Test
    public void clique4WorksWithFiveRegisters() {
        var result = loadResult("Clique4.ollir", 5);
        result.getOllirClass().buildCFGs();
        new RegisterAllocator(result, 5).allocate(); // Agora deve passar
    }
}
