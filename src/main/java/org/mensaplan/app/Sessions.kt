package org.mensaplan.app

import java.security.MessageDigest

fun accountId(user: String) = MessageDigest.getInstance("SHA-256")
    .digest(user.trim().toByteArray()).joinToString("") { "%02x".format(it) }

class Sessions(private val create: () -> Portal = { Portal() }) {
    private val clients = linkedMapOf<String, Portal>()
    val users get() = clients.keys.toList()
    fun displayName(user: String, alias: String): String =
        alias.trim().ifBlank { clients[user]?.guestFirstName.orEmpty() }
    fun client(user: String) = clients.getValue(user)
    fun authenticate(user: String, password: String): Portal {
        val candidate = create()
        candidate.login(user, password)
        return candidate
    }
    fun restore(user: String) { clients.getOrPut(user) { create() } }

    // Only read operations may renew a session. Never replay a change.
    fun read(user: String, start: java.time.LocalDate, password: () -> String?): Week {
        val client = client(user)
        try {
            return client.read(start)
        } catch (_: LoginRequired) {
            val saved = password() ?: throw LoginRequired()
            client.login(user, saved)
        }
        // A second expiry must surface to the caller, even with a saved password.
        return client.read(start)
    }

    fun register(user: String, client: Portal) {
        clients.put(user, client)?.logout()
    }
    fun remove(user: String) { clients.remove(user)?.logout() }
    fun clear() {
        clients.values.forEach { it.logout() }
        clients.clear()
    }
}
