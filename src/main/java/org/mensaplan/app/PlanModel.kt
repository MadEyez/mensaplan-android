package org.mensaplan.app

import androidx.core.content.edit

import android.app.Application
import android.content.Context
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

fun defaultArchiveStart(day: LocalDate) = monday(day).minusWeeks(12)

fun archiveWeeks(first: LocalDate, current: LocalDate): List<LocalDate> =
    generateSequence(current.minusWeeks(1)) { it.minusWeeks(1) }
        .takeWhile { it >= monday(first) }.toList()

fun Week.archive(first: LocalDate) = copy(balance = null, meals = meals.mapNotNull {
    val meal = it.copy(title = it.title.removeSuffix("Monat geschlossen").trim())
    meal.takeIf { LocalDate.parse(it.date) >= first && !it.placeholder && it.title.isNotBlank() }
})

private val demo = Week("2026-04-27", listOf(
    Meal("2026-04-27","1","Spaghetti, mit Tomatensoße «V»",true,"Bestellung geliefert","3,50 €"),
    Meal("2026-04-27","2","Rindergulasch, mit Brot «R»",false),
    Meal("2026-04-28","1","Ofenkartoffel, mit Kräuterquark «V»",true),
    Meal("2026-04-28","2","Reispfanne mit Geflügel «G»",false),
    Meal("2026-04-29","1","Linsencurry, mit Reis «V»",true,price="3,80 €"),
    Meal("2026-04-30","1","Kartoffelgratin mit Schinken, Gurkensalat «S»",false),
    Meal("2026-04-30","2","Salatteller. Tagestopping heute: Thunfisch «F»",false),
    Meal("2026-05-01","1","Tag der Arbeit",false,"Mensa geschlossen")
))

private val demoWeeks = listOf(demo, Week("2026-05-04", listOf(
    Meal("2026-05-04", "1", "Gemüselasagne «V»", true),
    Meal("2026-05-04", "2", "Fischstäbchen, mit Kartoffelpüree «F»", false),
    Meal("2026-05-05", "1", "Hähnchenfrikassee, mit Reis «G»", true),
    Meal("2026-05-06", "1", "Kartoffelpuffer, mit Apfelmus «V»", true),
    Meal("2026-05-07", "1", "Salatteller. Tagestopping, Feta «V»", true),
    Meal("2026-05-08", "1", "Spätzle, mit Pilzsoße «V»", false)
))).associateBy { LocalDate.parse(it.start) }

class PlanModel internal constructor(app: Application, private val sessions: Sessions) : AndroidViewModel(app) {
    constructor(app: Application) : this(app, Sessions())

    private val context = app
    private val vault = LoginVault(app)
    val remembered get() = account?.let(vault::containsId) == true
    fun forget() {
        account?.let(vault::removeId)
        if (user.isEmpty()) online = false
        notice = "Automatische Anmeldung für dieses Konto deaktiviert."
    }
    private suspend fun read(start: LocalDate): Week {
        // A locked Keystore may have prevented restoration at startup.
        if (user.isEmpty()) {
            val id = requireNotNull(account)
            val name = withContext(Dispatchers.IO) { vault.username(id) }
            sessions.restore(name)
            user = name
        }
        val name = user
        return try {
            withContext(Dispatchers.IO) { sessions.read(name, start) { vault.password(name) } }
        } catch (rejected: CredentialsRejected) {
            // Only a rejected automatic login invalidates this saved password.
            vault.remove(name)
            sessions.remove(name)
            context.removeWidgetAccount(accountId(name), false)
            online = false
            live = false
            throw rejected
        }
    }
    var user by mutableStateOf("")
        private set
    val users get() = sessions.users
    private val portal get() = sessions.client(user)
    private val settings = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val pins = LoginVault(app, "student-pin-v1")
    internal var student by mutableStateOf(settings.getBoolean("student", false))
        private set
    internal var accessGeneration by mutableIntStateOf(0)
        private set

    internal var permissions by mutableStateOf(
        settings.getStringSet("studentPermissions", null)?.let { names ->
            StudentPermission.entries.filterTo(mutableSetOf()) { it.name in names }
        } ?: defaultPermissions
    )
        private set

    internal val showPrices get() = showMealPrices(student, permissions, preference("prices") == "true")

    internal fun allows(permission: StudentPermission) = !student || permission in permissions

    // Only called from the PIN-protected account sheet.
    internal fun savePermissions(value: Set<StudentPermission>) {
        settings.edit { putStringSet("studentPermissions", value.map { it.name }.toSet()) }
        permissions = value
        context.refreshWidgets()
        confirm = null
    }

    internal fun allowedAction(target: Meal): String? {
        val action = week?.action(target)
        return if (student) studentAction(action, permissions) else action
    }

    internal fun lockStudentAccess() {
        if (student) accessGeneration++
    }

    internal val hasPin get() = student || pins.contains("student")

    internal var attempts by mutableStateOf(PinAttempts(
        settings.getInt("pinFailures", 0), settings.getLong("pinUntil", 0L)
    ))
        private set

    private suspend fun verifyExistingPin(pin: String): String? {
        val (next, error) = withContext(Dispatchers.IO) {
            attempts.verify(pin, System.currentTimeMillis()) {
                try { pins.password("student") } catch (_: VaultUnavailable) { null }
            }
        }
        if (next != attempts) {
            attempts = next
            settings.edit {
                putInt("pinFailures", next.failures)
                putLong("pinUntil", next.until)
            }
        }
        return error
    }

    internal fun verifyStudentPin(pin: String, confirmation: String, accountAccess: Boolean, done: (String?) -> Unit) = runTask {
        val generation = accessGeneration
        val configured = accountAccess || hasPin
        if (student != accountAccess) return@runTask done("Bitte das Kontomenü erneut öffnen.")
        val validation = if (configured) verifyExistingPin(pin) else checkPin(pin, confirmation, false, null)
        val error = if (validation != null || accountAccess) validation else withContext(Dispatchers.IO) {
            try {
                if (!configured) pins.save("student", pin)
                check(settings.edit().putBoolean("student", true).commit())
                null
            } catch (_: Exception) {
                "Schülermodus konnte nicht gespeichert werden."
            }
        }
        if (error == null && !accountAccess) {
            confirm = null
            icons = null
            student = true
        }
        if (generation == accessGeneration) done(error)
    }

    internal fun changeStudentPin(current: String, replacement: String, confirmation: String,
                                  done: (String?) -> Unit) = runTask {
        val generation = accessGeneration
        val error = verifyExistingPin(current)
            ?: checkReplacement(current, replacement, confirmation)
            ?: withContext(Dispatchers.IO) {
                try {
                    pins.save("student", replacement)
                    null
                } catch (_: Exception) {
                    "Die neue PIN konnte nicht gespeichert werden."
                }
            }
        if (error == null) notice = "PIN geändert."
        if (generation == accessGeneration) done(error)
    }

    // The account sheet is only composed after PIN verification while student mode is on.
    internal fun disableStudentMode(close: () -> Unit) = runTask {
        if (!student) return@runTask
        if (withContext(Dispatchers.IO) { settings.edit().putBoolean("student", false).commit() }) {
            student = false
            close()
        } else {
            notice = "Schülermodus konnte nicht deaktiviert werden."
        }
    }

    internal var appearance by mutableStateOf(Appearance.entries.firstOrNull {
        it.name == settings.getString("appearance", null)
    } ?: Appearance.SYSTEM)
        private set

    internal fun chooseAppearance(value: Appearance) {
        settings.edit { putString("appearance", value.name) }
        appearance = value
        context.refreshWidgets()
    }

    private var account by mutableStateOf(settings.getString("last", null))
    private fun store() = getApplication<Application>().getSharedPreferences(
        "plan-" + requireNotNull(account), Context.MODE_PRIVATE)
    val headerName: String get() = if (sample) "Demo" else
        sessions.displayName(user, preference("alias")).ifBlank { accountLabel }
    val accountLabel: String get() {
        if (sample) return "Offline-Demo · Beispieldaten"
        val alias = sessions.displayName(user, preference("alias"))
        val id = user.ifEmpty { "Offline · " + account.orEmpty().take(6).uppercase() }
        return if (alias.isBlank()) id else "$alias · $id"
    }
    fun switchLabel(name: String): String {
        val alias = getApplication<Application>().getSharedPreferences(
            "plan-" + accountId(name), Context.MODE_PRIVATE).getString("alias", "").orEmpty()
        val label = sessions.displayName(name, alias)
        return if (label.isBlank()) name else "$label · $name"
    }
    val sample get() = account == "demo"
    val active get() = account != null
    var online by mutableStateOf(false)
        private set
    var week by mutableStateOf<Week?>(null)
        private set
    var live by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var notice by mutableStateOf("")
    var setup by mutableStateOf(false)
    var progress by mutableStateOf("")
    var stop by mutableStateOf(false)
    var revision by mutableIntStateOf(0)
    var confirm by mutableStateOf<Meal?>(null)
    var icons by mutableStateOf<Meal?>(null)
    var loginScreen by mutableStateOf(!active)
    val first get() = preference("first").ifEmpty { defaultArchiveStart(today()).toString() }
    private val current get() = monday(today())

    init {
        if (active) {
            account?.let { context.registerWidgetAccount(it) }
            week = cached(initialWeek(today())) ?: dates().lastOrNull()?.let { cached(it) }
            loginScreen = week == null
        }
        runTask {
            val names = withContext(Dispatchers.IO) { vault.restore() }
            names.forEach {
                sessions.restore(it)
                context.registerWidgetAccount(accountId(it))
            }
            val last = names.find { accountId(it) == account }
            if (last != null) activate(last)
            else if (remembered) {
                // Allow a retry for this account, never fall back to another login.
                online = true
                loginScreen = false
                throw VaultUnavailable()
            }
        }
    }

    internal fun cached(start: LocalDate) = if (sample) demoWeeks[start] else store().getString("week:$start", null)?.let {
        runCatching { Json.decodeFromString<Week>(it) }.getOrNull()
    }
    fun dates() = if (sample) demoWeeks.keys.sorted() else store().all.keys.filter { it.startsWith("week:") }
        .map { LocalDate.parse(it.substringAfter(':')) }.sorted()
    private fun save(value: Week): Week {
        store().edit { putString("week:" + value.start, Json.encodeToString(value)) }
        revision++
        return value
    }
    fun preference(key: String): String {
        revision
        return store().getString(key, "").orEmpty()
    }
    fun put(key: String, value: String) {
        if (student && key != "alias" && !studentPreferenceAllowed(key, permissions)) return
        store().edit { putString(key, value) }
        if (key == "alias" || key.startsWith("icon:")) context.refreshWidgets()
        revision++
    }

    private fun runTask(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        notice = ""
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: CredentialsRejected) {
                notice = "Anmeldung abgelehnt. Bitte Zugangsdaten prüfen."
            } catch (_: LoginRequired) {
                live = false
                if (!remembered) {
                    sessions.remove(user)
                    online = false
                }
                notice = if (remembered) "Sitzung abgelaufen. Bitte aktualisieren."
                    else "Sitzung abgelaufen. Bitte erneut anmelden."
            } catch (_: VaultUnavailable) {
                live = false
                notice = "Gespeicherte Anmeldung nicht verfügbar. Bitte später aktualisieren."
            } catch (_: PortalError) {
                notice = "meinIBS konnte die Anfrage nicht ausführen. Bitte im Portal prüfen."
            } catch (_: IOException) {
                notice = "meinIBS nicht erreichbar. Verbindung prüfen und erneut laden."
            } catch (_: Exception) {
                notice = "Die Portaldaten sind unvollständig oder ungültig."
            } finally {
                // A background read can renew the login and supply a new guest name.
                revision++
                progress = ""
                busy = false
                if (online && user in users) {
                    context.registerWidgetAccount(accountId(user))
                }
                context.refreshWidgets()
            }
        }
    }

    fun login(user: String, password: String, rememberLogin: Boolean) = runTask {
        val name = user.trim()
        val client = withContext(Dispatchers.IO) { sessions.authenticate(name, password) }
        if (rememberLogin) {
            val stored = withContext(Dispatchers.IO) {
                runCatching { vault.save(name, password) }.isSuccess
            }
            if (!stored) {
                notice = "Anmeldung konnte nicht sicher gespeichert werden."
            }
        } else vault.remove(name)
        sessions.register(name, client)
        activate(name)
    }

    suspend fun openWidget(id: Int) {
        snapshotFlow { busy }.first { !it }
        val target = context.widgetAccount(id) ?: return
        if (student && target != account) return
        val name = users.firstOrNull { accountId(it) == target }
        val start = monday(today())
        if (sample) exitDemo()
        if (name != null && target != account) {
            runTask { activate(name, start) }
            return
        }
        if (target != account) {
            online = false
            live = false
            user = ""
            account = target
            settings.edit { putString("last", target) }
            week = cached(start) ?: dates().lastOrNull()?.let { cached(it) }
            setup = false
            revision++
        }
        confirm = null
        icons = null
        if (online || week != null) {
            loginScreen = false
            load(start)
        }
    }

    fun switchTo(name: String) = runTask { activate(name) }

    private suspend fun activate(name: String, start: LocalDate = initialWeek(today())) {
        require(name in users)
        user = name
        account = accountId(name)
        confirm = null
        icons = null
        revision++
        settings.edit { putString("last", account) }
        online = true
        loginScreen = false
        week = cached(start) ?: dates().lastOrNull()?.let { cached(it) }
        setup = !student && preference("configured").isEmpty()
        fetch(start)
    }
    private data class OfflinePlan(val account: String?, val week: Week?)
    private var beforeDemo: OfflinePlan? = null

    fun demoMode() {
        if (busy || sample || sessions.users.isNotEmpty()) return
        beforeDemo = OfflinePlan(account, week)
        account = "demo"
        week = demo
        live = false
        online = false
        loginScreen = false
        notice = ""
    }
    // A demo is temporary. Keep the saved account and its selected offline week.
    fun exitDemo() {
        if (!sample || busy) return
        val previous = beforeDemo
        beforeDemo = null
        account = previous?.account
        week = previous?.week
        loginScreen = true
        live = false
        online = false
        notice = ""
        confirm = null
        icons = null
        revision++
    }

    fun logout(erase: Boolean, all: Boolean = false) {
        if (busy) return
        if (erase) store().edit { clear() }
        settings.edit { remove("last") }
        context.removeWidgetAccount(account, all)
        if (all) {
            vault.clear()
            sessions.clear()
        } else {
            if (!sample) account?.let(vault::removeId)
            sessions.remove(user)
        }
        user = ""
        account = null
        week = null
        online = false
        live = false
        loginScreen = true
        notice = ""
        setup = false
        confirm = null
        icons = null
        users.firstOrNull()?.let { switchTo(it) }
    }
    private suspend fun fetch(start: LocalDate) {
        live = false
        val local = cached(start)
        if (local != null) week = local
        if (!online) {
            if (local == null) notice = "Diese Woche ist noch nicht gespeichert."
            return
        }
        val value = read(start)
        week = if (value.meals.isEmpty() && local != null) local else save(value.preserve(local))
        live = value.meals.isNotEmpty() && week?.complete == true
        if (!live) notice = "Gespeicherte Daten – aktuelle Angaben fehlen."
    }
    fun load(start: LocalDate) = runTask { fetch(start) }
    fun openArchive(start: LocalDate) {
        week = cached(start)
        notice = ""
        live = false
    }
    fun skip() {
        setup = false
        put("configured", "yes")
    }
    fun importFrom(date: LocalDate) = runTask {
        setup = false
        put("first", date.toString())
        stop = false
        val added = importArchive(date, current,
            stopped = { stop },
            completed = { preference("done:$it") == date.toString() },
            read = { read(it) },
            progress = { done, total -> progress = "Archiv · $done von $total Wochen" },
            persist = { start, data ->
                if (data.meals.isNotEmpty()) {
                    save(data.preserve(cached(start), keepMissing = true))
                }
                put("done:$start", date.toString())
                delay(200)
            })
        if (!stop) skip()
        notice = (if (stop) "Import angehalten." else "Import abgeschlossen.") +
            " $added Wochen gespeichert."
    }
    fun submit() {
        val target = confirm ?: return
        confirm = null
        val shown = week ?: return
        if (!live || !online || busy || allowedAction(target) == null) return
        live = false
        runTask {
            val result = withContext(Dispatchers.IO) { portal.change(shown, target) }
            week = save(result.week)
            live = result.week.complete && result.status != ChangeStatus.UNKNOWN
            notice = result.status.message
        }
    }
}

suspend fun importArchive(
    first: LocalDate, current: LocalDate, stopped: () -> Boolean,
    completed: (LocalDate) -> Boolean, read: suspend (LocalDate) -> Week,
    progress: (Int, Int) -> Unit, persist: suspend (LocalDate, Week) -> Unit
): Int {
    val starts = archiveWeeks(first, current)
    var added = 0
    for ((index, start) in starts.withIndex()) {
        if (stopped()) break
        if (completed(start)) continue
        progress(index + 1, starts.size)
        val data = read(start).archive(first)
        persist(start, data)
        if (data.meals.isNotEmpty()) added++
    }
    return added
}
