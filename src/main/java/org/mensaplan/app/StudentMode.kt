package org.mensaplan.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation

// Portal messages and block reasons can include financial details.
internal fun Week.studentView() = copy(balance = null, meals = meals.map {
    it.copy(price = null, open = false, message = "",
        reason = if (it.delivered) "Bestellung geliefert" else "")
})

internal fun validPin(pin: String) = pin.length == 5 && pin.all { it in '0'..'9' }

internal fun checkPin(pin: String, confirmation: String, configured: Boolean, stored: String?): String? =
    when {
        !validPin(pin) -> "Bitte genau fünf Ziffern eingeben."
        configured && stored == null -> "Die gespeicherte PIN ist nicht verfügbar."
        configured && stored != pin -> "Falsche PIN."
        !configured && pin != confirmation -> "Die PINs stimmen nicht überein."
        else -> null
    }

@Composable
internal fun StudentPinDialog(
    vm: PlanModel, accountAccess: Boolean, dismiss: () -> Unit, success: () -> Unit
) {
    val create = !accountAccess && !vm.hasPin
    var pin by remember { mutableStateOf("") }
    var repeatPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val action = if (accountAccess) "Konto öffnen" else "Aktivieren"
    val cancel = { if (!vm.busy) dismiss() }
    AlertDialog(onDismissRequest = cancel,
        title = { Text("Schülermodus") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(when {
                    accountAccess -> "Gib die PIN ein, um das Kontomenü zu öffnen."
                    else -> "Sperrt Bestellungen und verbirgt Guthaben und Preise für alle Konten. Favoriten und Symbole bleiben verfügbar."
                })
                if (create) Text("Lege eine fünfstellige PIN fest. Du brauchst sie bei jedem Wechsel.")
                PinField(if (create) "Neue PIN" else "PIN", pin) { pin = it; error = null }
                if (create) PinField("PIN wiederholen", repeatPin) { repeatPin = it; error = null }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton({
                vm.verifyStudentPin(pin, repeatPin, accountAccess) { result ->
                    error = result
                    pin = ""
                    repeatPin = ""
                    if (result == null) success()
                }
            }, enabled = !vm.busy && validPin(pin) && (!create || validPin(repeatPin))) { Text(action) }
        },
        dismissButton = { TextButton(cancel, enabled = !vm.busy) { Text("Abbrechen") } })
}

@Composable
private fun PinField(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(value, { input ->
        if (input.length <= 5 && input.all { it in '0'..'9' }) change(input)
    }, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        visualTransformation = PasswordVisualTransformation())
}

internal fun studentPreferenceAllowed(key: String) =
    key == "booked" || key == "weekdays" || key.startsWith("rating:") || key.startsWith("icon:")
