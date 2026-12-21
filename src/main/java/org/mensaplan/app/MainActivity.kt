package org.mensaplan.app

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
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
import androidx.core.view.WindowCompat
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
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
    private fun openWidget(request: android.content.Intent) {
        val id = request.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
        if (id > 0) lifecycleScope.launch { model.openWidget(id) }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        openWidget(intent)
    }

    override fun onPause() {
        model.lockStudentAccess()
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openWidget(intent)
        if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        enableEdgeToEdge()
        setContent {
            val dark = when (model.appearance) {
                Appearance.SYSTEM -> isSystemInDarkTheme()
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            LaunchedEffect(dark) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            MaterialTheme(colorScheme = if (dark) darkColorScheme(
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
                val guide = remember(section, step, model.week, model.live, model.revision, model.busy) {
                    Tour(if (model.student) -1 else step, model) { next ->
                        step = next
                        if (next < 0) prefs.edit { putBoolean(section, true) }
                    }
                }
                Scaffold { padding ->
                    Column(Modifier.padding(padding).imePadding().fillMaxSize().padding(horizontal = 16.dp)) {
                        Box(Modifier.fillMaxWidth().height(4.dp)) {
                            if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                        if (model.progress.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(model.progress, Modifier.weight(1f))
                            TextButton({ model.stop = true }) { Text("Anhalten") }
                        }
                        if (model.notice.isNotEmpty()) Text(model.notice, Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.primary)
                        if (model.loginScreen) Login(model, guide) else key(model.user) { Plan(model, guide) }
                    }
                    if (!model.student && !model.busy && !model.setup) TourOverlay(guide)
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
        Spacer(Modifier.height(8.dp))
        Text("Wochenpläne und Bewertungen bleiben auf diesem Gerät.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val fieldShape = RoundedCornerShape(14.dp)
        OutlinedTextField(user, { user = it }, Modifier.fillMaxWidth().tip(guide, Tip.Login), label = { Text("Benutzername") },
            singleLine = true, shape = fieldShape)
        OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), label = { Text("Passwort") },
            singleLine = true, shape = fieldShape,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation())
        Row(Modifier.tip(guide, Tip.Keep), verticalAlignment = Alignment.CenterVertically) {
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
        if (vm.users.isEmpty()) OutlinedButton({ vm.demoMode() }, Modifier.tip(guide, Tip.Demo).fillMaxWidth().heightIn(min = 48.dp),
            enabled = !vm.busy) { Text("Offline-Demo ansehen") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            if (!vm.student) TextButton({ guide.move(0) }) { Text("Anleitung") }
            TextButton({ privacy = true }) { Text("Datenschutz") }
            Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (privacy) AlertDialog(onDismissRequest = { privacy = false },
            title = { Text("Datenschutz") },
            text = { Text("Die App sendet Anmeldedaten und bestätigte Änderungen direkt über HTTPS an meinIBS. Es gibt keine Analyse- oder Werbedienste. Die Offline-Demo sendet keine Daten.\n\nMit „Angemeldet bleiben“ speichert die App die Zugangsdaten verschlüsselt mit dem Android Keystore und meldet dich beim Laden des Plans automatisch an. Abmelden entfernt die gespeicherten Zugangsdaten. Die verschlüsselte PIN und die Freigaben für den Schülermodus bleiben auf dem Gerät. Sie gelten für alle Konten und werden nicht an meinIBS gesendet. Wer Zugriff auf das entsperrte Gerät hat, kann zwischen angemeldeten Konten wechseln und den zuletzt gespeicherten Plan offline lesen.\n\nPläne mit Preisen, Guthaben und Einstellungen liegen im privaten App-Speicher. Zum Löschen unter Konto die Löschoption wählen und das aktive Konto abmelden. Die Daten bei meinIBS bleiben erhalten.",
                Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton({ privacy = false }) { Text("Schließen") } })

    }
}

private fun LocalDate.label(pattern: String) = format(DateTimeFormatter.ofPattern(pattern, Locale.GERMANY))
internal fun LocalDate.range() = "KW " + get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) + " · " +
    label("dd.MM.") + " – " + plusDays(6).label("dd.MM.yyyy")

@Composable
private fun Plan(vm: PlanModel, guide: Tour) {
    // A completed PIN check may only open the menu in the same foreground session.
    val access = vm.accessGeneration
    var archive by remember(access) { mutableStateOf(false) }
    var accounts by remember(vm.student, access) { mutableStateOf(false) }
    var askPin by remember(access) { mutableStateOf(false) }
    fun openAccounts() {
        if (vm.student) askPin = true else accounts = true
    }
    val week = vm.week
    val booked = vm.preference("booked") == "true"
    val weekdays = vm.visibleWeekdays()
    var chooseDays by rememberSaveable { mutableStateOf(false) }
    if (chooseDays) WeekdayDialog(weekdays, { chooseDays = false }) { selected ->
        vm.put("weekdays", encodeWeekdays(selected))
        chooseDays = false
    }
    val dates = remember(vm.revision) { vm.dates() }
    val free = !vm.busy
    val shortName = vm.headerName
    val showPrices = vm.showPrices
    val showBalance = !vm.sample && vm.allows(StudentPermission.BALANCE)
    val showAppearance = (vm.student || vm.sample) && vm.allows(StudentPermission.THEME)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val accountModifier = Modifier.weight(1f).tip(guide, Tip.Account).heightIn(min = 48.dp)
            .clickable(enabled = free && !vm.sample, onClickLabel = "Konten öffnen") { openAccounts() }
        // Accessibility can query the outgoing header after logout has cleared the account.
        val accountLabel = vm.accountLabel
        val accountName = Modifier.semantics { contentDescription = accountLabel }
        val density = LocalDensity.current
        val compact = LocalConfiguration.current.screenWidthDp / density.fontScale < 350
        if (showBalance || compact || showAppearance) {
            Column(accountModifier.padding(end = if (showBalance) 8.dp else 0.dp), verticalArrangement = Arrangement.Center) {
                Text("Mensaplan", fontWeight = FontWeight.Bold,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(shortName, accountName, color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleSmall, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            if (showBalance) Column(Modifier.padding(end = 8.dp).tip(guide, Tip.Balance), horizontalAlignment = Alignment.End) {
                Text("Guthaben", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(week?.balance ?: "unbekannt", style = MaterialTheme.typography.titleSmall)
            }
        } else {
            Row(accountModifier, verticalAlignment = Alignment.CenterVertically) {
                Text("Mensaplan · ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                Text(shortName, accountName.weight(1f), color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
        if (showAppearance) AppearanceButton(vm)
        if (vm.sample) {
            TextButton(vm::exitDemo, enabled = free, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("Demo beenden")
            }
        } else {
            IconButton({ openAccounts() }, Modifier.tip(guide, Tip.Student).width(if (vm.student) 56.dp else 48.dp),
                enabled = free, colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary)) {
                Row(Modifier.offset(x = if (showAppearance) (-4).dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_account_circle), "Konto öffnen", Modifier.size(24.dp))
                    if (vm.student) Icon(painterResource(R.drawable.student_lock), "Schülermodus aktiv", Modifier.size(16.dp))
                }
            }
        }
    }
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
            val source = if (active) week else remember(start, vm.revision) { vm.cached(start) }
            val page = remember(source, vm.student, vm.permissions) {
                if (vm.student) source?.studentView(vm.permissions) else source
            }
            val enabled = active && free && !pager.isScrollInProgress
            val list = rememberLazyListState()
            val tour = guide.takeIf { active && !vm.student }
            val days = page?.meals.orEmpty().groupBy { it.date }.filterKeys {
                LocalDate.parse(it).dayOfWeek in weekdays
            }
            val hidden = remember(page, weekdays) { page?.hiddenOrderDates(weekdays).orEmpty() }
            LaunchedEffect(tour) {
                val tip = tour?.current ?: return@LaunchedEffect
                val date = when (tip) {
                    Tip.Icon, Tip.Heart -> tour.dish?.date
                    Tip.Order -> tour.order?.date
                    else -> null
                }
                val item = days.keys.indexOf(date) + 1
                if (list.layoutInfo.visibleItemsInfo.none { it.index == item }) list.scrollToItem(item)
            }
            val links = weekLinks(start, vm.online, dates)
            LazyColumn(state = list, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 10.dp)) {
                item {
                    if (vm.sample) {
                        Text(start.range(), Modifier.tip(tour, Tip.Week), style = MaterialTheme.typography.titleMedium)
                    } else {
                        val weekTip = if (tour?.current == Tip.Widget) Tip.Widget else Tip.Week
                        WeekBar(start, links, enabled, Modifier.tip(tour, weekTip)) { target ->
                            scope.launch { pager.animateScrollToPage(pages.indexOf(target)) }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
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
                    if (!vm.sample && page != null) PlanAgeWarning(page, vm.online)
                    FlowRow(Modifier.tip(tour, Tip.Filter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlanFilter("Nur gebucht", booked) { vm.put("booked", (!booked).toString()) }
                        val filtered = weekdays.size < DayOfWeek.entries.size
                        PlanFilter(if (filtered) "Wochentage (${weekdays.size}/7)" else "Wochentage", filtered) {
                            chooseDays = true
                        }
                    }
                    if (hidden.isNotEmpty()) {
                        val datesText = hidden.joinToString { it.label("EE dd.MM.") }
                        TextButton({ chooseDays = true }, enabled = enabled) {
                            Text("Bestellungen an ausgeblendeten Tagen: $datesText · Filter ändern")
                        }
                    }
                }
                if (!active && page == null) item { Text("Woche wird beim Wechsel geladen …") }
                if (days.isEmpty() && page != null && free) item { Text("Keine Menüs sichtbar. Filter oder Woche prüfen.") }
                items(days.keys.toList(), key = { it }) { date ->
                    val day = LocalDate.parse(date)
                    val rows = days.getValue(date)
                    // Student mode clears ordering flags, so check availability on the original rows.
                    val lines = source?.day(date).orEmpty().filter {
                        source != null && source.showMeal(it, booked, vm.sample)
                    }.map { it.line }
                    val visible = rows.filter { it.line in lines }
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
                            if (visible.isEmpty()) Text(if (vm.sample && date == "2026-05-01") "Tag der Arbeit · Mensa geschlossen" else if (booked) "Keine Bestellung" else "Kein Essen buchbar")
                            visible.forEachIndexed { index, meal ->
                                if (index > 0) HorizontalDivider()
                                if (meal.placeholder) {
                                    Text(if (meal.delivered) "Essen geliefert" else "Essen gebucht")
                                } else Dish(vm, meal, source?.day(date)?.singleOrNull { it.line == meal.line }, active, tour, showPrices)
                            }
                        }
                    }
                }
                if (vm.sample && !vm.student) item {
                    TextButton({ guide.move(0) }) { Text("Anleitung") }
                }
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
            if (!vm.student) TextButton({ archive = false; vm.setup = true }, enabled = vm.online) { Text("Archiv importieren") }
        }, dismissButton = { TextButton({ archive = false }) { Text("Schließen") } })
    if (!vm.student && vm.setup && free && vm.online) Import(vm)
    if (askPin) StudentPinDialog(vm, accountAccess = true, dismiss = { askPin = false }) {
        askPin = false
        accounts = true
    }
    if (accounts) Accounts(vm, openArchive = { archive = true }, startGuide = { guide.move(0) }) {
        accounts = false
    }
    vm.confirm?.takeIf { vm.allowedAction(it) != null }?.let { meal ->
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
                    if (showPrices) MealPrice(it)
                    Spacer(Modifier.height(12.dp))
                    Text("Neu", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Text(meal.display, style = MaterialTheme.typography.titleMedium)
                if (showPrices) MealPrice(meal)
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
private fun PlanAgeWarning(page: Week, online: Boolean) {
    var stale by remember(page.stamp) { mutableStateOf(page.isStale(System.currentTimeMillis())) }
    LaunchedEffect(page.stamp) {
        while (!stale) {
            kotlinx.coroutines.delay(60_000)
            stale = page.isStale(System.currentTimeMillis())
        }
    }
    if (stale) Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.small) {
        val action = if (online) "Bitte aktualisieren." else "Zum Aktualisieren anmelden."
        Text("Dieser Plan ist mindestens 48 Stunden alt. $action", Modifier.padding(10.dp),
            style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Dish(vm: PlanModel, meal: Meal, original: Meal?, active: Boolean, tour: Tour?, showPrices: Boolean) {
    val rating = vm.preference("rating:" + meal.key)
    val action = if (active && vm.online && vm.live && original != null) vm.allowedAction(original) else null
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.widthIn(min = 56.dp).heightIn(min = 56.dp)) {
            IconButton({ vm.icons = meal }, enabled = !meal.placeholder && vm.allows(StudentPermission.ICON), modifier = Modifier.tip(tour?.takeIf { it.dish === meal }, Tip.Icon).semantics { contentDescription = "Symbol ändern" }) {
                DishIcon(vm.preference("icon:" + meal.key).ifEmpty { meal.automatic })
            }
            MenuSymbols(meal, Modifier.align(Alignment.BottomEnd))
        }
        val display = meal.display
        Column(Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 4.dp)) {
            Text(display.substringBefore('\n').removeSuffix(","), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if ('\n' in display) Text(display.substringAfter('\n'), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.widthIn(min = 48.dp).heightIn(min = 56.dp)
            .tip(tour?.takeIf { it.dish === meal }, Tip.Heart)
            .clickable(enabled = !meal.placeholder && vm.allows(StudentPermission.RATE),
                role = androidx.compose.ui.semantics.Role.Button) {
                vm.put("rating:" + meal.key, when (rating) { "+" -> "-"; "-" -> ""; else -> "+" })
            }.semantics {
                contentDescription = when (rating) { "+" -> "Lieblingsgericht"; "-" -> "Mag ich nicht"; else -> "Neutral" }
            }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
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
            if (showPrices) MealPrice(meal)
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
                if (meal.booked) OutlinedButton({ vm.confirm = original }, Modifier.tip(tour?.takeIf { it.order === meal }, Tip.Order), enabled = !vm.busy) { Text(action) }
                else FilledTonalButton({ vm.confirm = original }, Modifier.tip(tour?.takeIf { it.order === meal }, Tip.Order), enabled = !vm.busy) { Text(action) }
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
private fun MealPrice(meal: Meal) {
    meal.price?.takeIf { it.isNotBlank() }?.let {
        Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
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
