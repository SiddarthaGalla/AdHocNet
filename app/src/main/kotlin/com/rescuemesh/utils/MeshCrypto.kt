package com.rescuemesh.utils

import android.util.Base64
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object MeshCrypto {
    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val TAG_LENGTH_BITS = 128

    private fun deriveKey(senderId: String, recipientId: String): SecretKeySpec {
        val combined = if (senderId < recipientId) "$senderId:$recipientId" else "$recipientId:$senderId"
        val sha256 = MessageDigest.getInstance("SHA-256")
        val keyBytes = sha256.digest(combined.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encryptDirectMessage(content: String, senderId: String, destinationId: String): String {
        return try {
            val key = deriveKey(senderId, destinationId)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(content.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val textB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "ENC:$ivB64:$textB64"
        } catch (e: Exception) {
            content
        }
    }

    fun decryptDirectMessage(encryptedEnvelope: String, senderId: String, destinationId: String): String {
        if (!encryptedEnvelope.startsWith("ENC:")) return encryptedEnvelope
        return try {
            val parts = encryptedEnvelope.split(":")
            if (parts.size != 3) return encryptedEnvelope
            val iv = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[2], Base64.NO_WRAP)
            val key = deriveKey(senderId, destinationId)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            "🔒 [Encrypted Relay Packet]"
        }
    }
}