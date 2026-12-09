package com.rimtzg.seniorlauncher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.R
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Calculadora sencilla de alto contraste con botones grandes para pantalla de 4.0".
 */
@Composable
fun CalculatorScreen(
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit
) {
    var display by remember { mutableStateOf("0") }
    var firstOperand by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetOnNextDigit by remember { mutableStateOf(false) }

    val clearSpeech = stringResource(R.string.tts_calc_clear)
    val plusSpeech = stringResource(R.string.tts_calc_plus)
    val minusSpeech = stringResource(R.string.tts_calc_minus)
    val multiplySpeech = stringResource(R.string.tts_calc_multiply)
    val divideSpeech = stringResource(R.string.tts_calc_divide)
    val errorSpeech = stringResource(R.string.tts_calc_error)
    val equalsFormat = stringResource(R.string.tts_calc_equals, "%s")

    fun onDigit(digit: String) {
        onAnnounce(digit)
        if (display == errorSpeech) {
            display = digit
            resetOnNextDigit = false
            return
        }
        if (resetOnNextDigit || display == "0") {
            display = digit
            resetOnNextDigit = false
        } else if (display.length < 12) {
            display += digit
        }
    }

    fun onDecimal() {
        onAnnounce(".")
        if (resetOnNextDigit || display == errorSpeech) {
            display = "0."
            resetOnNextDigit = false
        } else if (!display.contains(".")) {
            display += "."
        }
    }

    fun computeResult(a: Double, b: Double, op: String): String {
        val raw = when (op) {
            "+" -> a + b
            "−" -> a - b
            "×" -> a * b
            "÷" -> if (b == 0.0) return errorSpeech else a / b
            else -> b
        }
        if (raw.isNaN() || raw.isInfinite()) return errorSpeech
        return BigDecimal.valueOf(raw)
            .setScale(6, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    fun onOperator(op: String) {
        val speech = when (op) {
            "+" -> plusSpeech
            "−" -> minusSpeech
            "×" -> multiplySpeech
            "÷" -> divideSpeech
            else -> op
        }
        onAnnounce(speech)

        val currentVal = display.toDoubleOrNull() ?: return
        val prev = firstOperand
        val prevOp = pendingOp
        if (prev != null && prevOp != null && !resetOnNextDigit) {
            val resultStr = computeResult(prev, currentVal, prevOp)
            display = resultStr
            firstOperand = resultStr.toDoubleOrNull()
        } else {
            firstOperand = currentVal
        }
        pendingOp = op
        resetOnNextDigit = true
    }

    fun onEquals() {
        val prev = firstOperand
        val op = pendingOp
        val currentVal = display.toDoubleOrNull()
        if (prev != null && op != null && currentVal != null) {
            val resultStr = computeResult(prev, currentVal, op)
            display = resultStr
            firstOperand = null
            pendingOp = null
            resetOnNextDigit = true
            if (resultStr == errorSpeech) {
                onAnnounce(errorSpeech)
            } else {
                onAnnounce(String.format(equalsFormat, resultStr))
            }
        }
    }

    fun onClear() {
        onAnnounce(clearSpeech)
        display = "0"
        firstOperand = null
        pendingOp = null
        resetOnNextDigit = false
    }

    fun onBackspace() {
        if (resetOnNextDigit || display == errorSpeech) {
            display = "0"
            resetOnNextDigit = false
        } else {
            display = if (display.length > 1) display.dropLast(1) else "0"
        }
    }

    val expressionText = if (firstOperand != null && pendingOp != null) {
        val left = BigDecimal.valueOf(firstOperand!!).stripTrailingZeros().toPlainString()
        "$left $pendingOp"
    } else {
        ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.FavoritesBlue)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.btn_back),
                tint = SeniorColors.HighContrastWhite,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.btn_back),
                color = SeniorColors.HighContrastWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Visor de la calculadora
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SeniorColors.CardDark)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = expressionText,
                color = Color(0xFFBDBDBD),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Text(
                text = display,
                color = SeniorColors.HighContrastYellow,
                fontSize = if (display.length > 9) 32.sp else 42.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Teclado 4x5
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcButton("C", SeniorColors.SosRed, Modifier.weight(2f)) { onClear() }
                CalcButton("⌫", Color(0xFF333333), Modifier.weight(1f)) { onBackspace() }
                CalcButton("÷", SeniorColors.TorchAmber, Modifier.weight(1f)) { onOperator("÷") }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcButton("7", Color(0xFF232323), Modifier.weight(1f)) { onDigit("7") }
                CalcButton("8", Color(0xFF232323), Modifier.weight(1f)) { onDigit("8") }
                CalcButton("9", Color(0xFF232323), Modifier.weight(1f)) { onDigit("9") }
                CalcButton("×", SeniorColors.TorchAmber, Modifier.weight(1f)) { onOperator("×") }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcButton("4", Color(0xFF232323), Modifier.weight(1f)) { onDigit("4") }
                CalcButton("5", Color(0xFF232323), Modifier.weight(1f)) { onDigit("5") }
                CalcButton("6", Color(0xFF232323), Modifier.weight(1f)) { onDigit("6") }
                CalcButton("−", SeniorColors.TorchAmber, Modifier.weight(1f)) { onOperator("−") }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcButton("1", Color(0xFF232323), Modifier.weight(1f)) { onDigit("1") }
                CalcButton("2", Color(0xFF232323), Modifier.weight(1f)) { onDigit("2") }
                CalcButton("3", Color(0xFF232323), Modifier.weight(1f)) { onDigit("3") }
                CalcButton("+", SeniorColors.TorchAmber, Modifier.weight(1f)) { onOperator("+") }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcButton("0", Color(0xFF232323), Modifier.weight(2f)) { onDigit("0") }
                CalcButton(".", Color(0xFF232323), Modifier.weight(1f)) { onDecimal() }
                CalcButton("=", SeniorColors.CallGreen, Modifier.weight(1f)) { onEquals() }
            }
        }
    }
}

@Composable
private fun CalcButton(
    label: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = SeniorColors.HighContrastWhite
        )
    ) {
        Text(
            text = label,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
    }
}
