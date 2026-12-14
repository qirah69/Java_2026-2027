package interpreter;

import interpreter.exceptions.MyException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.MyDictionary;
import interpreter.model.exp.*;
import interpreter.model.stmt.*;
import interpreter.model.type.*;
import interpreter.model.value.*;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TypeCheckerTest {

    private static IDictionary<String, IType> emptyEnv() {
        return new MyDictionary<>();
    }

    // -------------------------------------------------------------------------
    // Examples EX1–EX11 must all be accepted
    // -------------------------------------------------------------------------

    @Test
    void allExamplesAreWellTyped() throws MyException {
        var programs = List.of(
                Examples.EX1, Examples.EX2, Examples.EX3, Examples.EX4, Examples.EX5,
                Examples.EX6, Examples.EX7, Examples.EX8, Examples.EX9, Examples.EX10, Examples.EX11
        );
        for (IStmt program : programs)
            program.typecheck(emptyEnv()); // must not throw
    }

    // -------------------------------------------------------------------------
    // Ill-typed examples are rejected
    // -------------------------------------------------------------------------

    @Test
    void illTypedExample1IsRejected() {
        assertThrows(TypeCheckException.class, () -> Examples.ILL1.typecheck(emptyEnv()));
    }

    @Test
    void illTypedExample2IsRejected() {
        assertThrows(TypeCheckException.class, () -> Examples.ILL2.typecheck(emptyEnv()));
    }

    // -------------------------------------------------------------------------
    // Expression type rules
    // -------------------------------------------------------------------------

    @Test
    void valueExpReturnsTypeOfValue() throws MyException {
        assertEquals(new IntType(),  new ValueExp(new IntValue(1)).typecheck(emptyEnv()));
        assertEquals(new BoolType(), new ValueExp(new BoolValue(true)).typecheck(emptyEnv()));
    }

    @Test
    void varExpReturnsTypeDeclaredInEnv() throws MyException {
        IDictionary<String, IType> env = emptyEnv();
        env.put("x", new IntType());
        assertEquals(new IntType(), new VarExp("x").typecheck(env));
    }

    @Test
    void varExpRejectsUndeclaredVariable() {
        assertThrows(TypeCheckException.class,
                () -> new VarExp("x").typecheck(emptyEnv()));
    }

    @Test
    void arithExpReturnsIntType() throws MyException {
        IExp e = new ArithExp(ArithOp.ADD,
                new ValueExp(new IntValue(1)),
                new ValueExp(new IntValue(2)));
        assertEquals(new IntType(), e.typecheck(emptyEnv()));
    }

    @Test
    void arithExpRejectsNonIntFirstOperand() {
        IExp e = new ArithExp(ArithOp.ADD,
                new ValueExp(new BoolValue(true)),
                new ValueExp(new IntValue(1)));
        assertThrows(TypeCheckException.class, () -> e.typecheck(emptyEnv()));
    }

    @Test
    void arithExpRejectsNonIntSecondOperand() {
        IExp e = new ArithExp(ArithOp.MUL,
                new ValueExp(new IntValue(1)),
                new ValueExp(new BoolValue(false)));
        assertThrows(TypeCheckException.class, () -> e.typecheck(emptyEnv()));
    }

    @Test
    void logicExpReturnsBoolType() throws MyException {
        IExp e = new LogicExp(LogicOp.AND,
                new ValueExp(new BoolValue(true)),
                new ValueExp(new BoolValue(false)));
        assertEquals(new BoolType(), e.typecheck(emptyEnv()));
    }

    @Test
    void logicExpRejectsNonBoolOperand() {
        IExp e = new LogicExp(LogicOp.OR,
                new ValueExp(new IntValue(1)),
                new ValueExp(new BoolValue(true)));
        assertThrows(TypeCheckException.class, () -> e.typecheck(emptyEnv()));
    }

    @Test
    void relExpReturnsBoolType() throws MyException {
        IExp e = new RelExp(RelOp.LT,
                new ValueExp(new IntValue(1)),
                new ValueExp(new IntValue(2)));
        assertEquals(new BoolType(), e.typecheck(emptyEnv()));
    }

    @Test
    void relExpRejectsNonIntOperand() {
        IExp e = new RelExp(RelOp.LT,
                new ValueExp(new BoolValue(true)),
                new ValueExp(new IntValue(1)));
        assertThrows(TypeCheckException.class, () -> e.typecheck(emptyEnv()));
    }

    @Test
    void readHeapExpReturnsInnerType() throws MyException {
        IDictionary<String, IType> env = emptyEnv();
        env.put("p", new RefType(new IntType()));
        IExp e = new ReadHeapExp(new VarExp("p"));
        assertEquals(new IntType(), e.typecheck(env));
    }

    @Test
    void readHeapExpRejectsNonReference() {
        IDictionary<String, IType> env = emptyEnv();
        env.put("v", new IntType());
        IExp e = new ReadHeapExp(new VarExp("v"));
        assertThrows(TypeCheckException.class, () -> e.typecheck(env));
    }

    // -------------------------------------------------------------------------
    // Declaration and assignment
    // -------------------------------------------------------------------------

    @Test
    void declarationAddsVariableToEnv() throws MyException {
        IDictionary<String, IType> env = emptyEnv();
        new VarDeclStmt("x", new IntType()).typecheck(env);
        assertTrue(env.isDefined("x"));
        assertEquals(new IntType(), env.lookup("x"));
    }

    @Test
    void secondDeclarationOfSameNameIsRejected() throws MyException {
        IDictionary<String, IType> env = emptyEnv();
        new VarDeclStmt("x", new IntType()).typecheck(env);
        assertThrows(TypeCheckException.class,
                () -> new VarDeclStmt("x", new BoolType()).typecheck(env));
    }

    @Test
    void assignmentOfTheWrongTypeIsRejected() {
        IStmt program = new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new AssignStmt("v", new ValueExp(new BoolValue(true))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(emptyEnv()));
    }

    // -------------------------------------------------------------------------
    // Scope: branches, while body and fork body do not leak variables
    // -------------------------------------------------------------------------

    @Test
    void aVariableDeclaredInABranchIsUnknownAfterTheIf() {
        IStmt program = new CompStmt(
                new VarDeclStmt("c", new BoolType()),
                new CompStmt(
                        new IfStmt(new VarExp("c"),
                                new VarDeclStmt("x", new IntType()),
                                new VarDeclStmt("x", new IntType())),
                        new PrintStmt(new VarExp("x"))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(emptyEnv()));
    }

    @Test
    void aVariableDeclaredInWhileBodyIsUnknownAfterTheLoop() {
        IStmt program = new CompStmt(
                new VarDeclStmt("c", new BoolType()),
                new CompStmt(
                        new WhileStmt(new VarExp("c"),
                                new VarDeclStmt("x", new IntType())),
                        new PrintStmt(new VarExp("x"))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(emptyEnv()));
    }

    @Test
    void aVariableDeclaredInForkBodyIsUnknownAfterFork() {
        IStmt program = new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new CompStmt(
                        new ForkStmt(new VarDeclStmt("w", new IntType())),
                        new PrintStmt(new VarExp("w"))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(emptyEnv()));
    }

    @Test
    void anErrorInABranchThatIsNeverExecutedIsFound() {
        IStmt program = new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new IfStmt(
                        new RelExp(RelOp.LT, new VarExp("v"), new ValueExp(new IntValue(1))),
                        new PrintStmt(new VarExp("v")),
                        new PrintStmt(new ArithExp(ArithOp.ADD,
                                new ValueExp(new BoolValue(true)),
                                new ValueExp(new IntValue(1))))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(emptyEnv()));
    }

    // -------------------------------------------------------------------------
    // Heap and file statements
    // -------------------------------------------------------------------------

    @Test
    void newStmtWithWrongTypeIsRejected() {
        IStmt program = new CompStmt(
                new VarDeclStmt("a", new RefType(new IntType())),
                new NewStmt("a", new ValueExp(new BoolValue(true))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(emptyEnv()));
    }

    @Test
    void writeHeapStmtWithWrongTypeIsRejected() {
        IStmt program = new CompStmt(
                new VarDeclStmt("a", new RefType(new IntType())),
                new WriteHeapStmt("a", new ValueExp(new BoolValue(false))));
        assertThrows(TypeCheckException.class, () -> program.typecheck(emptyEnv()));
    }

    @Test
    void openRFileOfNonStringIsRejected() {
        IStmt stmt = new OpenRFileStmt(new ValueExp(new IntValue(1)));
        assertThrows(TypeCheckException.class, () -> stmt.typecheck(emptyEnv()));
    }

    @Test
    void readFileIntoNonIntVariableIsRejected() {
        IDictionary<String, IType> env = emptyEnv();
        env.put("fname", new StringType());   // need a string var for the file name
        env.put("dest", new BoolType());       // wrong target type
        IStmt stmt = new ReadFileStmt(new VarExp("fname"), "dest");
        assertThrows(TypeCheckException.class, () -> stmt.typecheck(env));
    }

    @Test
    void closeRFileOfNonStringIsRejected() {
        IStmt stmt = new CloseRFileStmt(new ValueExp(new IntValue(42)));
        assertThrows(TypeCheckException.class, () -> stmt.typecheck(emptyEnv()));
    }
}
