package org.mensaplan.app

import android.os.Bundle
import androidx.core.content.edit
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val model by viewModels<PlanModel>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme(
                primary = Color(0xFFA3D3FA), onPrimary = Color(0xFF10344D),
                onSurface = Color(0xFFE6F2FC), onBackground = Color(0xFFE6F2FC),
                onSurfaceVariant = Color(0xFFB4CCDE), outlineVariant = Color(0xFF334B60),
                onSecondaryContainer = Color(0xFFE1F2FF), secondaryContainer = Color(0xFF245473),
                tertiary = Color(0xFF85DCB9), background = Color(0xFF101D28), surface = Color(0xFF182B3B)
            ) else lightColorScheme(
                primary = Color(0xFF285F8A), onPrimary = Color.White,
                background = Color(0xFFF4F8FC), onBackground = Color(0xFF193550),
                surface = Color.White, onSurfaceVariant = Color(0xFF526D83), onSurface = Color(0xFF193550),
                secondaryContainer = Color(0xFFD4EAFB), onSecondaryContainer = Color(0xFF193550),
                tertiary = Color(0xFF086347), outlineVariant = Color(0xFFDCE8F1)
            )) {
                val prefs = remember { getSharedPreferences("guide", MODE_PRIVATE) }
                val section = when {
                    model.loginScreen -> "login"
                    model.sample -> "demo"
                    else -> "plan"
                }
                var step by rememberSaveable(section) {
                    mutableIntStateOf(if (prefs.getBoolean(section, false)) -1 else 0)
                }
                val guide = Tour(step) { next ->
                    step = next
                    if (next < 0) prefs.edit { putBoolean(section, true) }
                }
                Scaffold { padding ->
                    Column(Modifier.padding(padding).imePadding().fillMaxSize().padding(horizontal = 16.dp)) {
                        if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (model.progress.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(model.progress, Modifier.weight(1f))
                            TextButton({ model.stop = true }) { Text("Anhalten") }
                        }
                        if (model.notice.isNotEmpty()) Text(model.notice, Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.primary)
                        if (model.loginScreen) Login(model, guide) else key(model.user) { Plan(model, guide) }
                    }
                }
            }
        }
    }
}

private class Tour(val step: Int, val move: (Int) -> Unit)

@Composable
private fun TourHint(guide: Tour, number: Int, total: Int, title: String, body: String) {
    if (guide.step != number - 1) return
    Surface(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)) {
            Text("$number / $total   $title", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton({ guide.move(-1) }) { Text("Schließen") }
                if (number > 1) TextButton({ guide.move(number - 2) }) { Text("Zurück") }
                TextButton({ guide.move(if (number == total) -1 else number) }) {
                    Text(if (number == total) "Fertig" else "Weiter")
                }
            }
        }
    }
}

@Composable
private fun Login(vm: PlanModel, guide: Tour) {
    var privacy by remember { mutableStateOf(false) }
    var user by remember { mutableStateOf("") }
    var keep by remember { mutableStateOf(false) }
    var pass by remember { mutableStateOf("") }
    val scroll = rememberScrollState()
    LaunchedEffect(guide.step) { if (guide.step >= 0) scroll.scrollTo(0) }
    Column(Modifier.verticalScroll(scroll).padding(vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFF153854)) {
                Image(painterResource(R.drawable.lunch), null, Modifier.size(76.dp))
            }
            Column {
                Text("Mensaplan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Inoffizieller meinIBS-Zugang", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        TourHint(guide, 1, 2, "Dein Zugang", "Gib unten deine meinIBS-Daten ein. Mit „Angemeldet bleiben“ speicherst du sie verschlüsselt auf diesem Gerät.")
        TourHint(guide, 2, 2, "Erst ausprobieren", "Unter den Anmeldefeldern findest du die Offline-Demo. Dort kannst du ohne Konto blättern und Herzen vergeben.")
        Spacer(Modifier.height(8.dp))
        Text("Wochenpläne und Bewertungen bleiben auf diesem Gerät.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val fieldShape = RoundedCornerShape(14.dp)
        OutlinedTextField(user, { user = it }, Modifier.fillMaxWidth(), label = { Text("Benutzername") },
            singleLine = true, shape = fieldShape)
        OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), label = { Text("Passwort") },
            singleLine = true, shape = fieldShape, visualTransformation = PasswordVisualTransformation())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(keep, { keep = it }, enabled = !vm.busy)
            Text("Angemeldet bleiben")
        }
        if (keep) Text("Benutzername und Passwort werden verschlüsselt auf diesem Gerät gespeichert. Nur auf deinem eigenen Gerät aktivieren.",
            style = MaterialTheme.typography.bodySmall)
        Button({ vm.login(user, pass, keep); pass = "" }, Modifier.fillMaxWidth().heightIn(min = 52.dp),
            enabled = user.isNotBlank() && pass.isNotEmpty() && !vm.busy) { Text("Bei meinIBS anmelden") }
        if (vm.active) OutlinedButton({ vm.loginScreen = false; vm.notice = "" }, enabled = !vm.busy) {
            Text("Zurück zum Plan")
        }
        if (vm.users.isEmpty()) OutlinedButton({ vm.demoMode() }, Modifier.fillMaxWidth().heightIn(min = 48.dp),
            enabled = !vm.busy) { Text("Offline-Demo ansehen") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            TextButton({ guide.move(0) }) { Text("Anleitung") }
            TextButton({ privacy = true }) { Text("Datenschutz") }
            Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (privacy) AlertDialog(onDismissRequest = { privacy = false },
            title = { Text("Datenschutz") },
            text = { Text("Die App sendet Anmeldedaten und bestätigte Änderungen direkt über HTTPS an meinIBS. Es gibt keine Analyse- oder Werbedienste. Die Offline-Demo sendet keine Daten.\n\nMit „Angemeldet bleiben“ speichert die App die Zugangsdaten verschlüsselt mit dem Android Keystore und meldet dich beim Laden des Plans automatisch an. Abmelden entfernt die gespeicherten Zugangsdaten. Wer Zugriff auf das entsperrte Gerät hat, kann zwischen angemeldeten Konten wechseln und den zuletzt gespeicherten Plan offline lesen.\n\nPläne, Guthaben und Einstellungen liegen im privaten App-Speicher. Zum Löschen unter Konto die Löschoption wählen und das aktive Konto abmelden. Die Daten bei meinIBS bleiben erhalten.",
                Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton({ privacy = false }) { Text("Schließen") } })

    }
}

private fun LocalDate.label(pattern: String) = format(DateTimeFormatter.ofPattern(pattern, Locale.GERMANY))
internal fun LocalDate.range() = "KW " + get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) + " · " +
    label("dd.MM.") + " – " + plusDays(6).label("dd.MM.yyyy")

@Composable
private fun Plan(vm: PlanModel, guide: Tour) {
    var archive by remember { mutableStateOf(false) }
    var exit by remember { mutableStateOf(false) }
    val week = vm.week
    val booked = vm.preference("booked") == "true"
    val tuesday = vm.preference("tuesday") != "false"
    val dates = remember(vm.revision) { vm.dates() }
    val free = !vm.busy
    val shortName = vm.headerName
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).heightIn(min = 48.dp)
            .clickable(enabled = free && !vm.sample, onClickLabel = "Konten öffnen") { exit = true },
            verticalAlignment = Alignment.CenterVertically) {
            Text("Mensaplan · ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            Text(shortName, Modifier.weight(1f).semantics { contentDescription = vm.accountLabel },
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        if (!vm.sample) TextButton({ archive = true }, enabled = free,
            contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Archiv") }
        TextButton({ if (vm.sample) vm.logout(false) else exit = true }, enabled = free,
            contentPadding = PaddingValues(horizontal = 4.dp)) {
            Text(if (vm.sample) "Demo beenden" else "Konto")
        }
    }
    if (!vm.sample) TourHint(guide, 1, 4, "Dein Konto", "Oben siehst du, für wen der Plan gilt. Unter „Konto“ wechselst du das Profil. Im „Archiv“ kannst du frühere Wochen importieren.")
    val selected = week?.let { LocalDate.parse(it.start) } ?: initialWeek(today())
    val adjacent = weekLinks(selected, vm.online, dates)
    val pages = listOfNotNull(adjacent.previous, selected, adjacent.next)
    val center = pages.indexOf(selected)
    key(selected, adjacent) {
        val pager = rememberPagerState(initialPage = center) { pages.size }
        val scope = rememberCoroutineScope()
        LaunchedEffect(pager) {
            snapshotFlow { pager.settledPage }.collect { index ->
                if (index != center) {
                    vm.load(pages[index])
                    snapshotFlow { vm.busy }.first { !it }
                    if (vm.week?.start != pages[index].toString()) pager.animateScrollToPage(center)
                }
            }
        }
        HorizontalPager(pager, Modifier.fillMaxSize(), pageSpacing = 12.dp,
            verticalAlignment = Alignment.Top, userScrollEnabled = free) { index ->
            val start = pages[index]
            val active = index == center
            val page = if (active) week else remember(start, vm.revision) { vm.cached(start) }
            val enabled = active && free && !pager.isScrollInProgress
            val offset = if (vm.sample) 0 else 1
            val total = if (vm.sample) 2 else 4
            val list = rememberLazyListState()
            LaunchedEffect(guide.step) {
                if (active && guide.step >= 0) list.scrollToItem(0)
            }
            val days = page?.meals.orEmpty().groupBy { it.date }.filterKeys {
                tuesday || LocalDate.parse(it).dayOfWeek != DayOfWeek.TUESDAY
            }
            val links = weekLinks(start, vm.online, dates)
            LazyColumn(state = list, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 10.dp)) {
                item {
                    if (vm.sample) {
                        Text(start.range(), style = MaterialTheme.typography.titleMedium)
                    } else {
                        WeekBar(start, links, enabled) { target ->
                            scope.launch { pager.animateScrollToPage(pages.indexOf(target)) }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Guthaben " + (page?.balance ?: "unbekannt"),
                                    style = MaterialTheme.typography.titleSmall)
                                page?.let {
                                    val stamp = Instant.ofEpochMilli(it.stamp).atZone(berlin)
                                        .format(DateTimeFormatter.ofPattern("dd.MM. · HH:mm"))
                                    Text((if (active && vm.live) "Stand " else "Gespeichert ") + stamp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            TextButton({ vm.load(monday(today())) }, enabled = enabled) { Text("Heute") }
                            TextButton({ if (vm.online) vm.load(start) else vm.loginScreen = true }, enabled = enabled) {
                                Text(if (vm.online) "Aktualisieren" else "Anmelden")
                            }
                        }
                    }
                    TourHint(guide, offset + 1, total, "Wochen wechseln",
                        if (vm.sample) "Wische nach links zur zweiten Woche und nach rechts zurück. Der Plan folgt deinem Finger."
                        else "Wische nach links für die nächste Woche oder nach rechts für die vorige. Offline blätterst du durch gespeicherte Wochen.")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlanFilter("Nur gebucht", booked) { vm.put("booked", (!booked).toString()) }
                        PlanFilter("Dienstag anzeigen", tuesday) { vm.put("tuesday", (!tuesday).toString()) }
                    }
                    TourHint(guide, offset + 2, total, "Symbole und Herzen", "Tippe unten auf ein Gerichtssymbol, um es zu ändern. Tippe auf das kleine Kennzeichen für seine Bedeutung. Mit dem Herz bewertest du das Gericht.")
                    if (!vm.sample) TourHint(guide, 4, total, "Bestellen und stornieren", "Bei offenen Gerichten findest du die Aktion neben dem Buchungsstatus. Prüfe Konto und Datum im Dialog. Erst die Bestätigung sendet die Änderung.")
                }
                if (!active && page == null) item { Text("Woche wird beim Wechsel geladen …") }
                if (days.isEmpty() && page != null && free) item { Text("Keine Menüs sichtbar. Filter oder Woche prüfen.") }
                items(days.keys.toList(), key = { it }) { date ->
                    val day = LocalDate.parse(date)
                    val rows = days.getValue(date)
                    val visible = rows.filter { !booked || it.booked || it.delivered }
                    Card(Modifier.fillMaxWidth().animateItem().animateContentSize(tween(190)), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val prefix = when (day) { today() -> "Heute · "; today().plusDays(1) -> "Morgen · "; else -> "" }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(prefix + day.label("EEEE"), Modifier.weight(1f), fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium)
                                Text(day.label("dd.MM."), color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge)
                            }
                            rows.map { it.message }.filter { it.isNotBlank() }.distinct().forEach { Text(it) }
                            if (visible.isEmpty()) Text(if (vm.sample && date == "2026-05-01") "Tag der Arbeit · Mensa geschlossen" else "Keine Bestellung")
                            visible.forEachIndexed { index, meal ->
                                if (index > 0) HorizontalDivider()
                                Dish(vm, meal, active)
                            }
                        }
                    }
                }
                item { TextButton({ guide.move(0) }) { Text("Anleitung") } }
                item { Text("Mensaplan " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ") · Inoffiziell",
                    style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
    if (archive) AlertDialog(onDismissRequest = { archive = false }, title = { Text("Gespeicherte Wochen") },
        text = {
            LazyColumn(Modifier.heightIn(max = 350.dp)) {
                if (dates.isEmpty()) item { Text("Noch keine Wochen gespeichert.") }
                items(dates.reversed()) { date ->
                    TextButton({ vm.openArchive(date); archive = false }) { Text(date.range()) }
                }
            }
        }, confirmButton = {
            TextButton({ archive = false; vm.setup = true }, enabled = vm.online) { Text("Archiv importieren") }
        }, dismissButton = { TextButton({ archive = false }) { Text("Schließen") } })
    if (vm.setup && free && vm.online) Import(vm)
    if (exit) Accounts(vm) { exit = false }
    vm.confirm?.let { meal ->
        val old = week?.day(meal.date)?.firstOrNull { it.booked && it != meal }
        AlertDialog(onDismissRequest = { vm.confirm = null }, containerColor = MaterialTheme.colorScheme.surface,
            title = { Text((week?.action(meal) ?: "Ändern") + "?") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Konto: " + vm.accountLabel, style = MaterialTheme.typography.titleMedium)
                Text(LocalDate.parse(meal.date).label("EEEE, dd.MM.yyyy"))
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                old?.let {
                    Text("Bisher", style = MaterialTheme.typography.labelLarge)
                    Text(it.display)
                    Spacer(Modifier.height(12.dp))
                    Text("Neu", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Text(meal.display, style = MaterialTheme.typography.titleMedium)
                MealBadges(meal)
                Spacer(Modifier.height(14.dp))
                Text("Die Änderung wird verbindlich an meinIBS gesendet.")
            } },
            confirmButton = { Button(vm::submit, enabled = free) { Text("Verbindlich bestätigen") } },
            dismissButton = { TextButton({ vm.confirm = null }) { Text("Abbrechen") } })
    }
    vm.icons?.let { meal ->
        AlertDialog(onDismissRequest = { vm.icons = null }, title = { Text("Symbol wählen") },
            text = { LazyColumn {
                for ((category, symbols) in categories) {
                    item { Text(category, style = MaterialTheme.typography.titleSmall) }
                    items(symbols.chunked(4)) { row ->
                        Row {
                            row.forEach { icon ->
                                IconButton({ vm.put("icon:" + meal.key, icon); vm.icons = null },
                                    Modifier.weight(1f)) { DishIcon(icon) }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            } }, confirmButton = { TextButton({ vm.put("icon:" + meal.key, ""); vm.icons = null }) { Text("Automatisch") } })
    }
}

@Composable
private fun Import(vm: PlanModel) {
    var first by remember { mutableStateOf(vm.first) }
    val date = runCatching { LocalDate.parse(first) }.getOrNull()
    val valid = date != null && date.year in 1900..9999 && date < monday(today())
    AlertDialog(onDismissRequest = vm::skip, title = { Text("Archiv einrichten") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Vergangene Wochen direkt von meinIBS laden und lokal speichern. Du kannst den Import anhalten und im Archiv fortsetzen.")
            OutlinedTextField(first, { first = it }, label = { Text("Ab Datum (JJJJ-MM-TT)") }, singleLine = true, isError = !valid)
            if (valid) Text(archiveWeeks(date!!, monday(today())).size.toString() + " Wochen bis letzte Woche")
        } }, confirmButton = { Button({ vm.importFrom(date!!) }, enabled = valid) { Text("Importieren") } },
        dismissButton = { TextButton(vm::skip) { Text("Später") } })
}

@Composable
private fun Dish(vm: PlanModel, meal: Meal, active: Boolean) {
    val rating = vm.preference("rating:" + meal.key)
    val action = if (active && vm.online && vm.live) vm.week?.action(meal) else null
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.widthIn(min = 56.dp).heightIn(min = 56.dp)) {
            IconButton({ vm.icons = meal }, enabled = !meal.placeholder, modifier = Modifier.semantics { contentDescription = "Symbol ändern" }) {
                DishIcon(vm.preference("icon:" + meal.key).ifEmpty { meal.automatic })
            }
            MenuSymbols(meal, Modifier.align(Alignment.BottomEnd))
        }
        val display = meal.display
        Column(Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 4.dp)) {
            Text(display.substringBefore('\n').removeSuffix(","), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if ('\n' in display) Text(display.substringAfter('\n'), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton({ vm.put("rating:" + meal.key, when (rating) { "+" -> "-"; "-" -> ""; else -> "+" }) },
            enabled = !meal.placeholder, modifier = Modifier.semantics {
                contentDescription = when (rating) { "+" -> "Lieblingsgericht"; "-" -> "Mag ich nicht"; else -> "Neutral" }
            }) {
            val heart = when (rating) {
                "+" -> R.drawable.heart_favorite
                "-" -> R.drawable.heart_broken
                else -> R.drawable.heart_neutral
            }
            AnimatedContent(heart, transitionSpec = {
                (scaleIn(tween(170), initialScale = 0.62f) + fadeIn(tween(140))) togetherWith
                    (scaleOut(tween(100), targetScale = 0.8f) + fadeOut(tween(90)))
            }, label = "Bewertung") { drawable ->
                Image(painterResource(drawable), null, Modifier.size(28.dp))
            }
        }
    }
    if (action != null || meal.booked || meal.delivered) {
        val status = when {
            meal.delivered -> "✓ Geliefert"
            meal.booked -> "✓ Gebucht"
            else -> "Nicht gebucht"
        }
        val count = meal.quantity?.takeIf { it > 1 && (meal.booked || meal.delivered) }?.let { " × $it" }.orEmpty()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(status + count, Modifier.weight(1f).padding(start = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                color = if (meal.booked || meal.delivered) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
            if (action != null) {
                if (meal.booked) OutlinedButton({ vm.confirm = meal }, enabled = !vm.busy) { Text(action) }
                else FilledTonalButton({ vm.confirm = meal }, enabled = !vm.busy) { Text(action) }
            }
        }
    }
    if (meal.reason.isNotEmpty() && meal.reason != "Bestellung geliefert")
        Text(meal.reason, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun DishIcon(icon: String) {
    val image = illustrations[icon]
    if (image == null) Text(icon, fontSize = 23.sp)
    else Image(painterResource(image.first), image.second, Modifier.size(40.dp))
}

@Composable
private fun MealBadges(meal: Meal) {
    val labels = meal.badges
    if (labels.isEmpty()) return
    Surface(
        modifier = Modifier.padding(top = 4.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f),
        contentColor = MaterialTheme.colorScheme.tertiary
    ) {
        Text(labels, Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun MenuSymbols(meal: Meal, modifier: Modifier) {
    val labels = meal.menuLabels
    if (labels.isEmpty()) return
    var expanded by remember(meal.title) { mutableStateOf(false) }
    Box(modifier.padding(top = 34.dp)) {
        Column(
            Modifier
                .clickable(onClickLabel = "Menükennzeichen anzeigen") { expanded = true },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            labels.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    pair.forEach { label ->
                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(Modifier.sizeIn(minWidth = 22.dp, minHeight = 22.dp),
                                contentAlignment = Alignment.Center) {
                                Text(label.substringBefore(' '), fontSize = 14.sp, lineHeight = 17.sp,
                                    modifier = Modifier.semantics { contentDescription = label.substringAfter(' ') })
                            }
                        }
                    }
                }
            }
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            labels.forEach { Text(it, Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
        }
    }
}
