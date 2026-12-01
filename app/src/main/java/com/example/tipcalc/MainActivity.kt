package com.example.tipcalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tipcalc.ui.theme.TipCalcTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TipCalcTheme {
                // Обертка Scaffold нужна для отображения Snackbar (всплывающих сообщений)
                val snackbarHostState = remember { SnackbarHostState() }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { innerPadding ->
                    MainScreen(
                        modifier = Modifier.padding(innerPadding),
                        snackbarHostState = snackbarHostState
                    )
                }
            }
        }
    }
}

// Расчет чаевых
fun calculateTip(amount: Double, percent: Int): Double {
    return amount * percent / 100.0
}

// Расчет скидки в зависимости от количества блюд
fun calculateDiscountPercentage(itemCount: Int): Int {
    return when {
        itemCount in 1..2 -> 3
        itemCount in 3..5 -> 5
        itemCount in 6..10 -> 7
        itemCount > 10 -> 10
        else -> 0
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState
) {
    // Состояния для полей ввода
    var inputTotal by remember { mutableStateOf("") }
    var inputCount by remember { mutableStateOf("") }

    // Состояние для слайдера
    var sliderPosition by remember { mutableStateOf(0f) }

    // Состояние для текста скидки/итога
    var discountOrTotalText by remember { mutableStateOf("") }
    var isCalculated by remember { mutableStateOf(false) } // Показывает, нажата ли кнопка "Итого"

    // Корутина для показа Snackbar
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // Вычисляем текущий процент скидки на основе введенного количества
    val currentItemCount = inputCount.toIntOrNull() ?: 0
    val currentDiscountPercent = calculateDiscountPercentage(currentItemCount)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Сумма заказа: ", fontSize = 16.sp)
            OutlinedTextField(
                value = inputTotal,
                onValueChange = { inputTotal = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Количество блюд: ", fontSize = 16.sp)
            OutlinedTextField(
                value = inputCount,
                onValueChange = { inputCount = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        Text(text = "Чаевые: ${sliderPosition.toInt()}%", fontSize = 16.sp)
        Slider(
            value = sliderPosition,
            onValueChange = { newValue ->
                sliderPosition = newValue
                // Показываем Snackbar с суммой чаевых при изменении
                val totalAmount = inputTotal.toDoubleOrNull() ?: 0.0
                val tipAmount = calculateTip(totalAmount, newValue.toInt())

                scope.launch {
                    // Чтобы сообщения не копились в очереди, очищаем предыдущее
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = "Сумма чаевых: %.2f руб.".format(tipAmount),
                        duration = SnackbarDuration.Short
                    )
                }
            },
            valueRange = 0f..25f,
            steps = 4
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = "Скидка: ", fontSize = 16.sp)

            listOf(3, 5, 7, 10).forEach { discount ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = (currentDiscountPercent == discount),
                        onClick = {  },
                        enabled = false
                    )
                    Text(text = "$discount%", fontSize = 14.sp)
                }
            }
        }

        OutlinedTextField(
            value = discountOrTotalText,
            onValueChange = { },
            readOnly = true,
            label = { Text(if (isCalculated) "Итоговая сумма" else "Сумма скидки") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                focusManager.clearFocus() // Скрыть клавиатуру
                val totalAmount = inputTotal.toDoubleOrNull() ?: 0.0
                val tipPercent = sliderPosition.toInt()
                val itemCount = inputCount.toIntOrNull() ?: 0

                val discountPercent = calculateDiscountPercentage(itemCount)
                val tipAmount = calculateTip(totalAmount, tipPercent)
                val discountAmount = totalAmount * discountPercent / 100.0

                // Итоговая сумма: Заказ - Скидка + Чаевые
                val finalTotal = totalAmount - discountAmount + tipAmount

                // Меняем текст в поле
                discountOrTotalText = "%.2f руб.".format(finalTotal)
                isCalculated = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Итого", fontSize = 18.sp)
        }

        // Если пользователь меняет данные, сбрасываем статус "Итого" обратно на "Скидка"
        LaunchedEffect(inputTotal, inputCount, sliderPosition) {
            if (isCalculated) {
                isCalculated = false
                val totalAmount = inputTotal.toDoubleOrNull() ?: 0.0
                val itemCount = inputCount.toIntOrNull() ?: 0
                val discountPercent = calculateDiscountPercentage(itemCount)
                val discountAmount = totalAmount * discountPercent / 100.0
                discountOrTotalText = "%.2f руб.".format(discountAmount)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    TipCalcTheme {
        MainScreen(snackbarHostState = remember { SnackbarHostState() })
    }
}