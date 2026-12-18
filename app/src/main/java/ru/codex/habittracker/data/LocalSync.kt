package ru.codex.habittracker.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.Proxy
import java.net.URL
import java.security.MessageDigest
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val LIMIT = 16 * 1024 * 1024 + 1024

internal fun exchange(host: String, secret: String, snapshot: JSONObject, lastReply: String?): Pair<String, JSONObject> {
    val address = host.trim()
    require(address.matches(Regex("""[0-9]{1,3}(\.[0-9]{1,3}){3}""")) &&
        address.split('.').all { it.toInt() <= 255 } &&
        InetAddress.getByName(address).isSiteLocalAddress) { "Введи локальный IPv4 компьютера" }
    val code = secret.replace(" ", "").lowercase()
    require(code.matches(Regex("[a-f0-9]{16}"))) { "В коде должно быть 16 символов" }
    val key = SecretKeySpec(MessageDigest.getInstance("SHA-256").digest(code.toByteArray()), "AES")
    val requestId = UUID.randomUUID().toString()
    val json = JSONObject().put("requestId", requestId).put("snapshot", snapshot).put("lastReply", lastReply ?: JSONObject.NULL)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key)
    val body = cipher.iv + cipher.doFinal(json.toString().toByteArray())
    require(body.size <= LIMIT) { "Слишком много записей для обмена" }
    val connection = URL("http://$address:47831/sync").openConnection(Proxy.NO_PROXY) as HttpURLConnection
    try {
        connection.connectTimeout = 5000
        connection.readTimeout = 15000
        connection.instanceFollowRedirects = false
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/octet-stream")
        connection.setFixedLengthStreamingMode(body.size)
        connection.outputStream.use { it.write(body) }
        when (connection.responseCode) {
            200 -> Unit
            409 -> error("Конфликт записей. Проверь изменения на ПК.")
            403 -> error("Проверь код подключения на ПК")
            else -> error("ПК отклонил запрос. Проверь настройки синхронизации.")
        }
        val response = connection.inputStream.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val size = input.read(buffer)
                if (size < 0) break
                check(output.size() + size <= LIMIT) { "Ответ слишком большой" }
                output.write(buffer, 0, size)
            }
            output.toByteArray()
        }
        require(response.size >= 28)
        val decrypt = Cipher.getInstance("AES/GCM/NoPadding")
        decrypt.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, response, 0, 12))
        val reply = JSONObject(String(decrypt.doFinal(response, 12, response.size - 12), Charsets.UTF_8))
        check(reply.getString("replyTo") == requestId) { "Устаревший ответ ПК" }
        return requestId to reply.getJSONObject("snapshot")
    } finally {
        connection.disconnect()
    }
}
