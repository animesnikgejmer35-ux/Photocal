package com.photocalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PhotoCalcApp() }
    }
}

@Composable
private fun PhotoCalcApp() {
    var expression by remember { mutableStateOf("0") }
    var result by remember { mutableStateOf("0") }
    var scientific by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(listOf<String>()) }

    fun press(key: String) {
        when (key) {
            "AC" -> { expression = "0"; result = "0" }
            "DEL" -> expression = expression.dropLast(1).ifEmpty { "0" }
            "=" -> runCatching { evaluate(expression).toString() }
                .onSuccess { result = it; history = (listOf("$expression = $it") + history).take(30) }
                .onFailure { result = "Ошибка" }
            else -> expression = if (expression == "0" && key !in listOf(".", "+", "-", "×", "÷")) key
                else expression + key
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF9B8CFF),
        background = Color(0xFF101116),
        surface = Color(0xFF191B23)
    )) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("PhotoCalc", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("Умный научный калькулятор", color = Color.LightGray, fontSize = 12.sp)
                }
                IconButton(onClick = { /* Camera/OCR is a planned module. */ }) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Сканировать пример", tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(expression, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = 27.sp, color = Color.LightGray)
            Text(result, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = 42.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { scientific = !scientific }) {
                    Text(if (scientific) "Обычный режим" else "Научный режим")
                }
            }
            if (scientific) {
                KeyGrid(listOf(
                    listOf("sin(", "cos(", "tan(", "√("),
                    listOf("log(", "ln(", "^", "π"),
                    listOf("(", ")", "e", "DEL")
                ), ::press)
            }
            Spacer(Modifier.height(8.dp))
            KeyGrid(listOf(
                listOf("AC", "(", ")", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "DEL", "=")
            ), ::press)
            Spacer(Modifier.height(16.dp))
            Text("История", fontWeight = FontWeight.SemiBold, color = Color.LightGray)
            LazyColumn {
                items(history) { item ->
                    Text(item, modifier = Modifier.fillMaxWidth().clickable {
                        expression = item.substringBefore(" = ")
                    }.padding(vertical = 7.dp), color = Color(0xFFB8B8C5))
                }
            }
        }
    }
}

@Composable
private fun KeyGrid(rows: List<List<String>>, onKey: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { key ->
                    val accent = key in listOf("=", "+", "-", "×", "÷", "AC")
                    Surface(
                        modifier = Modifier.weight(1f).height(57.dp).clickable { onKey(key) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (accent) Color(0xFF302B49) else Color(0xFF20232D)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(key, fontSize = 19.sp, fontWeight = FontWeight.Medium,
                                color = if (key == "=") Color(0xFFB8ACFF) else Color.White)
                        }
                    }
                }
            }
        }
    }
}

private fun evaluate(source: String): Double {
    val s = source.replace("×", "*").replace("÷", "/").replace("π", "pi")
    return Parser(s).parse()
}

private class Parser(private val input: String) {
    private var pos = 0
    private fun skip() { while (pos < input.length && input[pos].isWhitespace()) pos++ }
    private fun eat(c: Char): Boolean { skip(); if (pos < input.length && input[pos] == c) { pos++; return true }; return false }
    fun parse(): Double { val value = expression(); skip(); require(pos == input.length) { "Unexpected input" }; return value }
    private fun expression(): Double {
        var x = term()
        while (true) x = when { eat('+') -> x + term(); eat('-') -> x - term(); else -> return x }
    }
    private fun term(): Double {
        var x = power()
        while (true) x = when { eat('*') -> x * power(); eat('/') -> x / power(); else -> return x }
    }
    private fun power(): Double {
        var x = unary()
        if (eat('^')) x = x.pow(power())
        return x
    }
    private fun unary(): Double {
        if (eat('+')) return unary()
        if (eat('-')) return -unary()
        return primary()
    }
    private fun primary(): Double {
        skip()
        if (eat('(')) { val x = expression(); require(eat(')')); return x }
        if (pos < input.length && input[pos].isDigit() || pos < input.length && input[pos] == '.') {
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
            return input.substring(start, pos).toDouble()
        }
        val start = pos
        while (pos < input.length && input[pos].isLetter()) pos++
        val name = input.substring(start, pos)
        if (name == "pi") return Math.PI
        if (name == "e") return Math.E
        require(name.isNotEmpty()) { "Expected value" }
        require(eat('(')) { "Function needs parentheses" }
        val x = expression(); require(eat(')'))
        return when (name) {
            "sin" -> sin(Math.toRadians(x))
            "cos" -> cos(Math.toRadians(x))
            "tan" -> tan(Math.toRadians(x))
            "log" -> log10(x)
            "ln" -> ln(x)
            "sqrt" -> sqrt(x)
            else -> error("Unknown function: $name")
        }
    }
}
