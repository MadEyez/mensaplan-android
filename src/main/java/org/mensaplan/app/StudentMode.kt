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
internal fun Week.studentView(permissions: Set<StudentPermission> = defaultPermissions) = copy(
    balance = balance.takeIf { StudentPermission.BALANCE in permissions },
    meals = meals.map {
        it.copy(price = it.price.takeIf { StudentPermission.PRICES in permissions },
            open = false, message = "", reason = if (it.delivered) "Bestellung geliefert" else "")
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
private fun remainingSeconds(attempts: PinAttempts): Long {
    var left by remember(attempts) { mutableLongStateOf(attempts.secondsLeft(System.currentTimeMillis())) }
    LaunchedEffect(attempts) {
        while (left > 0) {
            kotlinx.coroutines.delay(1000)
            left = attempts.secondsLeft(System.currentTimeMillis())
        }
    }
    return left
}

@Composable
internal fun StudentPinDialog(
    vm: PlanModel, accountAccess: Boolean, dismiss: () -> Unit, success: () -> Unit
) {
    val create = !accountAccess && !vm.hasPin
    var pin by remember { mutableStateOf("") }
    var repeatPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val action = when {
        accountAccess -> "Konto öffnen"
        create -> "PIN speichern und aktivieren"
        else -> "Aktivieren"
    }
    val wait = remainingSeconds(vm.attempts)
    val cancel = { if (!vm.busy) dismiss() }
    AlertDialog(onDismissRequest = cancel,
        title = { Text("Schülermodus") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(when {
                    accountAccess -> "Gib die PIN ein, um das Kontomenü zu öffnen."
                    else -> "Gilt für alle Konten. Erlaubt: ${vm.permissions.joinToString { it.label }.ifEmpty { "keine Extras" }}."
                })
                if (create) Text("Lege eine fünfstellige PIN fest. Du brauchst sie bei jedem Wechsel.")
                PinField(if (create) "Neue PIN" else "PIN", pin) { pin = it; error = null }
                if (create) PinField("PIN wiederholen", repeatPin) { repeatPin = it; error = null }
                if (wait > 0) Text("Zu viele Fehlversuche. Noch $wait Sekunden warten.",
                    color = MaterialTheme.colorScheme.error)
                else error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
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
            }, enabled = !vm.busy && wait == 0L && validPin(pin) && (!create || validPin(repeatPin))) { Text(action) }
        },
        dismissButton = { TextButton(cancel, enabled = !vm.busy) { Text("Abbrechen") } })
}

internal fun checkReplacement(current: String, replacement: String, confirmation: String): String? =
    checkPin(replacement, confirmation, false, null)
        ?: if (current == replacement) "Bitte eine andere PIN wählen." else null

@Composable
internal fun ChangePinDialog(vm: PlanModel, dismiss: () -> Unit) {
    var current by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val wait = remainingSeconds(vm.attempts)
    val cancel = { if (!vm.busy) dismiss() }
    AlertDialog(onDismissRequest = cancel,
        title = { Text("PIN ändern") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Die neue fünfstellige PIN gilt für alle Konten auf diesem Gerät.")
                PinField("Bisherige PIN", current) { current = it; error = null }
                PinField("Neue PIN", replacement) { replacement = it; error = null }
                PinField("Neue PIN wiederholen", confirmation) { confirmation = it; error = null }
                if (wait > 0) Text("Zu viele Fehlversuche. Noch $wait Sekunden warten.",
                    color = MaterialTheme.colorScheme.error)
                else error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton({
                vm.changeStudentPin(current, replacement, confirmation) { result ->
                    if (result == null) dismiss() else error = result
                }
                current = ""
                replacement = ""
                confirmation = ""
            }, enabled = !vm.busy && wait == 0L && validPin(current) && validPin(replacement) && validPin(confirmation)) {
                Text("PIN speichern")
            }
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

internal enum class StudentPermission(val label: String) {
    ORDER("Neu bestellen"), CHANGE("Umbuchen"), CANCEL("Stornieren"),
    PRICES("Essenspreise anzeigen"), BALANCE("Guthaben anzeigen"),
    RATE("Favoriten ändern"), ICON("Symbole ändern"), THEME("Erscheinungsbild ändern")
}

internal fun showMealPrices(student: Boolean, permissions: Set<StudentPermission>, parentPrices: Boolean) =
    if (student) StudentPermission.PRICES in permissions else parentPrices

internal val defaultPermissions = setOf(StudentPermission.RATE, StudentPermission.ICON, StudentPermission.THEME)

internal fun studentPreferenceAllowed(key: String, allowed: Set<StudentPermission> = defaultPermissions) =
    key == "booked" || key == "weekdays" ||
        (key.startsWith("rating:") && StudentPermission.RATE in allowed) ||
        (key.startsWith("icon:") && StudentPermission.ICON in allowed)

internal fun studentAction(action: String?, allowed: Set<StudentPermission>): String? {
    val required = when (action) {
        "Bestellen" -> StudentPermission.ORDER
        "Umbuchen" -> StudentPermission.CHANGE
        "Stornieren" -> StudentPermission.CANCEL
        else -> return null
    }
    return action.takeIf { required in allowed }
}
