package com.mono.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow

fun webSearch(ctx: Context, query: String) {
    startSafe(
        ctx,
        Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=" + Uri.encode(query.trim()))
        )
    )
}

/** Tiny calculator for the search bar: + - * / x ^ and brackets. Returns null if not maths. */
object Calc {

    private class Parser(val s: String) {
        var i = 0

        fun peek(): Char = if (i < s.length) s[i] else '\u0000'

        fun skip() {
            while (peek() == ' ') i++
        }

        fun expr(): Double {
            var v = term()
            while (true) {
                skip()
                when (peek()) {
                    '+' -> { i++; v += term() }
                    '-' -> { i++; v -= term() }
                    else -> return v
                }
            }
        }

        fun term(): Double {
            var v = power()
            while (true) {
                skip()
                when (peek()) {
                    '*', 'x', 'X', '×' -> { i++; v *= power() }
                    '/', '÷' -> { i++; v /= power() }
                    else -> return v
                }
            }
        }

        fun power(): Double {
            val base = unary()
            skip()
            if (peek() == '^') {
                i++
                return base.pow(power())
            }
            return base
        }

        fun unary(): Double {
            skip()
            return when (peek()) {
                '-' -> { i++; -unary() }
                '+' -> { i++; unary() }
                else -> atom()
            }
        }

        fun atom(): Double {
            skip()
            if (peek() == '(') {
                i++
                val v = expr()
                skip()
                if (peek() != ')') throw IllegalArgumentException("missing )")
                i++
                return v
            }
            val start = i
            while (peek().isDigit() || peek() == '.') i++
            if (start == i) throw IllegalArgumentException("number expected")
            return s.substring(start, i).toDouble()
        }
    }

    fun eval(input: String): String? {
        val src = input.trim()
        if (src.isEmpty() || src.none { it.isDigit() }) return null
        if (src.none { it in "+-*/x×÷^(" }) return null
        return runCatching {
            val p = Parser(src)
            val v = p.expr()
            p.skip()
            if (p.i != src.length || !v.isFinite()) {
                null
            } else {
                BigDecimal(v).setScale(8, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            }
        }.getOrNull()
    }
}
