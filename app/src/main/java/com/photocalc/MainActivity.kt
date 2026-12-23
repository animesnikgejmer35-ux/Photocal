package com.photocalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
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
            "=" -> runCatching { evaluate(expression) }
                .onSuccess { value ->
                    result = formatResult(value)
                    history = (listOf("$expression = $result") + history).distinct().take(40)
                }
                .onFailure { result = "Ошибка в выражении" }
            else -> {
                val token = if (key == "√(") "sqrt(" else key
                expression = if (expression == "0" && token !in listOf(".", "+", "-", "×", "÷", "%"))
                    token else expression + token
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFFAA9BFF),
        background = Color(0xFF101116),
        surface = Color(0xFF1B1D26)
    )) {
        Column(
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("PhotoCalc", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("Научный калькулятор", color = Color.LightGray, fontSize = 12.sp)
                }
                IconButton(onClick = { result = "Распознавание с камеры — следующий этап разработки" }) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Камера", tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(expression, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End,
                fontSize = 26.sp, color = Color.LightGray, maxLines = 3)
            Text(result, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End,
                fontSize = 38.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { scientific = !scientific }) {
                    Text(if (scientific) "Обычный режим" else "Научный режим")
                }
            }
            if (scientific) {
                KeyGrid(listOf(
                    listOf("sin(", "cos(", "tan(", "√("),
                    listOf("log(", "ln(", "^", "%"),
                    listOf("(", ")", "π", "e"),
                    listOf("7", "8", "9", "DEL")
                ), ::press)
                Spacer(Modifier.height(9.dp))
            }
            KeyGrid(listOf(
                listOf("AC", "(", ")", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "%", "=")
            ), ::press)
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("История", fontWeight = FontWeight.SemiBold, color = Color.LightGray,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = { history = emptyList() }) { Text("Очистить") }
            }
            history.forEach { item ->
                Text(item, modifier = Modifier.fillMaxWidth().clickable {
                    expression = item.substringBefore(" = ")
                    result = "0"
                }.padding(vertical = 7.dp), color = Color(0xFFB8B8C5), fontSize = 14.sp)
            }
            if (history.isEmpty()) Text("Здесь появятся последние вычисления",
                color = Color.Gray, fontSize = 12.sp)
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
                        modifier = Modifier.weight(1f).height(55.dp).clickable { onKey(key) },
                        shape = RoundedCornerShape(17.dp),
                        color = if (accent) Color(0xFF302B49) else Color(0xFF20232D)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(key, fontSize = 18.sp, fontWeight = FontWeight.Medium,
                                color = if (key == "=") Color(0xFFB8ACFF) else Color.White)
                        }
                    }
                }
            }
        }
    }
}

private fun formatResult(value: Double): String {
    require(value.isFinite()) { "Result is not finite" }
    if (value == 0.0) return "0"
    return if (abs(value) < 1e12 && value == value.toLong().toDouble())
        value.toLong().toString()
    else String.format(java.util.Locale.US, "%.10g", value)
}

private fun evaluate(source: String): Double {
    val normalized = source.replace("×", "*").replace("÷", "/").replace("π", "pi")
    return Parser(normalized).parse()
}

private class Parser(private val input: String) {
    private var pos = 0
    private fun skip() { while (pos < input.length && input[pos].isWhitespace()) pos++ }
    private fun eat(c: Char): Boolean {
        skip()
        if (pos < input.length && input[pos] == c) { pos++; return true }
        return false
    }
    fun parse(): Double {
        val value = expression()
        skip()
        require(pos == input.length) { "Лишние символы" }
        require(value.isFinite()) { "Результат не определён" }
        return value
    }
    private fun expression(): Double {
        var x = term()
        while (true) x = when {
            eat('+') -> x + term()
            eat('-') -> x - term()
            else -> return x
        }
    }
    private fun term(): Double {
        var x = power()
        while (true) x = when {
            eat('*') -> x * power()
            eat('/') -> x / power()
            else -> return x
        }
    }
    private fun power(): Double {
        val x = unary()
        return if (eat('^')) x.pow(power()) else x
    }
    private fun unary(): Double {
        if (eat('+')) return unary()
        if (eat('-')) return -unary()
        var value = primary()
        while (eat('%')) value /= 100.0
        return value
    }
    private fun primary(): Double {
        skip()
        if (eat('(')) {
            val x = expression()
            require(eat(')')) { "Не закрыта скобка" }
            return x
        }
        if (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
            return input.substring(start, pos).toDouble()
        }
        val start = pos
        while (pos < input.length && input[pos].isLetter()) pos++
        val name = input.substring(start, pos)
        if (name == "pi") return Math.PI
        if (name == "e") return Math.E
        require(name.isNotEmpty()) { "Ожидалось число" }
        require(eat('(')) { "После функции нужна скобка" }
        val x = expression()
        require(eat(')')) { "Не закрыта скобка функции" }
        return when (name) {
            "sin" -> sin(Math.toRadians(x))
            "cos" -> cos(Math.toRadians(x))
            "tan" -> tan(Math.toRadians(x))
            "log" -> log10(x)
            "ln" -> ln(x)
            "sqrt" -> sqrt(x)
            else -> error("Неизвестная функция: $name")
        }
    }
}
