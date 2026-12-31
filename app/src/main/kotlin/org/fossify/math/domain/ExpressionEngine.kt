package org.fossify.math.domain

import com.android.calculator2.BoundedRational
import com.android.calculator2.UnifiedReal
import org.fossify.exactmath.EvaluationControl
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

internal const val MAX_NUMERIC_INPUT_LENGTH = 16_384

enum class AngleUnit { DEGREES, RADIANS }

enum class EvaluationError {
    SYNTAX, DIVISION_BY_ZERO, DOMAIN, RESULT_TOO_LARGE, TIMEOUT,
    NEGATIVE_EVEN_ROOT, INVALID_ROOT_DEGREE, INVALID_FACTORIAL, NONPOSITIVE_LOG,
}

sealed interface EvaluationResult {
    data class Success(
        val value: BigDecimal,
        val decimalText: String,
        val continuationExpression: String?,
        val fraction: String? = null,
    ) : EvaluationResult

    data object Incomplete : EvaluationResult
    data class Failure(val error: EvaluationError) : EvaluationResult
}

data class StoredCalculation(
    val expression: String,
    val angleUnit: AngleUnit,
    val decimalText: String,
) {
    fun expressionIn(unit: AngleUnit): String {
        if (angleUnit == unit && '%' !in expression) return expression
        return try {
            val parsed = Parser(Lexer(expression).tokens()).parse()
            val source = if (angleUnit == unit) expression else parsed.inAngleUnit(unit)
            parsed.asOperand(source)
        } catch (_: ParseProblem) {
            decimalText
        }
    }
}

object ExpressionEngine {
    private const val EXPANDED_DIGITS = 100
    private val expandedPrecision = MathContext(EXPANDED_DIGITS, RoundingMode.HALF_EVEN)

    internal fun repeatOperation(equation: String, source: AngleUnit, target: AngleUnit): String? {
        val starts = mutableListOf<Int>()
        val tokens = Lexer(equation).tokens(starts)
        val binary = Parser(tokens).parse() as? Expr.Binary ?: return null
        val start = starts.getOrNull(binary.rightStart) ?: return null
        val operand = if (source == target) equation.substring(start) else binary.right.inAngleUnit(target)
        return binary.operator.symbol + operand
    }

    fun expandedResult(expression: String, angleUnit: AngleUnit): EvaluationResult =
        evaluate(expression, angleUnit, expandedPrecision)

    fun evaluate(
        input: String,
        angleUnit: AngleUnit = AngleUnit.DEGREES,
        context: MathContext = MathContext.DECIMAL128,
    ): EvaluationResult {
        if (input.isBlank()) return EvaluationResult.Incomplete
        if (input.length > MAX_NUMERIC_INPUT_LENGTH) return EvaluationResult.Failure(EvaluationError.RESULT_TOO_LARGE)
        EvaluationControl.begin(EVALUATION_TIMEOUT_MILLIS)
        return try {
            val expression = Parser(Lexer(input).tokens()).parse()
            val evaluator = Evaluator(angleUnit)
            val real = evaluator.evaluate(expression)
            val digits = real.digitsRequired()
            val value = if (digits <= MAX_DECIMAL_EXPONENT) {
                BigDecimal(real.toStringTruncated(digits))
            } else {
                val leadingBits = real.leadingBinaryZeroes()
                val zeroResolution = if (leadingBits < MAX_RESULT_BITS) {
                    maxOf(evaluator.zeroResolution, leadingBits / 3 + APPROXIMATION_DIGITS)
                } else evaluator.zeroResolution
                real.crValue().toDecimal(context, zeroResolution)
            }.checkedMagnitude().stripTrailingZeros()
            val decimalText = value.toCanonicalNumber()
            val continuation = if (digits <= MAX_DECIMAL_EXPONENT) null else expression.asOperand(input)
            val fraction = if (continuation != null) real.boundedRationalValue()?.toNiceString() else null
            EvaluationResult.Success(value, decimalText, continuation, fraction)
        } catch (problem: ParseProblem) {
            if (problem.incomplete) {
                EvaluationResult.Incomplete
            } else {
                EvaluationResult.Failure(EvaluationError.SYNTAX)
            }
        } catch (problem: DomainProblem) {
            EvaluationResult.Failure(problem.error)
        } catch (_: EvaluationControl.TimeoutException) {
            EvaluationResult.Failure(EvaluationError.TIMEOUT)
        } catch (_: UnifiedReal.ZeroDivisionException) {
            EvaluationResult.Failure(EvaluationError.DIVISION_BY_ZERO)
        } catch (_: BoundedRational.ZeroDivisionException) {
            EvaluationResult.Failure(EvaluationError.DIVISION_BY_ZERO)
        } catch (_: NumberFormatException) {
            EvaluationResult.Failure(EvaluationError.SYNTAX)
        } catch (_: ArithmeticException) {
            EvaluationResult.Failure(EvaluationError.DOMAIN)
        } catch (_: StackOverflowError) {
            EvaluationResult.Failure(EvaluationError.RESULT_TOO_LARGE)
        } finally {
            EvaluationControl.end()
        }
    }

    private const val EVALUATION_TIMEOUT_MILLIS = 3_000L
    private const val MAX_RESULT_BITS = 150_000
}

private class Evaluator(private val angleUnit: AngleUnit) {
    var zeroResolution = 1_100
        private set

    fun evaluate(expression: Expr): UnifiedReal {
        checkEvaluationInterrupted()
        return when (expression) {
            is Expr.Number -> realDecimal(expression.value)
            is Expr.Constant -> if (expression.name == ConstantName.PI) UnifiedReal.PI else UnifiedReal.E
            is Expr.Negate -> evaluate(expression.value).negate()
            is Expr.Binary -> binary(expression)
            is Expr.Percent -> evaluate(expression.value).divide(HUNDRED)
            is Expr.Factorial -> factorial(evaluate(expression.value))
            is Expr.Function -> function(expression)
            is Expr.Root -> root(expression)
            is Expr.Group -> evaluate(expression.value)
        }
    }

    private fun binary(expression: Expr.Binary): UnifiedReal {
        val left = expression.left.ungrouped()
        val right = expression.right.ungrouped()
        return when (expression.operator) {
            BinaryOperator.ADD, BinaryOperator.SUBTRACT -> {
                val base = evaluate(left)
                val percent = right.percentValueOrNull()
                val amount = if (percent == null) evaluate(right) else base.multiply(evaluate(percent)).divide(HUNDRED)
                if (expression.operator == BinaryOperator.ADD) base.add(amount) else base.subtract(amount)
            }

            BinaryOperator.MULTIPLY -> {
                val a = left.squareRootArgument
                val b = right.squareRootArgument
                if (a != null && b != null) {
                    nonNegative(evaluate(a)).multiply(nonNegative(evaluate(b))).sqrt()
                } else evaluate(left).multiply(evaluate(right))
            }

            BinaryOperator.DIVIDE -> evaluate(left).divide(evaluate(right))
            BinaryOperator.POWER -> power(left, evaluate(right))
        }
    }

    private fun power(base: Expr, exponent: UnifiedReal): UnifiedReal {
        if (base is Expr.Root) return root(base, exponent)
        if (base is Expr.Function) {
            if (base.function == CalculatorFunction.SQRT && exponent.definitelyEquals(UnifiedReal.TWO)) {
                return nonNegative(evaluate(base.argument))
            }
            if (base.function == CalculatorFunction.CBRT && exponent.definitelyEquals(UnifiedReal(3))) {
                return evaluate(base.argument)
            }
        }
        return power(evaluate(base), exponent)
    }

    private fun function(expression: Expr.Function): UnifiedReal {
        if (expression.function == CalculatorFunction.LN) {
            val argument = expression.argument.ungrouped()
            if (argument is Expr.Function && argument.function == CalculatorFunction.EXP) {
                return evaluate(argument.argument)
            }
            if (argument is Expr.Binary && argument.operator == BinaryOperator.POWER &&
                argument.left.ungrouped() == Expr.Constant(ConstantName.E)
            ) return evaluate(argument.right)
        }
        val x = evaluate(expression.argument)
        return when (expression.function) {
            CalculatorFunction.SQRT -> nonNegative(x).sqrt()
            CalculatorFunction.CBRT -> root(x, 3)
            CalculatorFunction.ABS -> absolute(x)
            CalculatorFunction.LN -> logarithm(x)
            CalculatorFunction.LOG -> logarithm(x).divide(UnifiedReal.TEN.ln())
            CalculatorFunction.LOG2 -> logarithm(x).divide(UnifiedReal.TWO.ln())
            CalculatorFunction.EXP -> exponential(x)
            CalculatorFunction.POW10 -> power(UnifiedReal.TEN, x)
            CalculatorFunction.SIN -> radians(x).sin()
            CalculatorFunction.COS -> radians(x).cos()
            CalculatorFunction.TAN -> radians(x).tan()
            CalculatorFunction.ASIN -> fromRadians(x.asin())
            CalculatorFunction.ACOS -> fromRadians(x.acos())
            CalculatorFunction.ATAN -> fromRadians(x.atan())
            CalculatorFunction.SINH -> exponential(x).subtract(exponential(x.negate())).divide(UnifiedReal.TWO)
            CalculatorFunction.COSH -> exponential(x).add(exponential(x.negate())).divide(UnifiedReal.TWO)
            CalculatorFunction.TANH -> if (x.definitelyZero()) x else UnifiedReal(x.crValue().tanh())
            CalculatorFunction.ASINH -> {
                val positive = absolute(x)
                val result = positive.add(positive.multiply(positive).add(UnifiedReal.ONE).sqrt()).ln()
                if (x.signum() < 0) result.negate() else result
            }

            CalculatorFunction.ACOSH -> {
                requireDomain(x.compareTo(UnifiedReal.ONE) >= 0)
                x.add(x.multiply(x).subtract(UnifiedReal.ONE).sqrt()).ln()
            }

            CalculatorFunction.ATANH -> {
                requireDomain(absolute(x).compareTo(UnifiedReal.ONE) < 0)
                UnifiedReal.ONE.add(x).divide(UnifiedReal.ONE.subtract(x)).ln().divide(UnifiedReal.TWO)
            }
        }
    }

    private fun radians(x: UnifiedReal) =
        if (angleUnit == AngleUnit.DEGREES) x.multiply(UnifiedReal.RADIANS_PER_DEGREE) else x

    private fun fromRadians(x: UnifiedReal) =
        if (angleUnit == AngleUnit.DEGREES) x.divide(UnifiedReal.RADIANS_PER_DEGREE) else x

    private fun absolute(x: UnifiedReal) = if (x.signum() < 0) x.negate() else x

    private fun nonNegative(x: UnifiedReal): UnifiedReal {
        if (x.signum() < 0) throw DomainProblem(EvaluationError.NEGATIVE_EVEN_ROOT)
        return x
    }

    private fun power(base: UnifiedReal, exponent: UnifiedReal): UnifiedReal {
        if (base.definitelyZero() && exponent.signum() < 0) throw UnifiedReal.ZeroDivisionException()
        val integer = exponent.bigIntegerValue()
        // A positive integer power of a near-zero base cannot overflow. Its exact sign may be undecidable.
        if (!base.isComparable(UnifiedReal.ZERO) && integer?.signum() == 1) {
            return base.pow(exponent)
        }
        if (!base.definitelyZero()) checkExponent(absolute(base).ln().divide(UnifiedReal.TEN.ln()).multiply(exponent))
        return if (integer != null) base.pow(exponent) else fractionalPower(base, exponent)
    }

    private fun fractionalPower(base: UnifiedReal, exponent: UnifiedReal): UnifiedReal {
        val fraction = exponent.boundedRationalValue() ?: return base.pow(exponent)
        val (numerator, denominator) = fraction.toNiceString().split('/').map { it.toBigInteger() }
        val negative = base.signum() < 0
        if (negative && !denominator.testBit(0)) throw DomainProblem(EvaluationError.NEGATIVE_EVEN_ROOT)
        val magnitude = if (negative) base.negate() else base
        val root = if (denominator.bitLength() < Int.SIZE_BITS) {
            BoundedRational.nthRoot(magnitude.boundedRationalValue(), denominator.toInt())
        } else null
        val result = if (root != null) UnifiedReal(root).pow(UnifiedReal(numerator)) else magnitude.pow(exponent)
        return if (negative && numerator.testBit(0)) result.negate() else result
    }

    private fun exponential(x: UnifiedReal): UnifiedReal {
        checkExponent(x.divide(UnifiedReal.TEN.ln()))
        return x.exp()
    }

    private fun checkExponent(exponent: UnifiedReal) {
        if (exponent.compareTo(UnifiedReal(-zeroResolution.toLong()), MAGNITUDE_PRECISION) < 0) {
            zeroResolution = MAX_DECIMAL_EXPONENT + APPROXIMATION_DIGITS
        }
        if (exponent.compareTo(MAX_EXPONENT, MAGNITUDE_PRECISION) > 0 ||
            exponent.compareTo(MAX_EXPONENT.negate(), MAGNITUDE_PRECISION) < 0
        ) {
            throw DomainProblem(EvaluationError.RESULT_TOO_LARGE)
        }
    }

    private fun logarithm(value: UnifiedReal): UnifiedReal {
        if (value.signum() <= 0) throw DomainProblem(EvaluationError.NONPOSITIVE_LOG)
        return value.ln()
    }

    private fun root(expression: Expr.Root, exponent: UnifiedReal? = null): UnifiedReal {
        val value = evaluate(expression.value)
        val degree = evaluate(expression.degree)
        val rooted = root(value, integer(degree, EvaluationError.INVALID_ROOT_DEGREE))
        return when {
            exponent == null -> rooted
            exponent.definitelyEquals(degree) -> value
            else -> power(rooted, exponent)
        }
    }

    private fun root(value: UnifiedReal, degree: Int): UnifiedReal {
        if (degree == 0) throw DomainProblem(EvaluationError.INVALID_ROOT_DEGREE)
        if (degree == Int.MIN_VALUE || kotlin.math.abs(degree) > MAX_DECIMAL_EXPONENT) {
            throw DomainProblem(EvaluationError.RESULT_TOO_LARGE)
        }
        val sign = value.signum()
        if (sign < 0 && degree % 2 == 0) {
            throw DomainProblem(EvaluationError.NEGATIVE_EVEN_ROOT)
        }
        if (sign == 0) return if (degree > 0) UnifiedReal.ZERO else throw UnifiedReal.ZeroDivisionException()
        val positive = if (sign < 0) value.negate() else value
        val positiveDegree = kotlin.math.abs(degree)
        val rationalRoot = BoundedRational.nthRoot(positive.boundedRationalValue(), positiveDegree)
        val rooted = when {
            rationalRoot != null -> UnifiedReal(rationalRoot)
            positiveDegree == 2 -> positive.sqrt()
            else -> positive.pow(UnifiedReal.ONE.divide(UnifiedReal(positiveDegree.toLong())))
        }
        val result = if (degree < 0) rooted.inverse() else rooted
        return if (sign < 0) result.negate() else result
    }

    private fun integer(value: UnifiedReal, error: EvaluationError): Int {
        val integer = value.bigIntegerValue()
            ?: throw DomainProblem(error)
        if (integer.bitLength() >= Int.SIZE_BITS) {
            throw DomainProblem(EvaluationError.RESULT_TOO_LARGE)
        }
        return integer.toInt()
    }

    private fun factorial(value: UnifiedReal): UnifiedReal {
        val number = integer(value, EvaluationError.INVALID_FACTORIAL)
        if (number < 0) throw DomainProblem(EvaluationError.INVALID_FACTORIAL)
        if (number > MAX_FACTORIAL) {
            throw DomainProblem(EvaluationError.RESULT_TOO_LARGE)
        }
        return value.fact()
    }

    private fun realDecimal(input: String): UnifiedReal {
        val value = BigDecimal(input).checkedMagnitude()
        val scale = value.scale()
        if (kotlin.math.abs(scale.toLong()) > MAX_DECIMAL_EXPONENT) {
            throw DomainProblem(EvaluationError.RESULT_TOO_LARGE)
        }
        return if (scale >= 0) UnifiedReal(BoundedRational(value.unscaledValue(), BigInteger.TEN.pow(scale)))
        else UnifiedReal(value.unscaledValue().multiply(BigInteger.TEN.pow(-scale)))
    }

    private fun requireDomain(condition: Boolean) {
        if (!condition) throw DomainProblem(EvaluationError.DOMAIN)
    }

    private companion object {
        const val MAX_FACTORIAL = 10_000
        const val MAGNITUDE_PRECISION = -32
        val HUNDRED = UnifiedReal(100)
        val MAX_EXPONENT = UnifiedReal(MAX_DECIMAL_EXPONENT.toLong())
    }
}

private sealed interface Expr {
    data class Number(val value: String) : Expr

    data class Constant(val name: ConstantName) : Expr

    data class Negate(val value: Expr) : Expr

    data class Binary(
        val left: Expr,
        val operator: BinaryOperator,
        val rightStart: Int,
        val right: Expr,
    ) : Expr

    data class Percent(val value: Expr) : Expr

    data class Factorial(val value: Expr) : Expr

    data class Function(
        val function: CalculatorFunction,
        val argument: Expr,
    ) : Expr

    data class Root(
        val value: Expr,
        val degree: Expr,
    ) : Expr

    data class Group(val value: Expr) : Expr
}

private enum class ConstantName {
    PI,
    E,
}

private enum class BinaryOperator(val symbol: String) {
    ADD("+"),
    SUBTRACT("−"),
    MULTIPLY("×"),
    DIVIDE("÷"),
    POWER("^"),
}

enum class CalculatorFunction(val inputName: String, val prefix: String = inputName) {
    SQRT("sqrt", "√"),
    CBRT("cbrt", "∛"),
    ABS("abs"),
    LN("ln"),
    LOG("log"),
    LOG2("log2", "log₂"),
    EXP("exp", "(e^"),
    POW10("pow10", "(10^"),
    SIN("sin"),
    COS("cos"),
    TAN("tan"),
    ASIN("asin", "sin⁻¹"),
    ACOS("acos", "cos⁻¹"),
    ATAN("atan", "tan⁻¹"),
    SINH("sinh"),
    COSH("cosh"),
    TANH("tanh"),
    ASINH("asinh", "sinh⁻¹"),
    ACOSH("acosh", "cosh⁻¹"),
    ATANH("atanh", "tanh⁻¹"),
}

private fun Expr.asOperand(source: String): String {
    if (percentValueOrNull() == null) return source
    val percent = source.lastIndexOf('%')
    return source.replaceRange(percent..percent, "÷100")
}

private fun Expr.ungrouped(): Expr = if (this is Expr.Group) value.ungrouped() else this

private val Expr.squareRootArgument: Expr?
    get() = if (this is Expr.Function && function == CalculatorFunction.SQRT) argument else null

private fun Expr.percentValueOrNull(): Expr? = when (this) {
    is Expr.Percent -> value
    is Expr.Negate -> value.percentValueOrNull()?.let { Expr.Negate(it) }
    is Expr.Group -> value.percentValueOrNull()
    else -> null
}

private class Parser(private val tokens: List<Token>) {
    private var index = 0

    fun parse(): Expr {
        val result = parseAddition()
        if (current !is Token.End) {
            throw ParseProblem(false)
        }
        return result
    }

    private fun parseAddition(): Expr {
        var result = parseMultiplication()
        while (true) {
            result = when (current) {
                Token.Plus -> {
                    advance()
                    Expr.Binary(result, BinaryOperator.ADD, index, parseMultiplication())
                }

                Token.Minus -> {
                    advance()
                    Expr.Binary(result, BinaryOperator.SUBTRACT, index, parseMultiplication())
                }

                else -> return result
            }
        }
    }

    private fun parseMultiplication(): Expr {
        var result = parseUnary()
        while (true) {
            result = when {
                current is Token.Multiply -> {
                    advance()
                    Expr.Binary(result, BinaryOperator.MULTIPLY, index, parseUnary())
                }

                current is Token.Divide -> {
                    advance()
                    Expr.Binary(result, BinaryOperator.DIVIDE, index, parseUnary())
                }

                current.startsPrimary() && !(current is Token.Number && tokens[index - 1] is Token.Number) -> {
                    Expr.Binary(result, BinaryOperator.MULTIPLY, index, parseUnary())
                }

                else -> return result
            }
        }
    }

    private fun parseUnary(): Expr = when (current) {
        Token.Plus -> {
            advance()
            parseUnary()
        }

        Token.Minus -> {
            advance()
            Expr.Negate(parseUnary())
        }

        else -> parsePower()
    }

    private fun parsePower(): Expr {
        val base = parsePostfix()
        if (current !is Token.Power) return base
        advance()
        return Expr.Binary(base, BinaryOperator.POWER, index, parseUnary())
    }

    private fun parsePostfix(): Expr {
        var result = parsePrimary()
        while (true) {
            result = when (current) {
                Token.Percent -> {
                    advance()
                    Expr.Percent(result)
                }

                Token.Factorial -> {
                    advance()
                    Expr.Factorial(result)
                }

                Token.Square -> {
                    advance()
                    Expr.Binary(result, BinaryOperator.POWER, index, Expr.Number("2"))
                }

                Token.Cube -> {
                    advance()
                    Expr.Binary(result, BinaryOperator.POWER, index, Expr.Number("3"))
                }

                else -> return result
            }
        }
    }

    private fun parsePrimary(): Expr = when (val token = current) {
        is Token.Number -> {
            advance()
            if (token.value == ".") throw ParseProblem(true)
            Expr.Number(token.value)
        }

        is Token.Identifier -> parseIdentifier(token.value)
        Token.LeftParenthesis -> {
            advance()
            val expression = parseAddition()
            closeParenthesis()
            Expr.Group(expression)
        }

        is Token.End -> throw ParseProblem(true)
        else -> throw ParseProblem(false)
    }

    private fun parseIdentifier(rawName: String): Expr {
        advance()
        val name = rawName.lowercase()
        if (name == "π" || name == "pi") return Expr.Constant(ConstantName.PI)
        if (name == "e") return Expr.Constant(ConstantName.E)
        if (name == "root") return parseRoot()

        val function = CalculatorFunction.entries.firstOrNull { it.inputName == name || it.prefix == name }
            ?: throw ParseProblem(false)
        if (current !is Token.LeftParenthesis) {
            if (function == CalculatorFunction.SQRT || function == CalculatorFunction.CBRT) {
                return Expr.Function(function, parseUnary())
            }
            throw ParseProblem(current is Token.End)
        }
        advance()
        val argument = parseAddition()
        closeParenthesis()
        return Expr.Function(function, argument)
    }

    private fun parseRoot(): Expr {
        if (current !is Token.LeftParenthesis) {
            throw ParseProblem(current is Token.End)
        }
        advance()
        if (current is Token.End || current is Token.ArgumentSeparator) {
            throw ParseProblem(true)
        }
        val value = parseAddition()
        if (current !is Token.ArgumentSeparator) {
            throw ParseProblem(current is Token.End)
        }
        advance()
        if (current is Token.End || current is Token.RightParenthesis) {
            throw ParseProblem(true)
        }
        val degree = parseAddition()
        closeParenthesis()
        return when (degree) {
            Expr.Number("2") -> Expr.Function(CalculatorFunction.SQRT, value)
            Expr.Number("3") -> Expr.Function(CalculatorFunction.CBRT, value)
            else -> Expr.Root(value, degree)
        }
    }

    private fun closeParenthesis() {
        if (current !is Token.RightParenthesis) throw ParseProblem(current is Token.End)
        advance()
    }

    private fun advance() {
        if (index < tokens.lastIndex) index++
    }

    private val current: Token
        get() = tokens[index]
}

private class Lexer(private val input: String) {
    private var index = 0

    fun tokens(starts: MutableList<Int>? = null): List<Token> = buildList {
        while (index < input.length) {
            checkEvaluationInterrupted()
            val character = input[index]
            if (character.isWhitespace()) {
                index++
                continue
            }
            starts?.add(index)
            when {
                character.isDigit() || character == '.' -> add(number())
                character.isLetter() || character == 'π' || character == '√' || character == '∛' -> {
                    add(identifier())
                }

                else -> {
                    add(character.symbolToken())
                    index++
                }
            }
        }
        add(Token.End)
    }

    private fun number(): Token.Number {
        val start = index
        var decimalSeen = false
        while (index < input.length) {
            val character = input[index]
            when {
                character.isDigit() -> index++
                character == '.' && !decimalSeen -> {
                    decimalSeen = true
                    index++
                }

                else -> break
            }
        }

        if (index < input.length && input[index] == '.') {
            throw ParseProblem(false)
        }

        if (index < input.length && (input[index] == 'e' || input[index] == 'E')) {
            var exponentEnd = index + 1
            if (
                exponentEnd < input.length &&
                input[exponentEnd] in charArrayOf('+', '-', '−')
            ) {
                exponentEnd++
            }
            val exponentStart = exponentEnd
            while (exponentEnd < input.length && input[exponentEnd].isDigit()) exponentEnd++
            if (exponentEnd > exponentStart) {
                index = exponentEnd
            } else if (input[index] == 'E') {
                throw ParseProblem(exponentEnd == input.length)
            }
        }

        return Token.Number(input.substring(start, index).replace('−', '-'))
    }

    private fun identifier(): Token.Identifier {
        if (input[index] in "π√∛") return Token.Identifier(input[index++].toString())
        val start = index
        while (
            index < input.length &&
            (input[index].isLetterOrDigit() || input[index] in charArrayOf('₂', '⁻', '¹'))
        ) {
            index++
        }
        return Token.Identifier(input.substring(start, index))
    }
}

private fun Char.symbolToken(): Token = when (this) {
    '+' -> Token.Plus
    '-', '−' -> Token.Minus
    '*', '×' -> Token.Multiply
    '/', '÷' -> Token.Divide
    '^' -> Token.Power
    '%' -> Token.Percent
    '!' -> Token.Factorial
    ',', ';' -> Token.ArgumentSeparator
    '²' -> Token.Square
    '³' -> Token.Cube
    '(' -> Token.LeftParenthesis
    ')' -> Token.RightParenthesis
    else -> throw ParseProblem(false)
}

private sealed interface Token {
    data class Number(val value: String) : Token
    data class Identifier(val value: String) : Token
    data object Plus : Token
    data object Minus : Token
    data object Multiply : Token
    data object Divide : Token
    data object Power : Token
    data object Percent : Token
    data object Factorial : Token
    data object ArgumentSeparator : Token
    data object Square : Token
    data object Cube : Token
    data object LeftParenthesis : Token
    data object RightParenthesis : Token
    data object End : Token
}

private fun Token.startsPrimary(): Boolean {
    return this is Token.Number || this is Token.Identifier || this is Token.LeftParenthesis
}

private class ParseProblem(val incomplete: Boolean) : IllegalArgumentException()

private class DomainProblem(val error: EvaluationError) : ArithmeticException()

internal fun BigDecimal.toCanonicalNumber(): String {
    if (compareTo(BigDecimal.ZERO) == 0) return "0"
    val normalized = stripTrailingZeros()
    val exponent = normalized.precision() - normalized.scale() - 1
    return if (exponent in MIN_PLAIN_EXPONENT..MAX_PLAIN_EXPONENT) {
        normalized.toPlainString()
    } else {
        normalized.toString()
    }
}

private const val MAX_DECIMAL_EXPONENT = 10_000
private const val APPROXIMATION_DIGITS = 40
private const val MIN_PLAIN_EXPONENT = -12
private const val MAX_PLAIN_EXPONENT = 20

private fun checkEvaluationInterrupted() = EvaluationControl.check()

internal fun BigDecimal.checkedMagnitude(): BigDecimal {
    if (signum() != 0 && kotlin.math.abs(precision().toLong() - scale() - 1) > MAX_DECIMAL_EXPONENT) {
        throw DomainProblem(EvaluationError.RESULT_TOO_LARGE)
    }
    return this
}

private fun Expr.inAngleUnit(unit: AngleUnit): String = when (this) {
    is Expr.Number -> value
    is Expr.Constant -> if (name == ConstantName.PI) "π" else "e"
    is Expr.Negate -> "−(${value.inAngleUnit(unit)})"
    is Expr.Binary -> "(${left.inAngleUnit(unit)}${operator.symbol}${right.inAngleUnit(unit)})"
    is Expr.Percent -> "(${value.inAngleUnit(unit)})%"
    is Expr.Factorial -> "(${value.inAngleUnit(unit)})!"
    is Expr.Root -> "root(${value.inAngleUnit(unit)};${degree.inAngleUnit(unit)})"
    is Expr.Group -> "(${value.inAngleUnit(unit)})"
    is Expr.Function -> {
        val argument = argument.inAngleUnit(unit)
        val factor = if (unit == AngleUnit.RADIANS) "π÷180" else "180÷π"
        val inverseFactor = if (unit == AngleUnit.RADIANS) "180÷π" else "π÷180"
        when (function) {
            CalculatorFunction.SIN, CalculatorFunction.COS, CalculatorFunction.TAN ->
                "${function.inputName}(($argument)×($factor))"

            CalculatorFunction.ASIN, CalculatorFunction.ACOS, CalculatorFunction.ATAN ->
                "(${function.inputName}($argument)×($inverseFactor))"

            else -> "${function.inputName}($argument)"
        }
    }
}
