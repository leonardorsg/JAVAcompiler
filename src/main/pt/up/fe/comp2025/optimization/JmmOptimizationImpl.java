package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.ConfigOptions;

import java.util.Collections;
import java.util.HashMap;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {
        // Create visitor that will generate the OLLIR code
        var visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());

        if (semanticsResult.getRootNode() == null) {
            throw new RuntimeException("Method call target is null at: " + semanticsResult);
        }

        // Visit the AST and obtain OLLIR code
        var ollirCode = visitor.visit(semanticsResult.getRootNode());

        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());

    }

    @Override
    public JmmSemanticsResult optimize(JmmSemanticsResult semanticsResult) {
        var options = semanticsResult.getConfig();
        boolean optimize = options.getOrDefault("optimize", "false").equals("true");

        if (optimize) {
            // Run constant propagation first, before folding
            new ConstantPropagationVisitor().visit(semanticsResult.getRootNode(), new HashMap<>());
            new ConstantFoldingVisitor().visit(semanticsResult.getRootNode());
            // Run another round if needed
            new ConstantPropagationVisitor().visit(semanticsResult.getRootNode(), new HashMap<>());
            new ConstantFoldingVisitor().visit(semanticsResult.getRootNode());
        }

        return semanticsResult;
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {

        //new ConstantFoldingVisitor().visit(ollirResult.getOllirClass());
        // Lê a flag de alocação de registos: --r=<n>
        var config = ollirResult.getConfig();
        int nRegisters = -1;

        String registerKey = ConfigOptions.getRegister();
        if (config.containsKey(registerKey)) {
            try {
                nRegisters = Integer.parseInt(config.get(registerKey));
            } catch (NumberFormatException e) {
                System.err.println("Flag --r inválida. Usar um número inteiro.");
            }
        }

        // Chamar o RegisterAllocator

        RegisterAllocator allocator = new RegisterAllocator(ollirResult, nRegisters);
        allocator.allocate();

        // Neste momento ainda não modificamos o OLLIR (só analisamos), então retornamos o original
        return ollirResult;
    }
}
