package org.mensaplan.app

import androidx.core.content.edit

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.json.*

class LoginVault(context: Context, private val alias: String = "persistent-login-v1") {
    private val entries = context.getSharedPreferences(alias, Context.MODE_PRIVATE)
    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        check(create)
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
        check(entries.edit().putString(id, encoded).commit())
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

    fun restore(): List<String> = entries.all.keys.mapNotNull { id ->
        runCatching { open(id).getValue("user").jsonPrimitive.content }
            .getOrNull()?.takeIf { accountId(it) == id }
    }
    fun contains(user: String) = entries.contains(accountId(user))
    fun password(user: String): String? = runCatching {
        val record = open(accountId(user))
        check(record.getValue("user").jsonPrimitive.content == user)
        record.getValue("password").jsonPrimitive.content
    }.getOrNull()
    fun remove(user: String) { entries.edit { remove(accountId(user)) } }
    fun clear() { entries.edit { clear() } }
}
