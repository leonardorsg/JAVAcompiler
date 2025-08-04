package pt.up.fe.comp2025.optimization;
import org.specs.comp.ollir.Element;
import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import pt.up.fe.comp.jmm.ollir.*;

import java.util.*;

public class RegisterAllocator {

    private final OllirResult ollirResult;
    private final int maxRegisters;

    public RegisterAllocator(OllirResult ollirResult, int maxRegisters) {
        this.ollirResult = ollirResult;
        this.maxRegisters = maxRegisters;
    }

    public void allocate() {
        if (maxRegisters == -1) {
            for (Method method : ollirResult.getOllirClass().getMethods()) {
                if (method.isConstructMethod()) continue;

                int firstAvailableReg = highestFixedRegister(method) + 1;
                int reg = firstAvailableReg;

                for (var entry : method.getVarTable().entrySet()) {
                    String var = entry.getKey();
                    Descriptor desc = entry.getValue();
                    if (shouldSkip(method, var)) continue;

                    desc.setVirtualReg(reg++);
                }

                System.out.println("=== Alocação (sem otimização) para método: " + method.getMethodName() + " ===");
                method.getVarTable().forEach((name, d) ->
                        System.out.println(name + " → R" + d.getVirtualReg()));
            }
            return;
        }

        ClassUnit classUnit = ollirResult.getOllirClass();
        classUnit.buildCFGs(); // Construção do CFG para todos os métodos

        for (Method method : classUnit.getMethods()) {
            if (method.isConstructMethod()) continue;

            System.out.println("\n--- Alocação de registos para método: " + method.getMethodName() + " ---");

            // Obter instruções do método
            List<Instruction> instructions = method.getInstructions();

            // 1. Análise de liveness
            Map<Instruction, Set<String>> liveIns = new HashMap<>();
            Map<Instruction, Set<String>> liveOuts = new HashMap<>();
            Map<Instruction, Set<String>> defs = new HashMap<>();
            Map<Instruction, Set<String>> uses = new HashMap<>();
            performLivenessAnalysis(method, instructions, liveIns, liveOuts, defs, uses);

            // 2. Grafo de interferência
            Map<String, Set<String>> interferenceGraph = buildInterferenceGraph(instructions, defs, uses, liveOuts, method);
            printInterferenceGraph(interferenceGraph);

            // 3. Coloring
            boolean minimizeRegisters = maxRegisters == 0;
            int coloringLimit = minimizeRegisters ? 9999 : maxRegisters;
            Map<String, Integer> allocation = colorGraph(interferenceGraph, method, coloringLimit);

            // 4. Atualizar varTable
            updateRegisters(method, allocation);
            System.out.println("\n=== VarTable Final ===");
            method.getVarTable().forEach((name, desc) ->
                    System.out.println(name + " → R" + desc.getVirtualReg()));

            // 5. Output
            printAllocationMap(method.getMethodName(), allocation);
        }
    }

    private void performLivenessAnalysis(Method method,
                                         List<Instruction> instructions,
                                         Map<Instruction, Set<String>> in,
                                         Map<Instruction, Set<String>> out,
                                         Map<Instruction, Set<String>> def,
                                         Map<Instruction, Set<String>> use) {

        Map<Instruction, List<Instruction>> successorsMap = new HashMap<>();
        for (Instruction instr : instructions) {
            List<Instruction> successors = new ArrayList<>();
            for (Node succ : instr.getSuccessors()) {
                if (succ instanceof Instruction successorInstr) {
                    successors.add(successorInstr);
                }
            }
            successorsMap.put(instr, successors);
        }

        for (Instruction instr : instructions) {
            Set<String> defSet = new HashSet<>();
            Set<String> useSet = new HashSet<>();


            if (instr instanceof AssignInstruction assignInstr) {
                Element dest = assignInstr.getDest();
                String name = getName(dest);
                if (name != null) {
                    defSet.add(name);
                }

                Instruction rhs = assignInstr.getRhs();

                if (rhs instanceof CallInstruction callInstr) {
                    for (Element arg : callInstr.getArguments()) {
                        collectUsedFromElement(arg, useSet);
                    }
                } else if (rhs instanceof UnaryOpInstruction unOp) {
                    collectUsedFromElement(unOp.getOperand(), useSet);
                } else if (rhs instanceof BinaryOpInstruction binOp) {
                    collectUsedFromElement(binOp.getLeftOperand(), useSet);
                    collectUsedFromElement(binOp.getRightOperand(), useSet);
                } else if (rhs instanceof SingleOpInstruction singleOp) {
                    collectUsedFromElement(singleOp.getSingleOperand(), useSet);
                }

            } else if (instr instanceof CallInstruction callInstr) {
                for (Element arg : callInstr.getArguments()) {
                    collectUsedFromElement(arg, useSet);
                }
            } else if (instr instanceof UnaryOpInstruction unOp) {
                collectUsedFromElement(unOp.getOperand(), useSet);
            } else if (instr instanceof BinaryOpInstruction binOp) {
                collectUsedFromElement(binOp.getLeftOperand(), useSet);
                collectUsedFromElement(binOp.getRightOperand(), useSet);
            } else if (instr instanceof ReturnInstruction retInstr) {
                retInstr.getOperand().ifPresent(op -> collectUsedFromElement(op, useSet));
            }

            def.put(instr, defSet);
            use.put(instr, useSet);
            in.put(instr, new HashSet<>());
            out.put(instr, new HashSet<>());
        }

        boolean changed;
        do {
            changed = false;

            for (Instruction instr : instructions) {
                Set<String> inOld = new HashSet<>(in.get(instr));
                Set<String> outOld = new HashSet<>(out.get(instr));

                // out[n] = union of in[s] for each successor s
                Set<String> newOut = new HashSet<>();
                for (Instruction succ : successorsMap.getOrDefault(instr, Collections.emptyList())) {
                    newOut.addAll(in.getOrDefault(succ, Collections.emptySet()));
                }
                out.put(instr, newOut);

                // in[n] = use[n] ∪ (out[n] − def[n])
                Set<String> newIn = new HashSet<>(use.get(instr));
                Set<String> tempOut = new HashSet<>(out.get(instr));
                tempOut.removeAll(def.get(instr));
                newIn.addAll(tempOut);
                in.put(instr, newIn);

                if (!newIn.equals(inOld) || !newOut.equals(outOld)) {
                    changed = true;
                }
            }
        } while (changed);
        System.out.println("\n--- Liveness Info ---");
        for (Instruction instr : instructions) {
            System.out.println("IN:  " + instr + " → " + in.get(instr));
            System.out.println("OUT: " + instr + " → " + out.get(instr));
        }
    }

    private void collectUsedFromElement(Element elem, Set<String> useSet) {
        if (elem == null || elem.isLiteral()) return;
        if (elem instanceof Operand operand) {
            useSet.add(operand.getName());
        }
    }

    private Map<String, Set<String>> buildInterferenceGraph(List<Instruction> instructions,
                                                            Map<Instruction, Set<String>> def,
                                                            Map<Instruction, Set<String>> use,
                                                            Map<Instruction, Set<String>> out,
                                                            Method method) {
        Map<String, Set<String>> graph = new HashMap<>();

        for (Instruction instr : instructions) {
            Set<String> defSet = def.getOrDefault(instr, Collections.emptySet());
            Set<String> liveOut = new HashSet<>(out.getOrDefault(instr, Collections.emptySet()));

            for (String defVar : defSet) {
                if (shouldSkip(method, defVar)) continue; // Ignorar this e argumentos
                graph.putIfAbsent(defVar, new HashSet<>());

                for (String liveVar : liveOut) {
                    if (shouldSkip(method, liveVar)) continue; // Ignorar this e argumentos
                    if (!liveVar.equals(defVar)) {
                        graph.get(defVar).add(liveVar);
                        graph.putIfAbsent(liveVar, new HashSet<>());
                        graph.get(liveVar).add(defVar);
                    }
                }
            }
        }

        return graph;
    }

    // Função auxiliar
    private boolean shouldSkip(Method method, String varName) {
        if (varName.equals("this")) return true;
        Descriptor desc = method.getVarTable().get(varName);
        return desc != null && desc.getScope() == VarScope.PARAMETER;
    }


    private void printInterferenceGraph(Map<String, Set<String>> graph) {
        System.out.println("\n--- Grafo de Interferência ---");
        for (var entry : graph.entrySet()) {
            System.out.println(entry.getKey() + " ↔ " + entry.getValue());
        }
    }

    private Map<String, Integer> colorGraph(Map<String, Set<String>> graph, Method method, int maxColors) {
        Map<String, Integer> allocation = new HashMap<>();
        int firstAvailableReg = highestFixedRegister(method) + 1;

        if (maxColors == Integer.MAX_VALUE) {
            // Modo "r = 0": minimizar registos, sem limite de erro
            List<String> nodes = new ArrayList<>(graph.keySet());

            // Ordenar por grau decrescente (mais conexões primeiro)
            nodes.sort((a, b) -> Integer.compare(graph.get(b).size(), graph.get(a).size()));

            for (String var : nodes) {
                Set<Integer> used = new HashSet<>();
                for (String neighbor : graph.get(var)) {
                    if (allocation.containsKey(neighbor)) {
                        used.add(allocation.get(neighbor));
                    }
                }

                // Tenta a menor cor possível (greedy)
                for (int reg = firstAvailableReg; ; reg++) {
                    if (!used.contains(reg)) {
                        allocation.put(var, reg);
                        break;
                    }
                }
            }
        } else {
            // Modo normal: limite de cores, possível exceção
            Deque<String> stack = new ArrayDeque<>();
            Map<String, Set<String>> graphCopy = new HashMap<>();

            for (var entry : graph.entrySet()) {
                graphCopy.put(entry.getKey(), new HashSet<>(entry.getValue()));
            }

            while (!graphCopy.isEmpty()) {
                boolean removed = false;
                Iterator<Map.Entry<String, Set<String>>> it = graphCopy.entrySet().iterator();
                while (it.hasNext()) {
                    var entry = it.next();
                    if (entry.getValue().size() < maxColors) {
                        String var = entry.getKey();
                        for (String neighbor : entry.getValue()) {
                            graphCopy.get(neighbor).remove(var);
                        }
                        it.remove();
                        stack.push(var);
                        removed = true;
                        break;
                    }
                }

                if (!removed) {
                    int minRequired = graphCopy.values().stream()
                            .mapToInt(Set::size)
                            .max()
                            .orElse(0) + 1;
                    throw new RuntimeException("Register allocation failed: cannot allocate with " + maxColors + " registers. Minimum required: " + minRequired);
                }
            }

            // Fase de atribuição (greedy a partir da pilha)
            while (!stack.isEmpty()) {
                String var = stack.pop();
                Set<Integer> used = new HashSet<>();
                for (String neighbor : graph.get(var)) {
                    if (allocation.containsKey(neighbor)) {
                        used.add(allocation.get(neighbor));
                    }
                }

                for (int color = firstAvailableReg; color < firstAvailableReg + maxColors; color++) {
                    if (!used.contains(color)) {
                        allocation.put(var, color);
                        break;
                    }
                }
            }
        }

        System.out.println("\n=== Alocação Final ===");
        allocation.forEach((v, r) -> System.out.println(v + " → R" + r));
        return allocation;
    }

    // função aux para ter a certeza de que as vars locais não são alocadas com os registos fixos
    private int highestFixedRegister(Method method) {
        int maxReg = -1;
        for (var entry : method.getVarTable().entrySet()) {
            String var = entry.getKey();
            Descriptor desc = entry.getValue();
            if (var.equals("this") || desc.getScope() == VarScope.PARAMETER) {
                maxReg = Math.max(maxReg, desc.getVirtualReg());
            }
        }
        return maxReg;
    }


    private Map<String, Integer> colorGraph(Map<String, Set<String>> graph, Method method) {
        return colorGraph(graph, method, Integer.MAX_VALUE);
    }

    private String getName(Element elem) {
        if (elem instanceof Operand operand) return operand.getName();
        return null;
    }
    private void updateRegisters(Method method, Map<String, Integer> allocation) {
        for (var entry : allocation.entrySet()) {
            String varName = entry.getKey();
            int reg = entry.getValue();

            if (method.getVarTable().containsKey(varName)) {
                Descriptor desc = method.getVarTable().get(varName);
                desc.setVirtualReg(reg);
            } else {
                Descriptor desc = new Descriptor(VarScope.LOCAL, reg);
                method.getVarTable().put(varName, desc);
            }
        }
    }




    private void printAllocationMap(String methodName, Map<String, Integer> allocation) {
        System.out.println("Method: " + methodName);
        allocation.forEach((var, reg) ->
                System.out.println("  " + var + " → R" + reg));
    }
}
