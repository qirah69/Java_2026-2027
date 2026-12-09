package interpreter.controller;

import interpreter.controller.Controller;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.value.IntValue;
import interpreter.model.value.IValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SchedulerTest {

    @TempDir Path dir;

    @Test
    void removeCompletedPrgKeepsOnlyRunningThreads() throws MyException {
        // Has 2 steps to execute
        PrgState running = PrgState.of(new CompStmt(new NopStmt(), new NopStmt()));

        // Has 1 step to execute, then completes
        PrgState completed = PrgState.of(new NopStmt());
        completed.oneStep();

        Repository repo = new Repository(running, dir.resolve("log.txt").toString());
        Controller controller = new Controller(repo, false);

        List<PrgState> result = controller.removeCompletedPrg(List.of(running, completed));

        assertEquals(1, result.size());
        assertEquals(running.getId(), result.get(0).getId());
    }

    @Test
    void ex11GivesTheCorrectOutput() throws MyException, InterruptedException {
        PrgState mainPrg = PrgState.of(Examples.EX11);
        Repository repo = new Repository(mainPrg, dir.resolve("log_11.txt").toString());
        Controller controller = new Controller(repo, false);

        controller.allStep();

        // The order of Out might vary because of concurrency, but all 4 must be there
        List<IValue> outList = mainPrg.getOut().toList();
        assertEquals(4, outList.size());

        List<Integer> values = outList.stream()
                .map(v -> ((IntValue)v).val())
                .toList();

        assertTrue(values.containsAll(List.of(10, 30, 32, 30)));
    }
}