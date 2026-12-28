package com.maya.ai.assistant

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

sealed interface MemoryLoadResult {
    data class Loaded(val messages: List<ConversationMessage>) : MemoryLoadResult
    data class Failed(val reason: String) : MemoryLoadResult
}

sealed interface MemoryWriteResult {
    data object Saved : MemoryWriteResult
    data class Failed(val reason: String) : MemoryWriteResult
}

interface ConversationMemory {
    fun load(): MemoryLoadResult
    fun save(messages: List<ConversationMessage>): MemoryWriteResult
    fun clear(): MemoryWriteResult
}

class EncryptedConversationMemory(context: Context) : ConversationMemory {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    override fun load(): MemoryLoadResult {
        val encoded = preferences.getString(CONVERSATION_KEY, null)
            ?: return MemoryLoadResult.Loaded(emptyList())

        return try {
            MemoryLoadResult.Loaded(decode(decrypt(encoded)))
        } catch (_: GeneralSecurityException) {
            MemoryLoadResult.Failed(READ_FAILURE)
        } catch (_: IOException) {
            MemoryLoadResult.Failed(READ_FAILURE)
        } catch (_: org.json.JSONException) {
            MemoryLoadResult.Failed(READ_FAILURE)
        } catch (_: IllegalArgumentException) {
            MemoryLoadResult.Failed(READ_FAILURE)
        } catch (_: IllegalStateException) {
            MemoryLoadResult.Failed(READ_FAILURE)
        }
    }

    override fun save(messages: List<ConversationMessage>): MemoryWriteResult {
        when (val current = load()) {
            is MemoryLoadResult.Failed -> return MemoryWriteResult.Failed(current.reason)
            is MemoryLoadResult.Loaded -> Unit
        }

        return try {
            val payload = encode(messages.takeLast(MAX_MESSAGES))
            val encrypted = encrypt(payload)
            if (preferences.edit().putString(CONVERSATION_KEY, encrypted).commit()) {
                MemoryWriteResult.Saved
            } else {
                MemoryWriteResult.Failed(WRITE_FAILURE)
            }
        } catch (_: GeneralSecurityException) {
            MemoryWriteResult.Failed(WRITE_FAILURE)
        } catch (_: IOException) {
            MemoryWriteResult.Failed(WRITE_FAILURE)
        } catch (_: IllegalStateException) {
            MemoryWriteResult.Failed(WRITE_FAILURE)
        }
    }

    override fun clear(): MemoryWriteResult {
        return if (preferences.edit().remove(CONVERSATION_KEY).commit()) {
            MemoryWriteResult.Saved
        } else {
            MemoryWriteResult.Failed(WRITE_FAILURE)
        }
    }

    private fun encode(messages: List<ConversationMessage>): ByteArray {
        val array = JSONArray()
        messages.forEach { message ->
            array.put(
                JSONObject()
                    .put("role", message.role.name)
                    .put("content", message.content),
            )
        }
        return array.toString().toByteArray(StandardCharsets.UTF_8)
    }

    private fun decode(bytes: ByteArray): List<ConversationMessage> {
        val array = JSONArray(String(bytes, StandardCharsets.UTF_8))
        return buildList(array.length()) {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    ConversationMessage(
                        role = ConversationRole.valueOf(item.getString("role")),
                        content = item.getString("content"),
                    ),
                )
            }
        }
    }

    private fun encrypt(plaintext: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plaintext)
        val payload = ByteArray(1 + iv.size + encrypted.size)
        payload[0] = iv.size.toByte()
        iv.copyInto(payload, destinationOffset = 1)
        encrypted.copyInto(payload, destinationOffset = 1 + iv.size)
        return Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): ByteArray {
        val payload = Base64.decode(encoded, Base64.NO_WRAP)
        if (payload.isEmpty()) throw IllegalArgumentException("Invalid encrypted memory.")
        val ivLength = payload[0].toInt() and 0xFF
        if (ivLength !in MIN_IV_LENGTH..MAX_IV_LENGTH || payload.size <= 1 + ivLength) {
            throw IllegalArgumentException("Invalid encrypted memory.")
        }

        val iv = payload.copyOfRange(1, 1 + ivLength)
        val encrypted = payload.copyOfRange(1 + ivLength, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        return cipher.doFinal(encrypted)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE)
        keyStore.load(null)
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return keyGenerator.generateKey()
    }

    private companion object {
        const val PREFERENCES_NAME = "maya_encrypted_memory"
        const val CONVERSATION_KEY = "conversation_v1"
        const val KEY_ALIAS = "com.maya.ai.memory.v1"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_LENGTH_BITS = 128
        const val MIN_IV_LENGTH = 12
        const val MAX_IV_LENGTH = 16
        const val MAX_MESSAGES = 100
        const val READ_FAILURE = "Saved conversation memory is unavailable or could not be decrypted."
        const val WRITE_FAILURE = "Conversation memory could not be saved. Check device storage and try again."
    }
}
