package com.matheus.patrimonio.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.matheus.patrimonio.domain.AppJson
import com.matheus.patrimonio.domain.Credentials
import com.matheus.patrimonio.domain.LocalState
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM com chave gerada e guardada no Android Keystore.
 * A chave nunca sai do hardware/TEE; os arquivos cifrados ficam em noBackupFilesDir.
 */
object Crypto {
    private const val ALIAS = "patrimonio_real_master_key"
    private const val KS = "AndroidKeyStore"
    private const val TRANSFORM = "AES/GCM/NoPadding"

    private fun keyStore() = KeyStore.getInstance(KS).apply { load(null) }

    @Synchronized
    private fun key(): SecretKey {
        (keyStore().getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KS)
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun encrypt(plain: ByteArray): ByteArray {
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.ENCRYPT_MODE, key())
        val iv = c.iv
        return byteArrayOf(iv.size.toByte()) + iv + c.doFinal(plain)
    }

    fun decrypt(data: ByteArray): ByteArray {
        val ivLen = data[0].toInt()
        val iv = data.copyOfRange(1, 1 + ivLen)
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return c.doFinal(data, 1 + ivLen, data.size - 1 - ivLen)
    }

    fun deleteKey() = runCatching { keyStore().deleteEntry(ALIAS) }
}

private class SecureFile(private val file: File) {
    fun read(): String? =
        if (!file.exists()) null
        else runCatching { String(Crypto.decrypt(file.readBytes()), Charsets.UTF_8) }.getOrNull()

    fun write(text: String) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeBytes(Crypto.encrypt(text.toByteArray(Charsets.UTF_8)))
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }

    fun delete() {
        file.delete()
    }
}

class LocalStore(context: Context) {
    private val dir = File(context.noBackupFilesDir, "secure").apply { mkdirs() }
    private val creds = SecureFile(File(dir, "credentials.bin"))
    private val state = SecureFile(File(dir, "state.bin"))

    fun loadCredentials(): Credentials? =
        creds.read()?.let { runCatching { AppJson.decodeFromString(Credentials.serializer(), it) }.getOrNull() }

    fun saveCredentials(c: Credentials) = creds.write(AppJson.encodeToString(Credentials.serializer(), c))

    fun loadState(): LocalState =
        state.read()?.let { runCatching { AppJson.decodeFromString(LocalState.serializer(), it) }.getOrNull() }
            ?: LocalState()

    @Synchronized
    fun saveState(s: LocalState) = state.write(AppJson.encodeToString(LocalState.serializer(), s))

    fun wipe() {
        creds.delete()
        state.delete()
        Crypto.deleteKey()
    }
}
