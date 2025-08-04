package pt.up.fe.comp2025.backend;

public class Limits {
    private int currentStack;
    private int maxStack;
    private int maxLocals;

    public Limits() {
        this.maxLocals = -1;
        this.maxStack = 0;
        this.currentStack = 0;
    }

    public void updateLocals(int regNumber){
        int actualNumber = regNumber + 1;
        this.maxLocals = Math.max(maxLocals, actualNumber);
    }

    public int getMaxLocals() {
        if(maxLocals == -1){
            return 0;
        }
        return maxLocals;
    }

    public void incrementStack(int value) {
        currentStack += value;

        maxStack = Math.max(maxStack, currentStack);
    }

    public void decrementStack(int value) {
        currentStack -= value;
    }

    public int getMaxStack() {
        return maxStack;
    }

}
