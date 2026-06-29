package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.RepeatMode
import java.util.*

@Composable
fun AddAlarmDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, RepeatMode) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }
    var repeatMode by remember { mutableStateOf(RepeatMode.NONE) }
    
    val context = LocalContext.current
    
    // Quick Add helpers
    fun addMinutes(minutes: Int) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MINUTE, minutes)
        selectedCalendar = cal
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    "Yeni Dürtme", 
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(24.dp))
                
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Ne hatırlatalım?") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text("Hızlı Ekle", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = { addMinutes(1) }, modifier = Modifier.weight(1f)) { Text("+1 dk") }
                    FilledTonalButton(onClick = { addMinutes(5) }, modifier = Modifier.weight(1f)) { Text("+5 dk") }
                    FilledTonalButton(onClick = { addMinutes(10) }, modifier = Modifier.weight(1f)) { Text("+10 dk") }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedButton(
                        onClick = { showDatePicker(context, selectedCalendar) { selectedCalendar = it } },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("${selectedCalendar.get(Calendar.DAY_OF_MONTH)}/${selectedCalendar.get(Calendar.MONTH) + 1}/${selectedCalendar.get(Calendar.YEAR)}")
                    }
                    OutlinedButton(
                        onClick = { showTimePicker(context, selectedCalendar) { selectedCalendar = it } },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(String.format("%02d:%02d", selectedCalendar.get(Calendar.HOUR_OF_DAY), selectedCalendar.get(Calendar.MINUTE)))
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text("Tekrar Sıklığı", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepeatMode.values().forEach { mode ->
                        FilterChip(
                            selected = repeatMode == mode,
                            onClick = { repeatMode = mode },
                            label = { Text(if (mode == RepeatMode.NONE) "Yok" else mode.name) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("İptal") }
                    Spacer(modifier = Modifier.width(16.dp))
                    Button(
                        onClick = {
                            val finalTitle = if (title.isBlank()) "Hatırlatıcı" else title
                            onSave(finalTitle, selectedCalendar.timeInMillis, repeatMode)
                        }
                    ) {
                        Text("Dürtmeyi Kur", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun showDatePicker(context: Context, calendar: Calendar, onDateSelected: (Calendar) -> Unit) {
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val newCal = calendar.clone() as Calendar
            newCal.set(year, month, dayOfMonth)
            onDateSelected(newCal)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}

private fun showTimePicker(context: Context, calendar: Calendar, onTimeSelected: (Calendar) -> Unit) {
    TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            val newCal = calendar.clone() as Calendar
            newCal.set(Calendar.HOUR_OF_DAY, hourOfDay)
            newCal.set(Calendar.MINUTE, minute)
            newCal.set(Calendar.SECOND, 0)
            onTimeSelected(newCal)
        },
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        true
    ).show()
}
