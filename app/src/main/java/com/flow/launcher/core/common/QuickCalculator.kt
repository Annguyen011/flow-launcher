package com.flow.launcher.core.common

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Pure-Kotlin, zero-dependency, safe arithmetic evaluator for Universal Search.
 * Supports +, -, *, /, %, parentheses, and decimals (e.g., "25*4+10", "(120+80)/4", "200*15%").
 * Returns null if the input is not a valid arithmetic expression.
 */
object QuickCalculator {

    private val HAS_OPERATOR = Regex("[+\\-*/×÷%]")

    fun evaluate(rawInput: String): String? {
        val cleaned = rawInput.trim()
            .replace('×', '*')
            .replace('÷', '/')
            .replace(',', '.')
            .replace(" ", "")
        if (cleaned.length < 2 || cleaned.length > 64) return null
        if (!HAS_OPERATOR.containsMatchIn(cleaned)) return null
        if (cleaned.any { it !in "0123456789.+-*/()%" }) return null

        val parser = Parser(cleaned)
        val value = runCatching { parser.parseExpression() }.getOrNull() ?: return null
        if (!parser.isAtEnd() || !value.isFinite()) return null

        val rounded = value.roundToLong()
        return if (abs(value - rounded) < 1e-9) {
            rounded.toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    private class Parser(private val s: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= s.length

        fun parseExpression(): Double {
            var left = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; left += parseTerm() }
                    '-' -> { pos++; left -= parseTerm() }
                    else -> break
                }
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parseUnary()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; left *= parseUnary() }
                    '/' -> {
                        pos++
                        val right = parseUnary()
                        if (right == 0.0) error("Division by zero")
                        left /= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            if (pos < s.length && s[pos] == '-') {
                pos++
                return -parseUnary()
            }
            if (pos < s.length && s[pos] == '+') {
                pos++
                return parseUnary()
            }
            var value = parsePrimary()
            if (pos < s.length && s[pos] == '%') {
                pos++
                value /= 100.0
            }
            return value
        }

        private fun parsePrimary(): Double {
            if (pos < s.length && s[pos] == '(') {
                pos++
                val v = parseExpression()
                if (pos >= s.length || s[pos] != ')') error("Missing ')'")
                pos++
                return v
            }
            val start = pos
            var dotSeen = false
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) {
                if (s[pos] == '.') {
                    if (dotSeen) error("Invalid decimal")
                    dotSeen = true
                }
                pos++
            }
            if (start == pos) error("Expected number")
            return s.substring(start, pos).toDouble()
        }
    }
}
