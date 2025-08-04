package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;

import java.util.*;

public class SimpleRegisterAllocator {

    public void allocateRegisters(ClassUnit classUnit) {
        System.out.println(">> [Register Allocator] Starting allocation for class: " + classUnit.getClassName());

        for (Method method : classUnit.getMethods()) {
            if (method.isConstructMethod()) continue;
            allocateRegistersForMethod(method);
        }

        System.out.println(">> [Register Allocator] Finished register allocation");
    }

    private void allocateRegistersForMethod(Method method) {
        System.out.println(">> Allocating registers for method: " + method.getMethodName());

        List<Instruction> instructions = method.getInstructions();
        Map<String, Integer> lastUse = new HashMap<>();
        Map<String, Integer> regMap = new HashMap<>();
        Set<Integer> reservedRegs = new HashSet<>();
        Map<Integer, Boolean> regPool = new HashMap<>();

        int paramCount = method.getParams().size() + (method.isStaticMethod() ? 0 : 1);
        System.out.println("  >> Reserving first " + paramCount + " registers for parameters and 'this'");
        // Reserve regs for 'this' and params, clear locals
        for (Map.Entry<String, Descriptor> entry : method.getVarTable().entrySet()) {
            String var = entry.getKey();
            Descriptor desc = entry.getValue();
            int vreg = desc.getVirtualReg();
            if (vreg >= 0 && vreg < paramCount) {
                reservedRegs.add(vreg);
                regMap.put(var, vreg);
                regPool.put(vreg, true);
                System.out.println("    [Reserved] Var: " + var + " => Reg: " + vreg);
            } else {
                desc.setVirtualReg(-1);
            }
        }

        // Compute last use positions for RHS variables
        for (int i = 0; i < instructions.size(); i++) {
            for (String var : getVariableNamesUsed(instructions.get(i))) {
                lastUse.put(var, i);
            }
        }

        // Process each instruction: handle uses and def, then free
        for (int i = 0; i < instructions.size(); i++) {
            Instruction instr = instructions.get(i);
            System.out.println("  >> Instruction [" + i + "]: " + instr.getInstType());

            // 1. Handle uses
            for (String var : getVariableNamesUsed(instr)) {
                allocateVar(var, method, regMap, regPool);
            }

            // 2. Handle definition (dest)
            if (instr instanceof AssignInstruction) {
                Operand dest = (Operand) ((AssignInstruction) instr).getDest();
                allocateVar(dest.getName(), method, regMap, regPool);
            }

            // 3. Free registers whose last use is this instruction
            Iterator<Map.Entry<String, Integer>> it = regMap.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Integer> entry = it.next();
                String var = entry.getKey();
                int reg = entry.getValue();
                if (!reservedRegs.contains(reg) && lastUse.getOrDefault(var, -1) == i) {
                    regPool.put(reg, false);
                    it.remove();
                    System.out.println("    [Freed] Reg " + reg + " from var '" + var + "'");
                }
            }
        }

        // Final map and summary
        System.out.println("  >> Final register map for method '" + method.getMethodName() + "':");
        for (Map.Entry<String, Descriptor> entry : method.getVarTable().entrySet()) {
            if (!regMap.containsKey(entry.getKey()) && !reservedRegs.contains(entry.getValue().getVirtualReg())) {
                entry.getValue().setVirtualReg(-1);
            }
        }
        int usedRegs = (int) regPool.entrySet().stream()
                .filter(Map.Entry::getValue)
                .count();
        System.out.println(">> Total virtual registers used: " + (usedRegs + reservedRegs.size()) + "\n");
    }

    private void allocateVar(String var, Method method, Map<String, Integer> regMap, Map<Integer, Boolean> regPool) {
        if (!regMap.containsKey(var)) {
            int reg = findFreeRegister(regPool);
            regMap.put(var, reg);
            regPool.put(reg, true);
            Descriptor desc = method.getVarTable().get(var);
            if (desc != null) desc.setVirtualReg(reg);
            System.out.println("    [Assigned] Reg " + reg + " to var '" + var + "'");
        }
    }

    private int findFreeRegister(Map<Integer, Boolean> regPool) {
        for (int i = 0; ; i++) {
            if (!regPool.getOrDefault(i, false)) {
                return i;
            }
        }
    }

    private List<String> getVariableNamesUsed(Instruction instr) {
        List<String> vars = new ArrayList<>();
        if (instr instanceof AssignInstruction) {
            vars.addAll(getVariableNamesUsed(((AssignInstruction) instr).getRhs()));
        } else if (instr instanceof CallInstruction) {
            for (Element arg : ((CallInstruction) instr).getOperands()) {
                vars.addAll(getVariableNamesFromElement(arg));
            }
        } else if (instr instanceof ReturnInstruction) {
            ((ReturnInstruction) instr).getOperand().ifPresent(op -> vars.addAll(getVariableNamesFromElement(op)));
        } else if (instr instanceof UnaryOpInstruction) {
            vars.addAll(getVariableNamesFromElement(((UnaryOpInstruction) instr).getOperand()));
        } else if (instr instanceof BinaryOpInstruction) {
            vars.addAll(getVariableNamesFromElement(((BinaryOpInstruction) instr).getLeftOperand()));
            vars.addAll(getVariableNamesFromElement(((BinaryOpInstruction) instr).getRightOperand()));
        } else if (instr instanceof SingleOpInstruction) {
            vars.addAll(getVariableNamesFromElement(((SingleOpInstruction) instr).getSingleOperand()));
        }
        return vars;
    }

    private List<String> getVariableNamesFromElement(Element elem) {
        if (elem instanceof Operand) {
            return List.of(((Operand) elem).getName());
        }
        return List.of();
    }
}
