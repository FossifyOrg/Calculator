package org.fossify.math.domain

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionEngineTest {

    @Test
    fun evaluatesScientificIdentitiesAndPerfectRoots() {
        assertValue("∛27", "3")
        assertValue("sqrt(11)^2-11", "0")
        assertValue("(√(11))²!", "39916800")
        assertValue("(√(11)×√(3+8))!", "39916800")
        assertValue("(root(11;2)×root(11;2))!", "39916800")
        assertValue("∛(2)³!", "2")
        assertValue("root(2;3)³!", "2")
        assertValue("root(11;2)²!", "39916800")
        assertValue("root(3;5)^5", "3")
        assertValue("ln(e^3)!", "6")
        assertValue("(8^(1÷3))!", "2")
        assertValue("(-8)^(2÷6)", "-2")
        assertValue("(-8)^(2÷3)", "4")
        assertValue("(-32)^-0.2", "-0.5")
        assertValue("sin(1)^2+cos(1)^2-1", "0")
        assertValue("(sin(1)^2+cos(1)^2-1)^2", "0")
        assertValue("ln(exp(3))-3", "0")
        assertValue("root(1331;3)!", "39916800")
        assertValue("root(1.331;3)", "1.1")
        assertValue("atanh(tanh(100))", "100")
    }

    @Test(timeout = 10_000)
    fun undefinedScientificDivisionReturnsAnErrorAndReleasesTheEvaluator() {
        val result = ExpressionEngine.evaluate("1/(sin(1)^2+cos(1)^2-1)")
        assertTrue(result is EvaluationResult.Failure)
        assertTrue((result as EvaluationResult.Failure).error in setOf(
            EvaluationError.DIVISION_BY_ZERO,
            EvaluationError.TIMEOUT,
        ))
        assertValue("2+3", "5")
    }

    @Test
    fun respectsPrecedenceParenthesesAndRightAssociativePowers() {
        assertValue("2+3×4", "14")
        assertValue("2×(3+4)", "14")
        assertValue("(2+3)4", "20")
        assertValue("-2^2", "-4")
        assertValue("(-2)^2", "4")
        assertValue("2^3^2", "512")
        assertValue("8÷2×2", "8")
        assertValue("8×2÷4", "4")
        assertValue("2^-3", "0.125")
    }

    @Test
    fun understandsImplicitMultiplicationAndConstants() {
        assertValue("2(3+4)", "14")
        assertValue("2×(1+2)3", "18")
        assertValue("(2+1)(4-1)", "9")
        assertValue("2√9", "6")
        val result = success("2π")
        assertTrue(result.value > BigDecimal("6.28"))
        assertTrue(result.value < BigDecimal("6.29"))
    }

    @Test
    fun appliesCalculatorPercentageSemantics() {
        assertValue("200+10%", "220")
        assertValue("200-10%", "180")
        assertValue("200×10%", "20")
        assertValue("200÷10%", "2000")
        assertValue("10%", "0.1")
        assertValue("100+10%+10%", "121")
    }

    @Test
    fun evaluatesScientificFunctionsInTheSelectedAngleUnit() {
        assertValue("sqrt(81)", "9")
        assertValue("cbrt(27)", "3")
        assertValue("∛(27)", "3")
        assertValue("cbrt(-8)", "-2")
        assertValue("cbrt(0.125)", "0.5")
        assertValue("cbrt(1E300)", "1E100")
        assertValue("cbrt(1E-300)", "1E-100")
        assertValue("root(1E9999;3)", "1E3333")
        assertValue("root(81,4)", "3")
        assertValue("root(81;4)", "3")
        assertValue("root(-8,3)", "-2")
        assertValue("root(16,-2)", "0.25")
        assertValue("√81", "9")
        assertValue("sin(30)", "0.5")
        assertValue("sin⁻¹(0.5)", "30")
        assertValue("sin(PI÷2)", "1", AngleUnit.RADIANS)
        assertValue("log(1000)", "3")
        assertValue("log2(1024)", "10")
        assertValue("log₂(1024)", "10")
        assertValue("pow10(3)", "1000")
        assertValue("e^(0)", "1")
        assertValue("10^(-2)", "0.01")
        assertValue("abs(-12.5)", "12.5")
        assertValue("0!", "1")
        assertValue("5!", "120")
        assertValue(
            "50!",
            "30414093201713378043612608166064768844377641568960512000000000000",
        )
        assertValue("1E−3+2E-4", "0.0012")
        assertValue("cos(60)", "0.5")
        assertValue("cos(-27.43)", "0.8875743034037564407344716419681031")
        assertValue("tan(45)", "1")
        assertValue("sin(30)+cos(60)", "1")
        assertValue("sinh(0)", "0")
        assertValue("cosh(0)", "1")
        assertValue("asinh(0)", "0")
        assertValue("acosh(1)", "0")
        assertValue("tanh⁻¹(0)", "0")
        assertApproximateValue("atanh(0.5)", "0.5493061443340548456976226184612629", "1E-33")
    }

    @Test
    fun returnsExactResultsForQuadrantalDegreeAngles() {
        assertValue("sin(0)", "0")
        assertValue("sin(90)", "1")
        assertValue("sin(180)", "0")
        assertValue("sin(270)", "-1")
        assertValue("sin(-90)", "-1")
        assertValue("cos(90)", "0")
        assertValue("cos(180)", "-1")
        assertValue("tan(180)", "0")
        assertValue("sin(1÷3×540)", "0")
        assertFailure("tan(270)", EvaluationError.DOMAIN)
    }

    @Test
    fun returnsExactResultsForSymbolicPiQuadrants() {
        assertValue("sin(PI)", "0", AngleUnit.RADIANS)
        assertValue("cos(PI÷2)", "0", AngleUnit.RADIANS)
        assertValue("sin(3π÷2)", "-1", AngleUnit.RADIANS)
        assertValue("tan(2×PI)", "0", AngleUnit.RADIANS)
        assertValue("cos(PI+PI)", "1", AngleUnit.RADIANS)
        assertValue("sin(PI+0)", "0", AngleUnit.RADIANS)
        assertValue("cos(0+PI÷2)", "0", AngleUnit.RADIANS)
        assertFailure("tan(3×PI÷2)", EvaluationError.DOMAIN, AngleUnit.RADIANS)
    }

    @Test
    fun evaluatesAnglesCloseToZeroAndNinetyDegrees() {
        assertApproximateValue("sin(0.000000000001)", "1.7453292519943295769236907684E-14", "1E-14")
        assertApproximateValue("tan(90.00000000000001)", "-5729577951308232.08767981548141", "1E-14")
    }

    @Test
    fun evaluatesDecimalAndFractionArithmeticExactly() {
        assertValue("0.1+0.2", "0.3")
        assertValue("(950÷343)×343", "950")
        assertValue("1÷3+1÷3+1÷3", "1")
        assertValue("1÷40", "0.025")
        assertValue("1E-3000÷10", "1E-3001")
        assertValue("1E-10000", "1E-10000")
        assertFailure("1E-10000÷2", EvaluationError.RESULT_TOO_LARGE)
        assertValue("1.0000000000000000000000000000001", "1.0000000000000000000000000000001")
        assertValue(
            "10000000000000000000000000000001÷10000000000000000000000000000000",
            "1.0000000000000000000000000000001",
        )
    }

    @Test
    fun exactSubexpressionsSurviveFunctionsAndNonTerminatingDivision() {
        assertValue("((1E40+1)-1E40)÷3", "0.3333333333333333333333333333333333")
        assertValue("sqrt((1E40+1)-1E40)", "1")
        assertValue("ln((1E40+1)-1E40)", "0")
        assertValue("root((1E40+81)-1E40;4)", "3")
        assertValue("((1E40+1)-1E40)+π", "4.141592653589793238462643383279503")
        assertValue("((1E40+1)-1E40)÷3×3", "1")
        assertValue("sqrt(1÷9)", "0.3333333333333333333333333333333333")
    }

    @Test
    fun scientificNotationStaysIncompleteUntilItsExponentHasDigits() {
        for (expression in listOf("1E", "1E+", "1E-", "1E−", "2+1E")) {
            assertEquals(expression, EvaluationResult.Incomplete, ExpressionEngine.evaluate(expression))
        }
        assertValue("1E+3", "1000")
        assertValue("1E-3", "0.001")
        assertValue("2e3", "2000")
        assertApproximateValue("2e", "5.436563656918090470720574942705325", "1E-33")
        assertFailure("1E+×2", EvaluationError.SYNTAX)
    }

    @Test
    fun distinguishesIncompleteInputFromInvalidOrUndefinedExpressions() {
        assertEquals(EvaluationResult.Incomplete, ExpressionEngine.evaluate("2+"))
        assertEquals(EvaluationResult.Incomplete, ExpressionEngine.evaluate("sqrt("))
        assertEquals(EvaluationResult.Incomplete, ExpressionEngine.evaluate("root(81;"))
        assertFailure("2÷0", EvaluationError.DIVISION_BY_ZERO)
        assertFailure("sqrt(-1)", EvaluationError.NEGATIVE_EVEN_ROOT)
        assertFailure("√(-1)²", EvaluationError.NEGATIVE_EVEN_ROOT)
        assertFailure("(-8)^(1÷2)", EvaluationError.NEGATIVE_EVEN_ROOT)
        assertFailure("root(-16,2)", EvaluationError.NEGATIVE_EVEN_ROOT)
        assertFailure("root(-16;2)²", EvaluationError.NEGATIVE_EVEN_ROOT)
        assertFailure("root(4,0)", EvaluationError.INVALID_ROOT_DEGREE)
        assertFailure("root(0,-2)", EvaluationError.DIVISION_BY_ZERO)
        assertFailure("root(9,2.5)", EvaluationError.INVALID_ROOT_DEGREE)
        assertFailure("tan(90)", EvaluationError.DOMAIN)
        assertFailure("tan(PI÷2)", EvaluationError.DOMAIN, AngleUnit.RADIANS)
        assertFailure("ln(0)", EvaluationError.NONPOSITIVE_LOG)
        assertFailure("log(-1)", EvaluationError.NONPOSITIVE_LOG)
        assertFailure("acosh(0.5)", EvaluationError.DOMAIN)
        assertFailure("atanh(1)", EvaluationError.DOMAIN)
        assertFailure("0^-1", EvaluationError.DIVISION_BY_ZERO)
        assertFailure("exp(100000)", EvaluationError.RESULT_TOO_LARGE)
        assertFailure("2+)", EvaluationError.SYNTAX)
        assertFailure("1.5!", EvaluationError.INVALID_FACTORIAL)
        assertFailure("(-1)!", EvaluationError.INVALID_FACTORIAL)
        assertFailure("asin(2)", EvaluationError.DOMAIN)
        assertFailure("asin(1+sqrt(2)×1E-500)", EvaluationError.DOMAIN)
        assertFailure("1..2", EvaluationError.SYNTAX)
        assertFailure(".E2", EvaluationError.SYNTAX)
        assertFailure("1 2", EvaluationError.SYNTAX)
        assertFailure("unknown(2)", EvaluationError.SYNTAX)
    }

    @Test
    fun scientificFunctionsRetainVerySmallAndLargeValues() {
        assertValue("(1E-400)^0.5", "1E-200")
        assertValue("sqrt(1E-400)", "1E-200")
        assertValue("cbrt(-1E-600)", "-1E-200")
        assertValue("log(1E400)", "400")
        assertValue("log(1E-400)", "-400")
        val tiny = success("exp(-3000)").value
        assertTrue(tiny > BigDecimal("1.30E-1303") && tiny < BigDecimal("1.31E-1303"))
        assertApproximateValue("exp(-1000)", "5.075958897549456765291809479574337E-435", "1E-33")
        assertApproximateValue("10^(-400.5)", "3.162277660168379331998893544432719E-401", "1E-33")
        assertValue("sinh(1E-400)", "1E-400")
        assertApproximateValue("asinh(-1E100)", "-230.9516564799645137112163775898946", "1E-33")
        assertValue("asinh(1E-400)", "1E-400")
        assertValue("atanh(1E-400)", "1E-400")
        assertValue("tanh(1E-400)", "1E-400")
        assertValue("tanh(1E100)", "1")
    }

    @Test
    fun largeAnglesAreReducedBeforeRounding() {
        assertValue("sin(36000000000000030)", "0.5")
        assertValue("cos(36000000000000060)", "0.5")
        assertValue("sin(36000000000000000000000000000000000000000030)", "0.5")
        assertValue("sin(36000000000000000000000000000000000000000030+0)", "0.5")
        assertValue("sin(36000000000000030×PI÷180)", "0.5", AngleUnit.RADIANS)
        assertValue("sin(1E10000)", "-0.5207937456157551655314815467183977", AngleUnit.RADIANS)
    }

    @Test(timeout = 3000)
    fun oversizedCalculationsFailBeforeExpandingHugeIntegers() {
        assertFailure("sin(1E100000000)", EvaluationError.RESULT_TOO_LARGE)
        assertFailure("(10^10000)^10000", EvaluationError.RESULT_TOO_LARGE)
        assertFailure("(9999^9999)^9999", EvaluationError.RESULT_TOO_LARGE)
        assertFailure("10000!", EvaluationError.RESULT_TOO_LARGE)
        assertFailure("9".repeat(MAX_NUMERIC_INPUT_LENGTH + 1), EvaluationError.RESULT_TOO_LARGE)
        assertValue("2^1000÷2^999", "2")
    }

    private fun assertValue(
        expression: String,
        expected: String,
        angleUnit: AngleUnit = AngleUnit.DEGREES,
    ) {
        assertEquals(expression, 0, success(expression, angleUnit).value.compareTo(BigDecimal(expected)))
    }

    private fun assertApproximateValue(expression: String, expected: String, relativeTolerance: String) {
        val actual = success(expression).value
        val reference = BigDecimal(expected)
        val tolerance = reference.abs().multiply(BigDecimal(relativeTolerance))
        assertTrue(
            "$expression: expected $reference within $tolerance, got $actual",
            actual.subtract(reference).abs() <= tolerance,
        )
    }

    private fun success(
        expression: String,
        angleUnit: AngleUnit = AngleUnit.DEGREES,
    ): EvaluationResult.Success {
        val result = ExpressionEngine.evaluate(expression, angleUnit)
        assertTrue("Expected success for $expression, got $result", result is EvaluationResult.Success)
        return result as EvaluationResult.Success
    }

    private fun assertFailure(
        expression: String,
        error: EvaluationError,
        angleUnit: AngleUnit = AngleUnit.DEGREES,
    ) {
        val result = ExpressionEngine.evaluate(expression, angleUnit)
        assertTrue("Expected failure for $expression, got $result", result is EvaluationResult.Failure)
        assertEquals(error, (result as EvaluationResult.Failure).error)
    }
}
