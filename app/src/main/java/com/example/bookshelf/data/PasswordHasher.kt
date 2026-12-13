package com.example.bookshelf.data

import java.security.MessageDigest
import java.security.SecureRandom

/** Хеширование пароля: SHA-256 от «соль + пароль». */
object PasswordHasher {
    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }

    fun hash(password: String, salt: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + password).toByteArray()).toHex()

    fun verify(password: String, salt: String, expectedHash: String): Boolean =
        hash(password, salt) == expectedHash

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}
