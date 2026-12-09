package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.repository.IRepository;

import java.util.List;

public class Controller {
    private final IRepository repo;
    private final boolean displayFlag;

    public Controller(IRepository repo, boolean displayFlag) {
        this.repo = repo;
        this.displayFlag = displayFlag;
    }

    public void allStep() throws MyException, InterruptedException {
        List<PrgState> prgList = repo.getPrgList();
        if (prgList.isEmpty()) return;

        PrgState prg = prgList.get(0);

        repo.logPrgStateExec(prg); // Log initial state
        int step = 0;
        if (displayFlag) display(prg, step);

        while (!prg.getExeStack().isEmpty()) {
            prg.oneStep();
            step++;

            repo.logPrgStateExec(prg); // Log after step

            // Garbage collection
            prg.getHeap().setContent(GarbageCollector.safeGarbageCollector(
                    GarbageCollector.getAddrFromSymTable(prg.getSymTable().toMap().values()),
                    prg.getHeap().getContent()
            ));

            repo.logPrgStateExec(prg); // Log after GC

            if (displayFlag) display(prg, step);
        }
    }

    private void display(PrgState state, int step) {
        System.out.println();
        System.out.println("  Step " + step);
        System.out.println("  " + "-".repeat(40));
        System.out.println(state);
    }
}