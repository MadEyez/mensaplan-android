package org.mensaplan.app

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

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

private val demoDates = demoWeeks.keys.sorted()

class PlanModel internal constructor(
    app: Application, private val sessions: Sessions,
    private val settings: SharedPreferences = app.getSharedPreferences("settings", Context.MODE_PRIVATE),
    private val vault: LoginVault = LoginVault(app)
) : AndroidViewModel(app) {
    constructor(app: Application) : this(app, Sessions())

    private val context = app
    val remembered get() = account?.let(vault::containsId) == true
    private class RemovalFailed : Exception()

    private suspend fun removeLogin(id: String, all: Boolean = false) {
        val removed = withContext(Dispatchers.IO) { if (all) vault.clear() else vault.removeId(id) }
        if (!removed) throw RemovalFailed()
    }

    fun forget() = runTask {
        removeLogin(account ?: return@runTask)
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
            sessions.remove(name)
            context.removeWidgetAccount(accountId(name), false)
            online = false
            refreshed = false
            removeLogin(accountId(name))
            throw rejected
        }
    }
    var user by mutableStateOf("")
        private set
    val users get() = sessions.users
    private val portal get() = sessions.client(user)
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

    private val access by derivedStateOf { PlanAccess(student, permissions) }
    internal val showPrices get() = access.showPrices(preference("prices") == "true")

    internal fun allows(permission: StudentPermission) = access.allows(permission)

    // Only called from the PIN-protected account sheet.
    internal fun savePermissions(value: Set<StudentPermission>, saved: () -> Unit = {}) = runTask {
        val rights = value.toSet()
        if (withContext(Dispatchers.IO) { settings.saveRights(rights) }) {
            permissions = rights
            confirm = null
            saved()
        } else {
            notice = "Rechte konnten nicht gespeichert werden."
        }
    }

    internal fun allowedAction(target: Meal): BookingAction? {
        val shown = week ?: return null
        if (!online || !refreshed) return null
        return access.action(shown, target)
    }

    internal fun lockStudentAccess() {
        if (student) accessGeneration++
    }

    internal val hasPin get() = student || pins.contains("student")

    internal var attempts by mutableStateOf(PinAttempts())
        private set
    private val boot by lazy { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1) }

    private fun persistAttempts(state: PinAttempts): Boolean {
        val remaining = (state.until - SystemClock.elapsedRealtime()).coerceIn(0L, state.duration)
        return settings.commitResult {
            putInt("pinFailures", state.failures)
            putInt("pinBoot", boot)
            putLong("pinElapsedUntil", state.until)
            putLong("pinUntil", if (remaining > 0) System.currentTimeMillis() + remaining else 0L)
        }
    }

    private suspend fun restoreAttempts() {
        attempts = withContext(Dispatchers.IO) {
            val stored = PinAttempts(settings.getInt("pinFailures", 0), settings.getLong("pinElapsedUntil", 0L))
            val sameBoot = boot >= 0 && settings.getInt("pinBoot", -1) == boot
            val state = stored.restore(sameBoot, SystemClock.elapsedRealtime(),
                System.currentTimeMillis(), settings.getLong("pinUntil", 0L))
            if (!sameBoot && state.failures > 0) persistAttempts(state)
            state
        }
    }

    private suspend fun verifyExistingPin(pin: String): String? {
        val (next, error) = withContext(Dispatchers.IO) {
            attempts.verify(pin, SystemClock.elapsedRealtime()) {
                try { pins.password("student") } catch (_: VaultUnavailable) { null }
            }
        }
        if (next != attempts) {
            attempts = next
            if (!withContext(Dispatchers.IO) { persistAttempts(next) })
                return "PIN-Versuche konnten nicht gespeichert werden."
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
                check(settings.saveStudentMode(true))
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
        if (withContext(Dispatchers.IO) { settings.saveStudentMode(false) }) {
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

    internal fun chooseAppearance(value: Appearance) = runTask {
        if (!allows(StudentPermission.THEME)) return@runTask
        if (withContext(Dispatchers.IO) { settings.saveAppearance(value) }) {
            appearance = value
        } else {
            notice = "Erscheinungsbild konnte nicht gespeichert werden."
        }
    }

    private class ActivePlan(val store: PlanStore, index: PlanStore.Index) {
        var dates by mutableStateOf(index.dates)
        val preferences = index.preferences
        @Volatile var closed = false
        @Volatile var erased = false
    }

    private var plan by mutableStateOf<ActivePlan?>(null)
    internal val account get() = plan?.store?.id
    val headerName: String get() = if (sample) "Demo" else
        sessions.displayName(user, preference("alias")).ifBlank { accountLabel }
    val accountLabel: String get() {
        if (sample) return "Offline-Demo · Beispieldaten"
        val alias = sessions.displayName(user, preference("alias"))
        val id = user.ifEmpty { "Offline · " + account.orEmpty().take(6).uppercase() }
        return if (alias.isBlank()) id else "$alias · $id"
    }
    suspend fun switchLabel(name: String): String {
        val alias = withContext(PlanStore.io) { PlanStore(context, accountId(name)).preference("alias") }
        val label = sessions.displayName(name, alias)
        return if (label.isBlank()) name else "$label · $name"
    }
    val sample get() = account == "demo"
    val active get() = account != null
    var online by mutableStateOf(false)
        private set
    var week by mutableStateOf<Week?>(null)
        private set
    private var refreshed by mutableStateOf(false)
    val live get() = refreshed && week?.complete == true
    var busy by mutableStateOf(false)
        private set
    var notice by mutableStateOf("")
    var setup by mutableStateOf(false)
    var progress by mutableStateOf("")
    var stop by mutableStateOf(false)
    var revision by mutableIntStateOf(0)
    var confirm by mutableStateOf<Meal?>(null)
    var icons by mutableStateOf<Meal?>(null)
    var loginScreen by mutableStateOf(true)
    val first get() = preference("first").ifEmpty { defaultArchiveStart(today()).toString() }
    private val current get() = monday(today())

    init {
        runTask {
            restoreAttempts()
            val id = settings.getString("last", null)
            val start = initialWeek(today())
            if (id != null) {
                select(id, start)
                context.registerWidgetAccount(id)
            }
            val names = withContext(Dispatchers.IO) { vault.restore() }
            names.forEach {
                sessions.restore(it)
                context.registerWidgetAccount(accountId(it))
            }
            val last = names.find { accountId(it) == id }
            if (last != null) activate(last, start)
            else if (remembered) {
                // Allow a retry for this account, never fall back to another login.
                online = true
                loginScreen = false
                throw VaultUnavailable()
            }
        }
    }

    // Publish the account, its preferences and its cached week together. An
    // asynchronous load must never pair a new account with the previous plan.
    private suspend fun select(id: String, start: LocalDate) {
        val (selected, saved) = withContext(PlanStore.io) {
            val store = PlanStore(context, id)
            val index = store.index()
            val week = if (id == "demo") demo else
                store.week(start) ?: index.dates.lastOrNull()?.let(store::week)
            ActivePlan(store, index) to week
        }
        plan = selected
        week = saved
        user = ""
        refreshed = false
        online = false
        confirm = null
        icons = null
        setup = false
        loginScreen = saved == null
        if (!sample && settings.getString("last", null) != id) {
            withContext(Dispatchers.IO) { settings.commitResult { putString("last", id) } }
            if (student) context.refreshWidgets()
        }
    }

    internal suspend fun cached(start: LocalDate): Week? {
        val store = plan?.store ?: return null
        return if (sample) demoWeeks[start] else withContext(PlanStore.io) { store.week(start) }
    }

    fun dates() = if (sample) demoDates else plan?.dates.orEmpty()

    private suspend fun save(value: Week) {
        val selected = requireNotNull(plan)
        val saved = withContext(PlanStore.io) { selected.store.save(value) }
        // Keep the latest portal result visible even if the device is out of space.
        week = value
        selected.dates = selected.dates.including(LocalDate.parse(value.start))
        if (!saved) notice = (notice + " Wochenplan konnte nicht gespeichert werden.").trim()
    }

    fun preference(key: String): String {
        revision
        return plan?.preferences?.get(key).orEmpty()
    }

    // Only the PIN-protected account sheet can change a student account's alias.
    internal fun saveAlias(value: String) = savePreference("alias", value)

    fun put(key: String, value: String) {
        if (access.allowsPreference(key)) savePreference(key, value)
    }
    private fun savePreference(key: String, value: String) {
        val selected = plan ?: return
        selected.preferences[key] = value
        revision++
        viewModelScope.launch(PlanStore.io) {
            if (selected.erased) return@launch
            selected.store.put(key, value)
            if (!selected.closed && (key == "alias" || key.startsWith("icon:"))) context.refreshWidgets()
        }
    }

    private fun runTask(block: suspend () -> Unit): Job? {
        if (busy) return null
        busy = true
        notice = ""
        return viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: RemovalFailed) {
                notice = "Gespeicherte Anmeldung konnte nicht gelöscht werden."
            } catch (_: PlanStore.ImportFailed) {
                notice = "Archiv konnte nicht gespeichert werden. Import angehalten."
            } catch (_: CredentialsRejected) {
                notice = "Anmeldung abgelehnt. Bitte Zugangsdaten prüfen."
            } catch (_: LoginRequired) {
                refreshed = false
                if (!remembered) {
                    sessions.remove(user)
                    online = false
                }
                notice = if (remembered) "Sitzung abgelaufen. Bitte aktualisieren."
                    else "Sitzung abgelaufen. Bitte erneut anmelden."
            } catch (_: VaultUnavailable) {
                refreshed = false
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
        } else removeLogin(accountId(name))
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
        runTask {
            if (target != account && name != null) {
                activate(name, start)
            } else {
                if (target != account) select(target, start)
                confirm = null
                icons = null
                if (online || week != null) {
                    loginScreen = false
                    fetch(start)
                }
            }
        }?.join()
    }

    fun switchTo(name: String) = runTask { activate(name) }

    private suspend fun activate(name: String, start: LocalDate = initialWeek(today())) {
        require(name in users)
        val id = accountId(name)
        if (id != account) select(id, start)
        user = name
        confirm = null
        icons = null
        online = true
        loginScreen = false
        setup = !student && preference("configured").isEmpty()
        fetch(start)
    }

    private data class OfflinePlan(val plan: ActivePlan?, val week: Week?, val user: String)
    private var beforeDemo: OfflinePlan? = null

    fun demoMode() {
        if (busy || sample || sessions.users.isNotEmpty()) return
        runTask {
            beforeDemo = OfflinePlan(plan, week, user)
            select("demo", LocalDate.parse(demo.start))
        }
    }
    // A demo is temporary. Keep the saved account and its selected offline week.
    fun exitDemo() {
        if (!sample || busy) return
        val previous = beforeDemo
        beforeDemo = null
        plan = previous?.plan
        user = previous?.user.orEmpty()
        week = previous?.week
        loginScreen = true
        refreshed = false
        online = false
        notice = ""
        confirm = null
        icons = null
        revision++
    }

    fun logout(erase: Boolean, all: Boolean = false) = runTask {
        val currentPlan = plan ?: return@runTask
        val store = currentPlan.store
        removeLogin(store.id, all)
        currentPlan.closed = true
        if (erase) currentPlan.erased = true
        withContext(Dispatchers.IO) { settings.commitResult { remove("last") } }
        context.removeWidgetAccount(account, all)
        if (all) sessions.clear() else sessions.remove(user)
        user = ""
        plan = null
        week = null
        online = false
        refreshed = false
        loginScreen = true
        notice = ""
        setup = false
        confirm = null
        icons = null
        if (erase && !withContext(PlanStore.io) { store.clear() }) {
            notice = "Pläne und Bewertungen konnten nicht gelöscht werden."
        }
        users.firstOrNull()?.let { activate(it) }
    }
    private suspend fun fetch(start: LocalDate) {
        refreshed = false
        val local = week?.takeIf { it.start == start.toString() } ?: cached(start)
        if (local != null) week = local
        if (!online) {
            if (local == null) notice = "Diese Woche ist noch nicht gespeichert."
            return
        }
        val value = read(start)
        val merged = value.refreshed(local)
        if (value.meals.isEmpty() || !merged.complete) notice = "Gespeicherte Daten – aktuelle Angaben fehlen."
        if (merged !== local) save(merged)
        refreshed = value.meals.isNotEmpty()
    }
    fun load(start: LocalDate) = runTask { fetch(start) }
    fun openArchive(start: LocalDate) = runTask {
        refreshed = false
        week = cached(start)
    }
    fun skip() {
        setup = false
        put("configured", "yes")
    }
    fun importFrom(date: LocalDate) = runTask {
        val selected = plan ?: return@runTask
        if (student || !online) return@runTask
        setup = false
        put("first", date.toString())
        stop = false
        val added = importArchive(date, current,
            stopped = { stop },
            completed = { preference("done:$it") == date.toString() },
            read = { read(it) },
            progress = { done, total -> progress = "Archiv · $done von $total Wochen" },
            persist = { start, data ->
                val updated = withContext(PlanStore.io) { selected.store.importWeek(start, data, date) }
                if (updated != null) {
                    selected.dates = selected.dates.including(start)
                    if (week?.start == updated.start) {
                        refreshed = false
                        week = updated
                    }
                }
                selected.preferences["done:$start"] = date.toString()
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
        if (busy || allowedAction(target) == null) return
        refreshed = false
        runTask {
            val result = withContext(Dispatchers.IO) { portal.change(shown, target) }
            notice = result.status.message
            save(result.week)
            refreshed = result.week.meals.isNotEmpty()
        }
    }
}
