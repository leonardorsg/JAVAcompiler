package pt.up.fe.comp.cp1;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.specs.util.SpecsIo;

public class SemanticAnalysisTest {

    @Test
    public void symbolTable() {

        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/SymbolTable.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void arrayArithmetic() {

        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayArithmetic"));
        TestUtils.noErrors(result);
    }

    // PASSA CORRETO
    @Test
    public void varNotDeclared() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/VarNotDeclared.jmm"));
        TestUtils.mustFail(result);
    }


    // PASSA CORRETO
    @Test
    public void classNotImported() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ClassNotImported.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }



    // PASSA CORRETO
    @Test
    public void intPlusObject() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IntPlusObject.jmm"));
        TestUtils.mustFail(result);
    }

    // PASSA CORRETO
    @Test
    public void boolTimesInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/BoolTimesInt.jmm"));
        TestUtils.mustFail(result);
    }

    // PASSA CORRETO
    @Test
    public void arrayPlusInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayPlusInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayAssignmentTypeError() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayAssignmentTypeError.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayIndexRhsError() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayIndexRhsError.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayIndexLhsError() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayIndexLhsError.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void whileBooleanAnd() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/WhileBooleanAnd.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void whileNonBoolean() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/WhileNonBoolean.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void methodCallArrayAccess() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/MethodCallArrayAccess.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void thisInStaticMethod() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ThisInStaticMethod.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void fieldAccessInStaticMethod() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/FieldAccessInStaticMethod.jmm"));
        TestUtils.mustFail(result);
    }

    // PASSA CORRETO
    @Test
    public void arrayAccessOnInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayAccessOnInt.jmm"));
        TestUtils.mustFail(result);
    }

    // PASSA CORRETO
    @Test
    public void arrayIndexNotInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayIndexNotInt.jmm"));
        TestUtils.mustFail(result);
    }

    // PASSA CORRETO
    @Test
    public void assignIntToBool() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/AssignIntToBool.jmm"));
        TestUtils.mustFail(result);
    }

    // PASSA CORRETO
    @Test
    public void objectAssignmentFail() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ObjectAssignmentFail.jmm"));
        System.out.println(result.getReports());
        TestUtils.mustFail(result);
    }

    // PASSA CORRETO
    @Test
    public void objectAssignmentPassExtends() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ObjectAssignmentPassExtends.jmm"));
        TestUtils.noErrors(result);
    }

    // PASSA CORRETO
    @Test
    public void testingError(){
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/error.jmm"));
        TestUtils.noErrors(result);
    }


    // PASSA CORRETO
    @Test
    public void objectAssignmentPassImports() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ObjectAssignmentPassImports.jmm"));
        TestUtils.noErrors(result);
    }

    //PASSA CORRETAMENTE
    @Test
    public void intInIfCondition() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IntInIfCondition.jmm"));
        TestUtils.mustFail(result);
    }

    //PASSA CORRETAMENTE
    @Test
    public void arrayInWhileCondition() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInWhileCondition.jmm"));
        TestUtils.mustFail(result);
    }

    //PASSA CORRETAMENTE
    @Test
    public void callToUndeclaredMethod() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/CallToUndeclaredMethod.jmm"));
        TestUtils.mustFail(result);
    }


    // PASSA CORRETO
    @Test
    public void callToMethodAssumedInExtends() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/CallToMethodAssumedInExtends.jmm"));
        TestUtils.noErrors(result);
    }


    // PASSA CORRETO
    @Test
    public void callToMethodAssumedInImport() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/CallToMethodAssumedInImport.jmm"));
        TestUtils.noErrors(result);
    }

    //PASSA CORRETAMENTE
    @Test
    public void incompatibleArguments() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IncompatibleArguments.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    //PASSA CORRETAMENTE
    @Test
    public void incompatibleReturn() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IncompatibleReturn.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    //@Test
    //public void callingMethodAcceptsVarargs() {
    //    var result = TestUtils
    //            .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/CallingMethodAcceptsVarargs.jmm"));
    //    TestUtils.noErrors(result);
    //}

    // PASSA CORRETO
    @Test
    public void assumeArguments() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/AssumeArguments.jmm"));
        TestUtils.noErrors(result);
    }

    //PASSA CORRETAMENTE
    @Test
    public void thisUsageCorrect() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ThisCorrect.jmm"));
        TestUtils.noErrors(result);
    }

    //PASSA CORRETAMENTE
    @Test
    public void thisUsageInStaticMethod() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ThisInStatic.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }
    @Test
    public void varargs() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/Varargs.jmm"));
        TestUtils.noErrors(result);
    }

    //PASSA CORRETAMENTE
    @Test
    public void varargsWrong() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/VarargsWrong.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    //PASSA CORRETAMENTE
    @Test
    public void arrayInit() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInit.jmm"));
        TestUtils.noErrors(result);
    }

    // PASSA CORRETO
    @Test
    public void arrayInitWrong1() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInitWrong1.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void arrayInitWrong2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInitWrong2.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    /* TESTES CUSTOMIZADOS*/

    @Test
    public void arrayMutation() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/arrayMutation.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void binaries() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/binaries.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void callingMethods() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/callingMethods.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void callingFields() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/fields.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void callingImports() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/imports3.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void callingIfElse() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ifelse.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void callingWhiles() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/whiles.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void callingAssignments() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/assigns.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void returnObject() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/returnObj.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void returnThis() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/returnThis.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void extendsWithNoImport() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/extendsMain.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void imcompleteClass() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ImcompleteClass.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void nestedComment() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/NestedComment.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void tooManyExtends() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/TooManyExtends.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void invalidScope() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/InvalidScope.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void invalidBooleans() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/InvalidBooleans.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void invalidDivide() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/InvalidDivide.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void invalidConstructor() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/InvalidConstructor.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    // PASSA CORRETO
    @Test
    public void duplicateDeclarations() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/DuplicateDeclaration.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void intCallMethod() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IntCallMethod.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void feedback2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback_paramimport.jmm"));
        TestUtils.noErrors(result);

    }
    @Test
    public void feedback3_1() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback_duplicatelocals.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }
    @Test
    public void feedback3_2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback_duplicatemethods.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }
    @Test
    public void feedback3_3() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback_duplicateparams.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void feedback4_1() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback4_lengthclass.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void feedback4_2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback4_lengthlocal.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void feedback4_3() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback4_lengthparam.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void feedback5_1() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback5_returnend.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void feedback5_2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback5_returnmult.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void feedback5_3() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback5_returnvoid.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void feedback6_1() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback6_thiserror.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());

    }

    @Test
    public void feedback6_2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/feedback6_thisb.jmm"));
        TestUtils.noErrors(result);

    }

    @Test
    public void testDuplicateImports() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/DuplicateImports.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void testNonVoidMustReturn() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/NonVoidMustReturn.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void testVoidAsType() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/VoidAsType.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void testInvalidArrayLiteralAccess() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/InvalidArrayLiteralAccess.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void testArrayLiteralLength() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayLiteralLength.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void testMethodCallArgumentMismatch() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/MethodCallArgumentMismatch.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void testThisFieldAccess() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ThisFieldAccess.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void testMainWrongArgs() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/MainWrongArgs.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void testMainCorrectArgs() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/MainCorrectArgs.jmm"));
        TestUtils.noErrors(result);
    }

}