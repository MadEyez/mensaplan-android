package org.mensaplan.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.LocalDate

internal enum class Tip(val title: String, val body: String) {
    Login("Dein Zugang", "Gib hier deinen meinIBS-Benutzernamen und darunter dein Passwort ein."),
    Keep("Angemeldet bleiben", "Auf deinem eigenen Gerät kannst du die Zugangsdaten verschlüsselt speichern."),
    Demo("Erst ausprobieren", "In der Offline-Demo kannst du ohne Anmeldung durch zwei Wochen blättern und Gerichte bewerten."),
    Account("Dein Konto", "Über das Personensymbol öffnest du das Konto. Unter „Einstellungen“ kannst du die Essenspreise einblenden. Über das Kreissymbol oben rechts wechselst du zwischen Hell, Dunkel und Systemstandard."),
    Balance("Dein Guthaben", "Dein Guthaben steht neben deinem Kontonamen und bleibt beim Scrollen sichtbar. Bei gespeicherten Plänen gilt der Betrag vom letzten Abruf."),
    Student("Schülermodus", "Unter „Zugriff und Anmeldung“ legst du die PIN fest oder änderst sie. Mit „Rechte im Schülermodus“ gibst du Buchungen, Essenspreise und Guthaben einzeln frei. Das Schloss zeigt den aktiven Modus an. Nach einem App-Wechsel ist das Kontomenü wieder gesperrt."),
    Week("Wochen wechseln", "Wische nach links für die nächste Woche oder nach rechts für die vorige."),
    Widget("Widgets", "Halte eine freie Stelle auf dem Startbildschirm gedrückt. Wähle unter „Widgets → Mahlzeit“ die Ansicht „Heute“ oder „Heute und morgen“ und ein Konto. Tippe auf das Widget, um den Wochenplan zu öffnen."),
    Filter("Plan filtern", "Mit „Nur gebucht“ blendest du andere Gerichte aus. Unter „Wochentage“ wählst du die Tage für dieses Konto. Ein Hinweis nennt ausgeblendete Tage mit Bestellungen. Tippe darauf, um den Filter zu ändern."),
    Icon("Gerichtssymbol", "Tippe auf das Bild, um es zu ändern. Die Emojis unten links zeigen die Menükennzeichen. Tippe darauf, um alle Bedeutungen zu lesen."),
    Heart("Gerichte bewerten", "Tippe auf das Herz am Bild, um zwischen Lieblingsgericht, „Mag ich nicht“ und neutral zu wechseln."),
    Order("Bestellen, umbuchen und stornieren", "Schalte „Nur gebucht“ aus und tippe beim gewünschten Gericht auf „Umbuchen“. Prüfe Konto, Datum und Gericht vor dem Bestätigen. Bei „Status unklar“ die Änderung nicht wiederholen. Prüfe zuerst im Portal, ob sie angekommen ist.")
}

internal class Tour(val step: Int, vm: PlanModel, val move: (Int) -> Unit) {
    private val weekdays = if (vm.loginScreen) emptySet() else vm.visibleWeekdays()
    private val meals = if (step < 0 || vm.loginScreen) emptyList() else vm.week?.meals.orEmpty().filter {
        !it.placeholder && (vm.week?.showMeal(it, vm.preference("booked") == "true", vm.sample) == true) &&
            LocalDate.parse(it.date).dayOfWeek in weekdays
    }
    // A booked meal anchors today's card even when a different menu line comes first.
    val dish = meals.firstOrNull { it.date == today().toString() && it.booked } ?: meals.firstOrNull()
    val order = if (vm.online && vm.live) meals.firstOrNull { vm.week?.action(it) != null } else null
    val tips = buildList {
        if (vm.loginScreen) {
            add(Tip.Login)
            add(Tip.Keep)
            if (vm.users.isEmpty()) add(Tip.Demo)
        } else {
            if (!vm.sample) {
                add(Tip.Account)
                if (!vm.student) {
                    add(Tip.Balance)
                    add(Tip.Student)
                }
            }
            add(Tip.Week)
            add(Tip.Filter)
            if (dish != null) {
                add(Tip.Icon)
                add(Tip.Heart)
            }
            if (order != null) add(Tip.Order)
            if (!vm.sample) add(Tip.Widget)
        }
    }
    val current = tips.getOrNull(step)
    var bounds by mutableStateOf<Rect?>(null)
}

@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.tip(tour: Tour?, tip: Tip): Modifier {
    if (tour == null || tour.current != tip) return this
    return composed {
        val requester = remember { BringIntoViewRequester() }
        LaunchedEffect(tour) { requester.bringIntoView() }
        bringIntoViewRequester(requester).onGloballyPositioned {
            tour.bounds = it.boundsInRoot().takeUnless { rect -> rect.isEmpty }
        }
    }
}

@Composable
internal fun TourOverlay(tour: Tour) {
    val tip = tour.current ?: return
    BackHandler { tour.move(-1) }
    val target = tour.bounds ?: return
    val density = LocalDensity.current
    val color = MaterialTheme.colorScheme.secondaryContainer
    val ring = MaterialTheme.colorScheme.primary
    BoxWithConstraints(Modifier.fillMaxSize().clickable(
        interactionSource = remember { MutableInteractionSource() }, indication = null,
        onClickLabel = "Anleitung schließen"
    ) { tour.move(-1) }) {
        val area = target.inflate(with(density) { 3.dp.toPx() })
        val below = area.center.y < constraints.maxHeight / 2f
        val edge = with(density) { (if (below) area.bottom else constraints.maxHeight - area.top).toDp() }
        val point = area.center.x.coerceIn(with(density) { 34.dp.toPx() }, constraints.maxWidth - with(density) { 34.dp.toPx() })
        Canvas(Modifier.fillMaxSize()) {
            val hole = Path().apply { addRoundRect(RoundRect(area, CornerRadius(14.dp.toPx()))) }
            clipPath(hole, ClipOp.Difference) { drawRect(Color.Black.copy(alpha = .46f)) }
            drawPath(hole, ring, style = Stroke(2.dp.toPx()))
            val y = if (below) area.bottom else area.top
            val sign = if (below) 1 else -1
            drawPath(Path().apply {
                moveTo(point, y + sign * 3.dp.toPx())
                lineTo(point - 12.dp.toPx(), y + sign * 17.dp.toPx())
                lineTo(point + 12.dp.toPx(), y + sign * 17.dp.toPx())
                close()
            }, color)
        }
        val gap = (edge + 15.dp).coerceAtLeast(0.dp)
        Surface(Modifier.align(if (below) Alignment.TopCenter else Alignment.BottomCenter)
            .padding(start = 16.dp, end = 16.dp, top = if (below) gap else 12.dp, bottom = if (below) 12.dp else gap)
            .fillMaxWidth().semantics { paneTitle = tip.title },
            color = color, shape = RoundedCornerShape(18.dp), shadowElevation = 5.dp) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("${tour.step + 1} / ${tour.tips.size}    ${tip.title}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(tip.body, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ tour.move(-1) }) { Text("Schließen") }
                    if (tour.step > 0) TextButton({ tour.move(tour.step - 1) }) { Text("Zurück") }
                    val last = tour.step == tour.tips.lastIndex
                    TextButton({ tour.move(if (last) -1 else tour.step + 1) }) { Text(if (last) "Fertig" else "Weiter") }
                }
            }
        }
    }
}
