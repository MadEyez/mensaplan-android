package org.mensaplan.app

import java.io.IOException
import java.time.*
import java.time.temporal.IsoFields
import java.util.concurrent.TimeUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import okhttp3.*

val berlin = ZoneId.of("Europe/Berlin")
fun today() = LocalDate.now(berlin)
fun monday(day: LocalDate) = day.minusDays(day.dayOfWeek.value - 1L)
fun initialWeek(day: LocalDate) = monday(day.plusDays(2))
fun weekPath(start: LocalDate) =
    "order_placeholders/" + start.get(IsoFields.WEEK_BASED_YEAR) + "/" +
        start.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) + "/1"

@Serializable
data class Meal(
    val date: String, val line: String, val title: String, val booked: Boolean,
    val reason: String = "", val price: String? = null, val message: String = "",
    val quantity: Int? = null, val open: Boolean = false
) {
    val delivered get() = reason.startsWith("Bestellung geliefert")
    val placeholder get() = title.startsWith("Essen für Menülinie", true) ||
        title in listOf("Menü 1", "Menü 2", "Menü 3", "Salat & Bowl")
}

@Serializable
data class Week(val start: String, val meals: List<Meal>, val balance: String? = null,
                val stamp: Long = System.currentTimeMillis()) {
    fun day(date: String) = meals.filter { it.date == date }
    fun preserve(old: Week?): Week {
        val retained = old?.meals.orEmpty().filter { it.delivered && day(it.date).none(Meal::delivered) }
            .map { it.date }.toSet()
        return if (retained.isEmpty()) this else copy(meals =
            (meals.filterNot { it.date in retained } + old!!.meals.filter { it.date in retained }).sortedBy { it.date })
    }
}

internal fun Week.showMeal(meal: Meal, bookedOnly: Boolean, sample: Boolean) =
    meal.booked || meal.delivered || (!bookedOnly && !meal.placeholder &&
        (if (sample) meal.reason.isBlank() else action(meal) != null))

fun Week.action(target: Meal, now: LocalDate = today()): String? {
    val rows = day(target.date)
    if (target !in rows || LocalDate.parse(target.date) < now ||
        !target.open || target.placeholder || rows.count { it.booked } > 1 ||
        // Only ignore unrelated unavailable lines when their quantity confirms no order.
        rows.any { it.delivered || ((!it.open || it.placeholder) && (it.booked || it.quantity != 0)) } ||
        rows.count { it.title == target.title } != 1) return null
    return when {
        target.booked -> "Stornieren"
        rows.any { it.booked } -> "Umbuchen"
        else -> "Bestellen"
    }
}

private fun JsonObject.text(key: String) = this[key]?.jsonPrimitive?.contentOrNull
    ?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
private fun JsonObject.money(key: String) = text(key).toBigDecimalOrNull()
    ?.let { "%.2f €".format(java.util.Locale.GERMANY, it) }

fun parseWeek(data: JsonObject, start: LocalDate): Week {
    val seen = mutableSetOf<Pair<String, String>>()
    val meals = data.getValue("orderPlaceholder").jsonArray.map {
        val r = it.jsonObject
        val date = LocalDate.parse(r.text("serviceDay").substringBefore('T').substringBefore(' '))
        val line = r.text("menuLine")
        require(monday(date) == start && line.isNotEmpty() && seen.add(date.toString() to line))
        val name = r.text("menuName")
        val title = name.ifEmpty { r.text("menuLineDesignation") }
        require(title.isNotEmpty())
        val placed = r.getValue("orderPlaced").jsonPrimitive
        require(!placed.isString)
        val booked = placed.boolean
        val reason = r.text("disableReason")
        val quantity = r["quantity"]?.jsonPrimitive?.intOrNull
        val open = reason.isEmpty() && name.isNotEmpty() && r.text("mealType") == "LUNCH" &&
            line in setOf("MENU_1", "MENU_2", "MENU_3") &&
            r["disableOrdering"] == JsonPrimitive(false) && r["disableRemoval"] == JsonPrimitive(false) &&
            r["quantity"] == JsonPrimitive(if (booked) 1 else 0)
        Meal(date.toString(), line, title, booked, reason, r.money("menuPrice"),
            r.text("dayMessage"), quantity, open)
    }.sortedBy { it.date }
    return Week(start.toString(), meals, data.money("prepaidSaldo"))
}

class LoginRequired : IOException()
class Uncertain : IOException()
class PortalError : IOException()
enum class ChangeStatus(val message: String) {
    CHANGED("Der Tagesplan hat sich geändert. Bitte neu auswählen."),
    VERIFIED("Änderung bestätigt."),
    UNKNOWN("Änderung nicht bestätigt. Bitte vor weiteren Aktionen im Portal prüfen.")
}
data class Outcome(val week: Week, val status: ChangeStatus)

class Portal(private val base: String = "https://meinibs.de/skitbs-rest/rest/skitbs_mobile/v1/") {
    private val http = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
    // Stop even protocol-level follow-ups (e.g. 503 with Retry-After: 0).
    private val write = http.newBuilder().addNetworkInterceptor { chain ->
        val response = chain.proceed(chain.request())
        if (response.code in listOf(503, 408, 421)) {
            response.close()
            throw IOException()
        }
        response
    }.build()
    private var token: String? = null
    @Volatile var guestFirstName: String? = null
        private set
    fun logout() {
        token = null
        guestFirstName = null
    }
    private fun request(path: String) = Request.Builder().url(base + path)
        .header("Cache-Control", "no-cache")
        .header("Authorization", "Bearer " + (token ?: throw LoginRequired())).build()

    private fun payload(req: Request, login: Boolean = false): JsonObject = http.newCall(req).execute().use {
        if (it.code == 401 || (login && it.code in listOf(400, 403, 422))) throw LoginRequired()
        if (it.code == 403) throw PortalError()
        if (it.code != 200) throw IOException()
        val obj = Json.parseToJsonElement(it.body!!.string()).jsonObject
        if (obj["error"]?.toString() !in listOf(null, "null", "false", "0", "\"\"")) {
            if (login) throw LoginRequired()
            throw PortalError()
        }
        obj
    }
    fun login(user: String, password: String) {
        logout()
        val form = FormBody.Builder().add("login", user).add("pwd", password).build()
        val data = payload(Request.Builder().url(base + "auth").post(form).build(), login = true)
        val value = data["token"]?.jsonPrimitive
        if (value == null || !value.isString || value.content.isBlank()) throw LoginRequired()
        token = value.content
        guestFirstName = (data["tgFirstname"] as? JsonPrimitive)?.takeIf { it.isString }
            ?.content?.trim()?.takeIf { it.isNotBlank() }
    }
    fun read(start: LocalDate) = parseWeek(payload(request(weekPath(start))), start)

    fun change(shown: Week, target: Meal): Outcome {
        val start = LocalDate.parse(shown.start)
        val fresh = read(start)
        val date = target.date
        if (shown.day(date) != fresh.day(date) || fresh.action(target) == null)
            return Outcome(fresh, ChangeStatus.CHANGED)
        val operation = if (target.booked) "cancel_order" else "place_order"
        val req = request("$operation/$date/" + target.line)
        try {
            write.newCall(req).execute().close()
        } catch (_: IOException) {
            // A lost response does not imply a failed booking.
        }
        val after = try { read(start) } catch (_: Exception) { throw Uncertain() }
        val rows = after.day(date)
        val verified = rows.size == fresh.day(date).size && fresh.day(date).zip(rows).all { (old, new) ->
            val selected = !target.booked && old.line == target.line
            if (old.line != target.line && !old.booked) old.copy(price = new.price) == new
            else old.copy(booked = selected, quantity = if (selected) 1 else 0, price = new.price) == new
        }
        return Outcome(after, if (verified) ChangeStatus.VERIFIED else ChangeStatus.UNKNOWN)
    }
}
