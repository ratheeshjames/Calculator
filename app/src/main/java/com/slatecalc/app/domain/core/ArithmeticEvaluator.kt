package com.slatecalc.app.domain.core

import com.slatecalc.app.domain.model.CalcHistoryEntry
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

const val MAX_EXPRESSION_LENGTH: Int = 256
const val MAX_HISTORY_ENTRIES: Int = 50

enum class ArithmeticError {
    DIV_BY_ZERO,
    DOMAIN_ERROR,
    OVERFLOW,
    SYNTAX_ERROR,
}

data class ArithmeticResult(
    val ok: Boolean,
    val value: String? = null,
    val error: ArithmeticError? = null,
)

private sealed interface Token {
    data class Number(val value: Double) : Token
    data class Operator(val symbol: String, val precedence: Int, val rightAssociative: Boolean) : Token
    data class Function(val name: String) : Token
    data object LeftParen : Token
    data object RightParen : Token
}

/**
 * Pure Shunting-Yard arithmetic evaluator with zero dynamic code evaluation and zero Android imports.
 */
fun evaluateArithmetic(
    expression: String,
    isDegreeMode: Boolean = true,
): ArithmeticResult {
    val sanitized = expression
        .trim()
        .take(MAX_EXPRESSION_LENGTH)
        .replace('×', '*')
        .replace('÷', '/')
        .replace('−', '-')
        .replace(',', '.')

    if (sanitized.isEmpty()) {
        return ArithmeticResult(ok = true, value = "0", error = null)
    }

    val tokens = tokenize(sanitized)
        ?: return ArithmeticResult(ok = false, error = ArithmeticError.SYNTAX_ERROR)

    val rpn = toRpn(tokens)
        ?: return ArithmeticResult(ok = false, error = ArithmeticError.SYNTAX_ERROR)

    return evaluateRpn(rpn, isDegreeMode)
}

/**
 * Appends text to the calculator buffer enforcing the 256-character cap.
 */
fun appendExpressionBuffer(current: String, token: String): String {
    if (token.isEmpty()) return current
    val combined = current + token
    return if (combined.length > MAX_EXPRESSION_LENGTH) {
        current
    } else {
        combined
    }
}

/**
 * Prepends a new history entry and trims strictly to [MAX_HISTORY_ENTRIES] (FIFO eviction of oldest).
 */
fun appendHistoryFifo(
    history: List<CalcHistoryEntry>,
    entry: CalcHistoryEntry,
): List<CalcHistoryEntry> = (listOf(entry) + history).take(MAX_HISTORY_ENTRIES)

private fun tokenize(input: String): List<Token>? {
    val tokens = mutableListOf<Token>()
    var i = 0
    val len = input.length

    while (i < len) {
        val ch = input[i]
        when {
            ch.isWhitespace() -> i++

            ch.isDigit() || ch == '.' -> {
                val start = i
                var dotSeen = false
                while (i < len && (input[i].isDigit() || input[i] == '.')) {
                    if (input[i] == '.') {
                        if (dotSeen) return null
                        dotSeen = true
                    }
                    i++
                }
                val numStr = input.substring(start, i)
                val parsed = numStr.toDoubleOrNull() ?: return null
                tokens += Token.Number(parsed)
            }

            ch.isLetter() -> {
                val start = i
                while (i < len && input[i].isLetter()) i++
                val name = input.substring(start, i).lowercase()
                if (name !in SUPPORTED_FUNCTIONS) return null
                tokens += Token.Function(name)
            }

            ch == '(' -> {
                val prev = tokens.lastOrNull()
                if (prev is Token.Number || prev is Token.RightParen) {
                    tokens += Token.Operator("*", precedence = 2, rightAssociative = false)
                }
                tokens += Token.LeftParen
                i++
            }

            ch == ')' -> {
                tokens += Token.RightParen
                i++
            }

            ch == '%' -> {
                tokens += Token.Operator("%", precedence = 4, rightAssociative = false)
                i++
            }

            ch == '^' -> {
                tokens += Token.Operator("^", precedence = 3, rightAssociative = true)
                i++
            }

            ch == '*' || ch == '/' -> {
                tokens += Token.Operator(ch.toString(), precedence = 2, rightAssociative = false)
                i++
            }

            ch == '+' || ch == '-' -> {
                val prev = tokens.lastOrNull()
                val isUnary = prev == null || prev is Token.Operator && prev.symbol != "%" ||
                    prev is Token.LeftParen || prev is Token.Function
                if (isUnary) {
                    if (ch == '-') {
                        tokens += Token.Operator("u-", precedence = 4, rightAssociative = true)
                    }
                } else {
                    tokens += Token.Operator(ch.toString(), precedence = 1, rightAssociative = false)
                }
                i++
            }

            else -> return null
        }
    }

    return tokens
}

private fun toRpn(tokens: List<Token>): List<Token>? {
    val output = mutableListOf<Token>()
    val stack = ArrayDeque<Token>()

    for (token in tokens) {
        when (token) {
            is Token.Number -> output += token
            is Token.Function -> stack.addLast(token)
            is Token.LeftParen -> stack.addLast(token)
            is Token.RightParen -> {
                var matched = false
                while (stack.isNotEmpty()) {
                    val top = stack.removeLast()
                    if (top is Token.LeftParen) {
                        matched = true
                        break
                    }
                    output += top
                }
                if (!matched) return null
                if (stack.isNotEmpty() && stack.last() is Token.Function) {
                    output += stack.removeLast()
                }
            }
            is Token.Operator -> {
                while (stack.isNotEmpty()) {
                    val top = stack.last()
                    if (top is Token.Operator) {
                        val shouldPop = if (token.rightAssociative) {
                            top.precedence > token.precedence
                        } else {
                            top.precedence >= token.precedence
                        }
                        if (shouldPop) {
                            output += stack.removeLast()
                            continue
                        }
                    }
                    break
                }
                stack.addLast(token)
            }
        }
    }

    while (stack.isNotEmpty()) {
        val top = stack.removeLast()
        if (top is Token.LeftParen || top is Token.RightParen) return null
        output += top
    }

    return output
}

private fun evaluateRpn(rpn: List<Token>, isDegreeMode: Boolean): ArithmeticResult {
    val stack = ArrayDeque<Double>()

    for (token in rpn) {
        when (token) {
            is Token.Number -> stack.addLast(token.value)

            is Token.Operator -> {
                when (token.symbol) {
                    "u-" -> {
                        if (stack.isEmpty()) return ArithmeticResult(false, error = ArithmeticError.SYNTAX_ERROR)
                        stack.addLast(-stack.removeLast())
                    }
                    "%" -> {
                        if (stack.isEmpty()) return ArithmeticResult(false, error = ArithmeticError.SYNTAX_ERROR)
                        stack.addLast(stack.removeLast() / 100.0)
                    }
                    else -> {
                        if (stack.size < 2) return ArithmeticResult(false, error = ArithmeticError.SYNTAX_ERROR)
                        val right = stack.removeLast()
                        val left = stack.removeLast()
                        val res = when (token.symbol) {
                            "+" -> left + right
                            "-" -> left - right
                            "*" -> left * right
                            "/" -> {
                                if (right == 0.0) {
                                    return ArithmeticResult(false, error = ArithmeticError.DIV_BY_ZERO)
                                }
                                left / right
                            }
                            "^" -> {
                                if (left < 0.0 && right != kotlin.math.floor(right)) {
                                    return ArithmeticResult(false, error = ArithmeticError.DOMAIN_ERROR)
                                }
                                if (left == 0.0 && right < 0.0) {
                                    return ArithmeticResult(false, error = ArithmeticError.DIV_BY_ZERO)
                                }
                                left.pow(right)
                            }
                            else -> return ArithmeticResult(false, error = ArithmeticError.SYNTAX_ERROR)
                        }
                        if (res.isNaN()) return ArithmeticResult(false, error = ArithmeticError.DOMAIN_ERROR)
                        if (res.isInfinite()) return ArithmeticResult(false, error = ArithmeticError.OVERFLOW)
                        stack.addLast(res)
                    }
                }
            }

            is Token.Function -> {
                if (stack.isEmpty()) return ArithmeticResult(false, error = ArithmeticError.SYNTAX_ERROR)
                val arg = stack.removeLast()
                val angle = if (isDegreeMode) Math.toRadians(arg) else arg
                val res = when (token.name) {
                    "sqrt" -> {
                        if (arg < 0.0) return ArithmeticResult(false, error = ArithmeticError.DOMAIN_ERROR)
                        sqrt(arg)
                    }
                    "sin" -> sin(angle)
                    "cos" -> cos(angle)
                    "tan" -> {
                        val c = cos(angle)
                        if (kotlin.math.abs(c) < 1e-12) {
                            return ArithmeticResult(false, error = ArithmeticError.DOMAIN_ERROR)
                        }
                        tan(angle)
                    }
                    "log" -> {
                        if (arg <= 0.0) return ArithmeticResult(false, error = ArithmeticError.DOMAIN_ERROR)
                        log10(arg)
                    }
                    "ln" -> {
                        if (arg <= 0.0) return ArithmeticResult(false, error = ArithmeticError.DOMAIN_ERROR)
                        ln(arg)
                    }
                    else -> return ArithmeticResult(false, error = ArithmeticError.SYNTAX_ERROR)
                }
                if (res.isNaN()) return ArithmeticResult(false, error = ArithmeticError.DOMAIN_ERROR)
                if (res.isInfinite()) return ArithmeticResult(false, error = ArithmeticError.OVERFLOW)
                stack.addLast(res)
            }

            Token.LeftParen,
            Token.RightParen -> return ArithmeticResult(false, error = ArithmeticError.SYNTAX_ERROR)
        }
    }

    if (stack.size != 1) {
        return ArithmeticResult(false, error = ArithmeticError.SYNTAX_ERROR)
    }

    val finalValue = stack.removeLast()
    if (finalValue.isNaN()) return ArithmeticResult(false, error = ArithmeticError.DOMAIN_ERROR)
    if (finalValue.isInfinite()) return ArithmeticResult(false, error = ArithmeticError.OVERFLOW)

    val cleaned = if (kotlin.math.abs(finalValue) < 1e-15) 0.0 else finalValue
    return ArithmeticResult(ok = true, value = formatSignificantDigits(cleaned), error = null)
}

private fun formatSignificantDigits(value: Double): String {
    if (value == 0.0) return "0"
    val rounded = BigDecimal.valueOf(value)
        .round(MathContext(10, RoundingMode.HALF_UP))
        .stripTrailingZeros()
    val absVal = kotlin.math.abs(rounded.toDouble())
    return if (absVal >= 1e10 || absVal < 1e-6) {
        rounded.toString()
    } else {
        rounded.toPlainString()
    }
}

private val SUPPORTED_FUNCTIONS = setOf("sqrt", "sin", "cos", "tan", "log", "ln")
