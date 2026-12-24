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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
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
            MaterialTheme(colorScheme = if (dark) Mahlzeit.dark else Mahlzeit.light) {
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
                    Column(Modifier.padding(padding).imePadding().fillMaxSize().padding(horizontal = 14.dp)) {
                        Box(Modifier.fillMaxWidth().height(4.dp)) {
                            if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                        if (model.progress.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(model.progress, Modifier.weight(1f))
                            TextButton({ model.stop = true }) { Text("Anhalten") }
                        }
                        if (model.notice.isNotEmpty()) Text(model.notice, Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.primary)
                        if (model.loginScreen) Login(model, guide) else key(model.account) { Plan(model, guide) }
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
            // The adaptive foreground includes transparent space for launcher masks.
            Box(Modifier.size(76.dp).scale(1.45f)) {
                Image(painterResource(R.drawable.lunch), null, Modifier.fillMaxSize())
            }
            Column {
                Text("Mahlzeit!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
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

internal fun LocalDate.label(pattern: String) = format(DateTimeFormatter.ofPattern(pattern, Locale.GERMANY))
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
    val dates = vm.dates()
    val free = !vm.busy
    val shortName = vm.headerName
    val showPrices = vm.showPrices
    val showBalance = !vm.sample && vm.allows(StudentPermission.BALANCE)
    val accountLabel = vm.accountLabel
    val scale = LocalDensity.current.fontScale
    val compactHeader = LocalConfiguration.current.screenWidthDp / scale < 350
    val title: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier.tip(guide, Tip.Account).heightIn(min = 48.dp)
            .clickable(enabled = free && !vm.sample, onClickLabel = "Konten öffnen") { openAccounts() }) {
            Text("Mahlzeit!", fontWeight = FontWeight.Black, fontSize = if (compactHeader) 26.sp else 34.sp, lineHeight = if (compactHeader) 30.sp else 38.sp)
            val balance = if (showBalance) " · Guthaben " + (week?.balance ?: "unbekannt") else ""
            Text(shortName + balance, Modifier.tip(guide, Tip.Balance).semantics {
                contentDescription = accountLabel + balance
            }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        title(Modifier.weight(1f))
        if (vm.allows(StudentPermission.THEME)) AppearanceButton(vm)
        if (vm.sample && compactHeader) {
            IconButton(vm::exitDemo, enabled = free, modifier = Modifier
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))) {
                Icon(painterResource(R.drawable.close_demo), "Demo beenden")
            }
        } else if (vm.sample) {
            TextButton(vm::exitDemo, enabled = free, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("Demo beenden")
            }
        } else {
            IconButton({ openAccounts() }, Modifier.tip(guide, Tip.Student).width(if (vm.student) 56.dp else 48.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)), enabled = free) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
            val source = if (active) week else key(start) {
                produceState<Week?>(null, dates) { value = vm.cached(start) }.value
            }
            val page = remember(source, vm.student, vm.permissions) {
                if (vm.student) source?.studentView(vm.permissions) else source
            }
            val enabled = active && free && !pager.isScrollInProgress
            val list = rememberLazyListState()
            val tour = guide.takeIf { active && !vm.student }
            val currentDay = today().toString()
            val highlight = source?.day(currentDay).orEmpty().any {
                !it.placeholder && source != null && source.showMeal(it, booked, vm.sample)
            }
            val days = page?.meals.orEmpty().groupBy { it.date }.filterKeys {
                LocalDate.parse(it).dayOfWeek in weekdays
            }.toSortedMap(compareBy<String> { !highlight || it != currentDay }.thenBy { it })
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
                        WeekBar(start, links, enabled, Modifier.tip(tour, weekTip), { vm.load(monday(today())) }) { target ->
                            scope.launch { pager.animateScrollToPage(pages.indexOf(target)) }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                page?.let {
                                    Text(planTime(it.stamp, active && vm.live),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            TextButton({ if (vm.online) vm.load(start) else vm.loginScreen = true }, enabled = enabled) {
                                Text(if (vm.online) "Aktualisieren" else "Anmelden")
                            }
                        }
                    }
                    if (!vm.sample && page != null) PlanAgeWarning(page, vm.online)
                    if (page != null && page.uncertainDays.isNotEmpty()) {
                        val datesText = page.uncertainDays.sorted().joinToString { LocalDate.parse(it).label("dd.MM.") }
                        Text("Bestellstatus am $datesText unklar. Bitte vor weiteren Änderungen im Portal prüfen.",
                            color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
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
                itemsIndexed(days.keys.toList(), key = { _, date -> date }) { position, date ->
                    val day = LocalDate.parse(date)
                    val plan = requireNotNull(page)
                    val uncertain = date in plan.uncertainDays
                    val rows = days.getValue(date)
                    // Student mode clears ordering flags, so check availability on the original rows.
                    val lines = source?.day(date).orEmpty().filter {
                        source != null && source.showMeal(it, booked, vm.sample)
                    }.map { it.line }
                    val visible = rows.filter { it.line in lines }
                    val closed = visible.isEmpty() && rows.any {
                        it.reason.contains("geschlossen", true) || it.message.contains("geschlossen", true)
                    }
                    val todayMeals = visible.filter { date == currentDay && !it.placeholder }
                        .sortedByDescending { it.booked || it.delivered }
                    val rest = visible - todayMeals.toSet()
                    val messages = rows.map { it.message }.filter { it.isNotBlank() }.distinct()
                    val style = MaterialTheme.colorScheme
                    val dark = style.surface == Mahlzeit.dark.surface
                    val offset = if (highlight && days.firstKey() == currentDay) 1 else 0
                    Column(Modifier.fillMaxWidth().animateItem(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (uncertain && visible.isNotEmpty() && visible.none { it.booked || it.delivered }) {
                            Text(day.label("EE dd.MM.") + " · Bestellstatus unklar",
                                color = style.error, fontWeight = FontWeight.Bold)
                        } else if (date in plan.savedDays) {
                            Text(day.label("EE dd.MM.") + " · " + planTime(plan.dayStamp(date), false),
                                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                        if (todayMeals.isNotEmpty()) {
                            val choosingMeal = todayMeals.none { it.booked || it.delivered }
                            Surface(color = Mahlzeit.todayCard(dark), contentColor = Color.White,
                                shape = RoundedCornerShape(48.dp, 48.dp, 48.dp, 16.dp)) {
                                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (choosingMeal) Text("Heute gibt’s · " + day.label("dd.MM."),
                                        fontSize = 20.sp, fontWeight = FontWeight.Black)
                                    todayMeals.forEachIndexed { index, meal ->
                                        if (index > 0) HorizontalDivider(color = Color.White.copy(alpha = .3f))
                                        Dish(vm, plan, meal, source?.day(date)?.singleOrNull { it.line == meal.line },
                                            active, tour, showPrices, index, blueCard = true)
                                    }
                                    messages.forEach { Text(it) }
                                }
                            }
                        }
                        if (closed) {
                            val note = messages.ifEmpty { listOf(if (vm.sample && date == "2026-05-01")
                                "Tag der Arbeit · Mensa geschlossen" else "Mensa geschlossen") }
                            Text(day.label("EE, dd.MM.") + " · " + note.joinToString(" · "),
                                Modifier.fillMaxWidth().background(Mahlzeit.accentOrange(dark), RoundedCornerShape(40.dp))
                                    .padding(horizontal = 24.dp, vertical = 18.dp),
                                color = Mahlzeit.onOrange, fontWeight = FontWeight.ExtraBold)
                        } else if (rest.isNotEmpty() || visible.isEmpty()) {
                            val shape = if ((position - offset) % 2 == 0) RoundedCornerShape(16.dp, 48.dp, 16.dp, 16.dp)
                                else RoundedCornerShape(48.dp, 16.dp, 16.dp, 16.dp)
                            Surface(color = style.surface, shape = shape) {
                                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(day.label("dd"), Modifier.alignByBaseline(), color = style.primary,
                                            fontWeight = FontWeight.Black, fontSize = 40.sp, lineHeight = 44.sp)
                                        Text(day.label("EEEE"), Modifier.alignByBaseline(), fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp)
                                    }
                                    if (todayMeals.isEmpty()) messages.forEach { Text(it) }
                                    if (visible.isEmpty()) Text(when {
                                        uncertain -> "Bestellstatus unklar"
                                        booked -> "Keine Bestellung"
                                        else -> "Kein Essen buchbar"
                                    })
                                    rest.forEachIndexed { index, meal ->
                                        if (index > 0) HorizontalDivider(color = style.background, thickness = 2.dp)
                                        if (meal.placeholder) Text(when {
                                            uncertain -> "Status unklar"
                                            meal.delivered -> "Essen geliefert"
                                            else -> "Essen gebucht"
                                        })
                                        else Dish(vm, plan, meal, source?.day(date)?.singleOrNull { it.line == meal.line },
                                            active, tour, showPrices, position - offset + index)
                                    }
                                }
                            }
                        }
                    }
                }
                if (vm.sample && !vm.student) item {
                    TextButton({ guide.move(0) }) { Text("Anleitung") }
                }
                item { Text("Mahlzeit " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ") · Inoffiziell",
                    style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
    if (archive) AlertDialog(onDismissRequest = { archive = false }, title = { Text("Gespeicherte Wochen") },
        text = {
            LazyColumn(Modifier.heightIn(max = 350.dp)) {
                if (dates.isEmpty()) item { Text("Noch keine Wochen gespeichert.") }
                items(dates.asReversed()) { date ->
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
    vm.confirm?.let { meal ->
        val action = vm.allowedAction(meal) ?: return@let
        val old = week?.day(meal.date)?.firstOrNull { it.booked && it != meal }
        AlertDialog(onDismissRequest = { vm.confirm = null }, containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(action.label + "?") },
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
                                    Modifier.weight(1f).height(56.dp)) {
                                    DishIcon(icon, if (icon in illustrations) 48.dp else 40.dp)
                                }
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

private fun planTime(stamp: Long, live: Boolean): String {
    if (stamp <= 0) return "Stand unbekannt"
    val formatted = Instant.ofEpochMilli(stamp).atZone(berlin).format(DateTimeFormatter.ofPattern("dd.MM. · HH:mm"))
    return (if (live) "Stand " else "Gespeichert ") + formatted
}

@Composable
private fun PlanAgeWarning(page: Week, online: Boolean) {
    val oldest = page.oldestStamp
    if (oldest <= 0) return
    var stale by remember(oldest) { mutableStateOf(page.isStale(System.currentTimeMillis())) }
    LaunchedEffect(oldest) {
        while (!stale) {
            val remaining = oldest + planMaxAge - System.currentTimeMillis()
            kotlinx.coroutines.delay(remaining.coerceIn(1L, 60_000L))
            stale = page.isStale(System.currentTimeMillis())
        }
    }
    if (stale) Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.small) {
        val action = if (online) "Bitte aktualisieren." else "Zum Aktualisieren anmelden."
        val warning = if (page.savedDays.isEmpty()) "Dieser Plan ist mindestens 48 Stunden alt."
            else "Teile dieses Plans sind mindestens 48 Stunden alt."
        Text("$warning $action", Modifier.padding(10.dp),
            style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Dish(vm: PlanModel, plan: Week, meal: Meal, original: Meal?, active: Boolean, tour: Tour?, showPrices: Boolean,
    index: Int, blueCard: Boolean = false) {
    val ordered = meal.booked || meal.delivered
    val featured = blueCard && ordered
    val rating = vm.preference("rating:" + meal.key)
    val action = if (active && original != null) vm.allowedAction(original) else null
    val dark = MaterialTheme.colorScheme.surface == Mahlzeit.dark.surface
    val width = LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale
    val compact = width < 340
    val offerBelow = width < 390
    val picture: @Composable () -> Unit = {
        val size = if (!featured) (if (compact) 68.dp else 72.dp) else if (compact) 88.dp else 128.dp
        val shape = if (featured) todayBadge else CircleShape
        Box(Modifier.size(size)
                .background(if (featured) Mahlzeit.accentOrange(dark) else Mahlzeit.dishColor(index, dark), shape)
                .tip(tour?.takeIf { it.dish === meal }, Tip.Icon)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = size / 2),
                    enabled = vm.allows(StudentPermission.ICON),
                    onClickLabel = "Symbol ändern"
                ) { vm.icons = meal },
                contentAlignment = Alignment.Center) {
            val icon = vm.preference("icon:" + meal.key).ifEmpty { meal.automatic }
            val scale = if (icon in illustrations) if (featured) .96f else .95f else .72f
            DishIcon(icon, size * scale)
        }
    }
    val heartButton: @Composable () -> Unit = {
        Box(Modifier.size(48.dp)
            .tip(tour?.takeIf { it.dish === meal }, Tip.Heart)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 22.dp),
                enabled = !meal.placeholder && vm.allows(StudentPermission.RATE),
                role = androidx.compose.ui.semantics.Role.Button
            ) {
                vm.put("rating:" + meal.key, when (rating) { "+" -> "-"; "-" -> ""; else -> "+" })
            }.semantics {
                contentDescription = when (rating) { "+" -> "Lieblingsgericht"; "-" -> "Mag ich nicht"; else -> "Neutral" }
            }, contentAlignment = Alignment.Center) {
            AnimatedContent(rating, transitionSpec = {
                (scaleIn(tween(170), initialScale = 0.62f) + fadeIn(tween(140))) togetherWith
                    (scaleOut(tween(100), targetScale = 0.8f) + fadeOut(tween(90)))
            }, label = "Bewertung") { state ->
                val drawable = when (state) {
                    "+" -> R.drawable.heart_favorite
                    "-" -> R.drawable.thumb_down
                    else -> R.drawable.heart_neutral
                }
                    val iconSize = if (featured) 26.dp else 22.dp
                    Box(Modifier.padding(2.dp), contentAlignment = Alignment.Center) {
                        Icon(painterResource(drawable), null, Modifier.offset(y = 1.5.dp).size(iconSize),
                            tint = Color(if (dark || blueCard) 0x55132034 else 0x40132034))
                        Icon(painterResource(drawable), null, Modifier.size(iconSize),
                            tint = Mahlzeit.ratingTint(state, dark, blueCard))
                    }
            }
        }
    }
    val display = meal.display
    val description: @Composable () -> Unit = {
        Text(display.substringBefore('\n').removeSuffix(","),
            fontWeight = if (featured) FontWeight.Black else FontWeight.ExtraBold,
            fontSize = if (featured) 30.sp else 17.sp, lineHeight = if (featured) 33.sp else 20.sp,
            style = LocalTextStyle.current.copy(hyphens = androidx.compose.ui.text.style.Hyphens.Auto))
        if ('\n' in display) Text(display.substringAfter('\n'), fontSize = 13.sp, lineHeight = 17.sp)
    }
    val price = meal.price?.takeIf { showPrices && it.isNotBlank() }
    val dishPicture: @Composable () -> Unit = {
        Box(Modifier.padding(top = if (featured) 0.dp else 6.dp, end = if (featured) 0.dp else 10.dp,
            bottom = if (featured) 0.dp else 4.dp)) {
            picture()
            MenuSymbols(meal, Modifier.align(Alignment.BottomStart).offset(
                x = if (featured) (-4).dp else (-12).dp, y = if (featured) 0.dp else 4.dp))
            Box(Modifier.align(Alignment.TopEnd).offset(x = if (featured) 15.dp else 23.dp,
                y = if (featured) (-11).dp else (-15).dp)) {
                heartButton()
            }
        }
    }
    val actionButton: @Composable () -> Unit = {
        if (action != null) {
            Surface(onClick = {
                if (original != null && vm.allowedAction(original) == action) {
                    vm.confirm = original
                }
            }, modifier = Modifier.tip(tour?.takeIf { it.order === meal }, Tip.Order).minimumInteractiveComponentSize(),
                enabled = !vm.busy, shape = RoundedCornerShape(18.dp),
                color = if (blueCard) Color.White else MaterialTheme.colorScheme.primary,
                contentColor = if (blueCard) Mahlzeit.todayCard(dark) else MaterialTheme.colorScheme.onPrimary) {
                Box(Modifier.heightIn(min = 38.dp).padding(horizontal = if (compact) 10.dp else 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center) {
                    Text(action.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    val offer: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.End) {
            actionButton()
            if (price != null) Text(price, Modifier.padding(end = 4.dp),
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (featured) 6.dp else 0.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!featured) dishPicture()
            Column(Modifier.weight(1f)) {
                if (featured) Text("Heute gibt’s · " + LocalDate.parse(meal.date).label("dd.MM."),
                    fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (!compact || !featured) description()
            }
            if (featured) dishPicture()
            else if (!ordered && !offerBelow && (action != null || price != null)) offer()
        }
        if (compact && featured) description()
        if (ordered || (offerBelow && (action != null || price != null))) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalArrangement = Arrangement.Center) {
                if (ordered) {
                    val status = plan.orderStatus(meal)
                    val uncertain = meal.date in plan.uncertainDays
                    val count = meal.quantity?.takeIf { it > 1 }?.let { " × $it" }.orEmpty()
                    val cost = if (price != null) " · $price" else ""
                    Text(status + count + cost, Modifier.align(Alignment.CenterVertically)
                        .background(if (uncertain) Mahlzeit.accentOrange(dark) else Mahlzeit.bookedBg(dark), RoundedCornerShape(22.dp))
                        .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = 8.dp),
                        fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge,
                        color = if (uncertain) Mahlzeit.onOrange else Mahlzeit.onBooked)
                } else if (price != null) {
                    Text(price, Modifier.align(Alignment.CenterVertically),
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                actionButton()
            }
        }
    }
    if (meal.reason.isNotEmpty() && meal.reason != "Bestellung geliefert")
        Text(meal.reason, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun DishIcon(icon: String, size: androidx.compose.ui.unit.Dp = 40.dp) {
    val image = illustrations[icon]
    if (image == null) {
        val symbolSize = with(LocalDensity.current) { (size * .72f).toSp() }
        Text(icon, fontSize = symbolSize, lineHeight = symbolSize, style = shadowedEmoji(size * .045f))
    } else {
        val context = LocalContext.current
        val pixels = with(LocalDensity.current) { (size / .85f).roundToPx() }
        val bitmap = remember(context, image.first, pixels) { context.dishArtwork(image.first, pixels).asImageBitmap() }
        Image(bitmap, image.second, Modifier.requiredSize(size / .85f))
    }
}

@Composable
private fun shadowedEmoji(radius: androidx.compose.ui.unit.Dp): androidx.compose.ui.text.TextStyle {
    val px = with(LocalDensity.current) { radius.toPx() }
    return LocalTextStyle.current.copy(shadow = androidx.compose.ui.graphics.Shadow(
        Color(0xB8132034), androidx.compose.ui.geometry.Offset(0f, px * .6f), px * 1.35f))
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
    val badges = meal.menuLabels
    if (badges.isEmpty()) return
    val badgeSize = if (badges.size > 2) 20.dp else 26.dp
    val labels = badges.map { it.substringAfter(' ') }
    var expanded by remember(meal.title) { mutableStateOf(false) }
    Box(modifier) {
        Column(Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(bounded = false, radius = 18.dp),
            onClickLabel = "Menükennzeichen anzeigen",
            role = androidx.compose.ui.semantics.Role.Button
        ) { expanded = true }
            .semantics { contentDescription = labels.joinToString() },
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (badges.size > 2) Box(Modifier.size(badgeSize)
                .shadow(2.dp, CircleShape, ambientColor = Color(0xFF132034), spotColor = Color(0xFF132034))
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center) {
                Text("+${badges.size - 2}", color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            badges.take(2).asReversed().forEach { label ->
                Box(Modifier.size(badgeSize), contentAlignment = Alignment.Center) {
                    val size = with(LocalDensity.current) { (badgeSize * .76f).toSp() }
                    Text(label.substringBefore(' '), fontSize = size, lineHeight = size * 1.15f,
                        style = shadowedEmoji(1.6.dp))
                }
            }
        }
        if (expanded) Popup(
            alignment = Alignment.TopStart,
            offset = IntOffset(with(LocalDensity.current) { 30.dp.roundToPx() },
                with(LocalDensity.current) { (-4).dp.roundToPx() }),
            onDismissRequest = { expanded = false },
            properties = PopupProperties(focusable = true)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shadowElevation = 4.dp
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    badges.forEach { entry ->
                        Text(entry, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
