package com.example.myapplication

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class AuthResult(
    val accessToken: String,
    val refreshToken: String,
    val fullName: String,
    val role: String
)

class AuthApi {

    private val baseUrl = "http://10.0.2.2:5000"

    fun login(email: String, password: String): Result<AuthResult> {
        val url = URL("$baseUrl/api/auth/login")
        val connection = (url.openConnection() as HttpURLConnection)

        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")

            val body = JSONObject()
                .put("email", email)
                .put("password", password)
                .toString()

            connection.outputStream.use { stream ->
                stream.write(body.toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val responseText = readResponse(connection, code)

            if (code == HttpURLConnection.HTTP_OK) {
                Result.success(parseAuthResponse(responseText))
            } else if (code == HttpURLConnection.HTTP_UNAUTHORIZED) {
                Result.failure(IOException("Неверный логин или пароль"))
            } else {
                Result.failure(IOException("Ошибка API: $code"))
            }
        } catch (error: Exception) {
            Result.failure(error)
        } finally {
            connection.disconnect()
        }
    }

    fun refreshToken(refreshToken: String): Result<AuthResult> {
        val url = URL("$baseUrl/api/auth/refresh-token")
        val connection = (url.openConnection() as HttpURLConnection)

        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")

            val body = JSONObject()
                .put("refreshToken", refreshToken)
                .toString()

            connection.outputStream.use { stream ->
                stream.write(body.toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val responseText = readResponse(connection, code)

            if (code == HttpURLConnection.HTTP_OK) {
                Result.success(parseAuthResponse(responseText))
            } else {
                Result.failure(IOException("Сессия истекла. Выполните вход снова."))
            }
        } catch (error: Exception) {
            Result.failure(error)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseAuthResponse(text: String): AuthResult {
        val json = JSONObject(text)
        val user = json.optJSONObject("user")

        return AuthResult(
            accessToken = json.optString("accessToken"),
            refreshToken = json.optString("refreshToken"),
            fullName = user?.optString("fullName").orEmpty(),
            role = user?.optString("role").orEmpty()
        )
    }

    private fun readResponse(connection: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        if (stream == null) return ""
        return stream.bufferedReader().use { it.readText() }
    }
}
