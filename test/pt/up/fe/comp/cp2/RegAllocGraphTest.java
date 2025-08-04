package pt.up.fe.comp.cp2;

import org.junit.Test;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.optimization.RegisterAllocator;
import pt.up.fe.specs.util.SpecsIo;

import java.util.Collections;

public class RegAllocGraphTest {

    @Test
    public void testGraphWithManualOllir() {
        // Lê o ficheiro OLLIR de teste
        String ollirCode = SpecsIo.getResource("pt/up/fe/comp/cp2/optimizations/reg_alloc/simpleGraph.jmm");

        // Cria um SemanticsResult dummy (necessário pelo OllirResult)
        JmmSemanticsResult fakeSemantics = new JmmSemanticsResult(
                (JmmNode) null,
                (SymbolTable) null,
                Collections.emptyList(),
                Collections.emptyMap()
        );

        // Cria OllirResult com o código lido
        OllirResult result = new OllirResult(fakeSemantics, ollirCode, Collections.emptyList());

        // Constrói CFGs e executa a alocação de registos
        result.getOllirClass().buildCFGs();

        RegisterAllocator allocator = new RegisterAllocator(result, 10);
        allocator.allocate();
    }
}
