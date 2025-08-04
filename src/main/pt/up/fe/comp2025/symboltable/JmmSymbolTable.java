package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.util.*;
import java.util.stream.Collectors;

public class JmmSymbolTable extends AJmmSymbolTable {

    private final String className;
    private final List<String> methods;
    private final Map<String, Type> returnTypes;
    private final Map<String, List<Symbol>> params;
    private final Map<String, List<Symbol>> locals;
    private final List<String> imports = new ArrayList<>();
    private final String superName;
    private final List<Symbol> fields = new ArrayList<>();
    private String currentMethod;


    public JmmSymbolTable(String className,
                          List<String> methods,
                          Map<String, Type> returnTypes,
                          Map<String, List<Symbol>> params,
                          Map<String, List<Symbol>> locals, List<String> imports, String superName, List<Symbol> fields) {

        this.className = className;
        this.methods = methods;
        this.returnTypes = returnTypes;
        this.params = params;
        this.locals = locals;
        this.imports.addAll(imports);
        this.superName = superName;
        this.fields.addAll(fields);
    }

    @Override
    public List<String> getImports() {

        return imports;

    }

    @Override
    public String getClassName() {
        return className;
    }

    @Override
    public String getSuper() {
        return superName;
    }

    @Override
    public List<Symbol> getFields() {
        return fields;
    }


    @Override
    public List<String> getMethods() {
        return methods;
    }


    @Override
    public Type getReturnType(String methodSignature) {
        System.out.println(" Procurando returnType para método: " + methodSignature);
        System.out.println(" Métodos disponíveis: " + returnTypes.keySet());

        Type returnType = returnTypes.get(methodSignature);

        if (returnType == null) {
            System.out.println("⚠ ERRO: Tipo de retorno não encontrado para método: " + methodSignature);
        } else {
            System.out.println("Tipo de retorno encontrado: " + returnType.getName());
        }
        return returnType;
    }

    @Override
    public List<Symbol> getParameters(String methodSignature) {
        return params.get(methodSignature);
    }

    @Override
    public List<Symbol> getLocalVariables(String methodSignature) {
        return locals.get(methodSignature);
    }

    @Override
    public String toString() {
        return print();
    }


    public void setCurrentMethod(String method) {
        this.currentMethod = method;
    }

    public String getCurrentMethod() {
        return this.currentMethod;
    }

    public Type getVariableType(String varName, String methodName) {

        if (methodName == null) {
            System.out.println("⚠ ERRO: methodName está nulo em getVariableType()!");
            return new Type("unknown", false);
        }
        // Verifica primeiro nas variáveis locais do método
        for (Symbol var : getLocalVariables(methodName)) {
            if (var.getName().equals(varName)) {
                return var.getType();
            }
        }

        // Se não encontrou, verifica nos parâmetros do método
        for (Symbol param : getParameters(methodName)) {
            if (param.getName().equals(varName)) {
                return param.getType();
            }
        }

        // Se não encontrou, verifica nos campos da classe
        for (Symbol field : getFields()) {
            if (field.getName().equals(varName)) {
                return field.getType();
            }
        }

        // Se não encontrou em nenhum lugar, retorna "unknown"
        return new Type("unknown", false);
    }

}
