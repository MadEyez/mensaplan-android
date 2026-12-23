package org.mensaplan.app

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.annotation.WorkerThread
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.json.*

class VaultUnavailable : Exception()

class LoginVault internal constructor(private val entries: SharedPreferences, private val alias: String) {
    constructor(context: Context, alias: String = "persistent-login-v1") :
        this(context.getSharedPreferences(alias, Context.MODE_PRIVATE), alias)

    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        // A temporarily missing key must not be replaced while entries depend on it.
        check(create && entries.all.isEmpty())
        val spec = KeyGenParameterSpec.Builder(alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build()
        return KeyGenerator.getInstance("AES", "AndroidKeyStore").run {
            init(spec)
            generateKey()
        }
    }

    fun save(user: String, password: String) {
        val id = accountId(user)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(true))
        cipher.updateAAD(id.toByteArray())
        val plain = buildJsonObject { put("user", user); put("password", password) }.toString().toByteArray()
        val sealed = try { cipher.doFinal(plain) } finally { plain.fill(0) }
        check(cipher.iv.size == 12)
        val encoded = Base64.encodeToString(cipher.iv + sealed, Base64.NO_WRAP)
        check(replace(id, encoded))
    }

    private fun open(id: String): JsonObject {
        val bytes = Base64.decode(requireNotNull(entries.getString(id, null)), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(false), GCMParameterSpec(128, bytes, 0, 12))
        cipher.updateAAD(id.toByteArray())
        val plain = cipher.doFinal(bytes, 12, bytes.size - 12)
        return try { Json.parseToJsonElement(plain.decodeToString()).jsonObject }
            finally { plain.fill(0) }
    }

    private fun record(id: String): JsonObject = try {
        open(id).also { check(accountId(it.getValue("user").jsonPrimitive.content) == id) }
    } catch (_: Exception) {
        throw VaultUnavailable()
    }
    fun username(id: String) = record(id).getValue("user").jsonPrimitive.content
    fun restore(): List<String> = entries.all.keys.mapNotNull { id ->
        try { username(id) } catch (_: VaultUnavailable) { null }
    }
    fun containsId(id: String) = entries.contains(id)
    fun contains(user: String) = containsId(accountId(user))
    fun password(user: String): String? {
        if (!contains(user)) return null
        val record = record(accountId(user))
        if (record.getValue("user").jsonPrimitive.content != user) throw VaultUnavailable()
        return record.getValue("password").jsonPrimitive.content
    }

    @WorkerThread
    private fun replace(id: String, value: String?): Boolean {
        val previous = entries.getString(id, null)
        if (previous == value) return true
        return entries.commitChecked({ putString(id, value) }, { putString(id, previous) })
    }

    @WorkerThread
    fun removeId(id: String) = replace(id, null)
    @WorkerThread
    fun remove(user: String) = removeId(accountId(user))
    @WorkerThread
    fun clear(): Boolean {
        val previous = entries.all.mapNotNull { (id, value) -> (value as? String)?.let { id to it } }
        return entries.commitChecked({ clear() }, {
            previous.forEach { (id, value) -> putString(id, value) }
        })
    }
}
