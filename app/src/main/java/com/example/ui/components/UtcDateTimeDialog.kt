package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SpacePanel
import java.util.Calendar
import java.util.TimeZone

@Composable
fun UtcDateTimeDialog(
    initialEpochMillis: Long,
    onDismiss: () -> Unit,
    onApplyUtcMillis: (Long) -> Unit,
    onResetNow: () -> Unit
) {
    val cal = remember(initialEpochMillis) {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = initialEpochMillis }
    }
    var year by remember { mutableStateOf(cal.get(Calendar.YEAR).toString()) }
    var month by remember { mutableStateOf((cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')) }
    var day by remember { mutableStateOf(cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')) }
    var hour by remember { mutableStateOf(cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')) }
    var minute by remember { mutableStateOf(cal.get(Calendar.MINUTE).toString().padStart(2, '0')) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SpacePanel,
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    text = "Set simulation time (UTC)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.disclaimer_time),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = year,
                        onValueChange = { if (it.length <= 4) year = it.filter(Char::isDigit) },
                        label = { Text("Year") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = month,
                        onValueChange = { if (it.length <= 2) month = it.filter(Char::isDigit) },
                        label = { Text("MM") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = day,
                        onValueChange = { if (it.length <= 2) day = it.filter(Char::isDigit) },
                        label = { Text("DD") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = hour,
                        onValueChange = { if (it.length <= 2) hour = it.filter(Char::isDigit) },
                        label = { Text("Hour (0-23)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minute,
                        onValueChange = { if (it.length <= 2) minute = it.filter(Char::isDigit) },
                        label = { Text("Min (0-59)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (errorText != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(14.dp))
                // Quick jump chips
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onApplyUtcMillis(initialEpochMillis + 30 * 60_000L) },
                        modifier = Modifier.weight(1f)
                    ) { Text("+30m") }
                    OutlinedButton(
                        onClick = { onApplyUtcMillis(initialEpochMillis + 90 * 60_000L) },
                        modifier = Modifier.weight(1f)
                    ) { Text("+90m") }
                    OutlinedButton(
                        onClick = onResetNow,
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.action_now)) }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val y = year.toIntOrNull()
                            val m = month.toIntOrNull()
                            val d = day.toIntOrNull()
                            val h = hour.toIntOrNull()
                            val min = minute.toIntOrNull()
                            if (y == null || y !in 1957..2100 || m == null || m !in 1..12 ||
                                d == null || d !in 1..31 || h == null || h !in 0..23 ||
                                min == null || min !in 0..59
                            ) {
                                errorText = "Enter a valid UTC date and time."
                                return@Button
                            }
                            val outCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                clear()
                                set(y, m - 1, d, h, min, 0)
                            }
                            onApplyUtcMillis(outCal.timeInMillis)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrbitalCyan,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("utc_apply_button")
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}
