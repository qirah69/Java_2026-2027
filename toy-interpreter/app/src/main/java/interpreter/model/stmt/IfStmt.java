package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.IExp;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IValue;

import java.util.Optional;

public record IfStmt(IExp cond, IStmt thenS, IStmt elseS) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        IValue condVal = cond.eval(state.getSymTable(), state.getHeap());

        if (!(condVal instanceof BoolValue(boolean b)))
            throw new StatementException("if condition is not a boolean");

        state.getExeStack().push(b ? thenS : elseS);
        return Optional.of(state);
    }

    @Override
    public String toString() {
        return "if " + cond + " then (" + thenS + ") else (" + elseS + ")";
    }
}