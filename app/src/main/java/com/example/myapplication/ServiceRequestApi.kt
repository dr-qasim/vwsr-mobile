package com.example.myapplication

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ServiceRequestCard(
    val id: Int,
    val number: String,
    val vendingMachineName: String,
    val serviceType: String,
    val status: String,
    val plannedDate: String,
    val address: String
)

data class ServiceRequestDetail(
    val id: Int,
    val number: String,
    val status: String,
    val serviceType: String,
    val plannedDate: String,
    val notes: String,
    val declineReason: String,
    val vendingMachineName: String,
    val address: String,
    val place: String,
    val serialNumber: String,
    val inventoryNumber: String
)

data class ServiceRequestStatusHistoryItem(
    val status: String,
    val changedAt: String,
    val changedBy: String
)

class ServiceRequestApi {

    private val baseUrl = "http://10.0.2.2:5000"

    fun getRequests(accessToken: String): Result<List<ServiceRequestCard>> {
        return try {
            val connection = openAuthorizedConnection("/api/mobile/requests", "GET", accessToken)
            val code = connection.responseCode
            val responseText = readResponse(connection, code)
            connection.disconnect()

            if (code != HttpURLConnection.HTTP_OK) {
                return errorResultByCode(code)
            }

            val array = JSONArray(responseText)
            val list = mutableListOf<ServiceRequestCard>()
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                list.add(
                    ServiceRequestCard(
                        id = item.optInt("id"),
                        number = item.optString("number"),
                        vendingMachineName = item.optString("vendingMachineName"),
                        serviceType = item.optString("serviceType"),
                        status = item.optString("status"),
                        plannedDate = item.optString("plannedDate"),
                        address = item.optString("address")
                    )
                )
            }
            Result.success(list)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    fun getRequestDetail(accessToken: String, requestId: Int): Result<ServiceRequestDetail> {
        return try {
            val connection = openAuthorizedConnection("/api/mobile/requests/$requestId", "GET", accessToken)
            val code = connection.responseCode
            val responseText = readResponse(connection, code)
            connection.disconnect()

            if (code != HttpURLConnection.HTTP_OK) {
                return errorResultByCode(code)
            }

            val item = JSONObject(responseText)
            Result.success(
                ServiceRequestDetail(
                    id = item.optInt("id"),
                    number = item.optString("number"),
                    status = item.optString("status"),
                    serviceType = item.optString("serviceType"),
                    plannedDate = item.optString("plannedDate"),
                    notes = item.optString("notes"),
                    declineReason = item.optString("declineReason"),
                    vendingMachineName = item.optString("vendingMachineName"),
                    address = item.optString("address"),
                    place = item.optString("place"),
                    serialNumber = item.optString("serialNumber"),
                    inventoryNumber = item.optString("inventoryNumber")
                )
            )
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    fun getStatusHistory(accessToken: String, requestId: Int): Result<List<ServiceRequestStatusHistoryItem>> {
        return try {
            val connection = openAuthorizedConnection("/api/mobile/requests/$requestId/history", "GET", accessToken)
            val code = connection.responseCode
            val responseText = readResponse(connection, code)
            connection.disconnect()

            if (code != HttpURLConnection.HTTP_OK) {
                return errorResultByCode(code)
            }

            val array = JSONArray(responseText)
            val list = mutableListOf<ServiceRequestStatusHistoryItem>()
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                list.add(
                    ServiceRequestStatusHistoryItem(
                        status = item.optString("status"),
                        changedAt = item.optString("changedAt"),
                        changedBy = item.optString("changedBy")
                    )
                )
            }

            Result.success(list)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    fun acceptRequest(accessToken: String, requestId: Int): Result<Unit> {
        return simplePost(accessToken, "/api/mobile/requests/$requestId/accept", null)
    }

    fun declineRequest(accessToken: String, requestId: Int, reason: String): Result<Unit> {
        val body = JSONObject().put("reason", reason).toString()
        return simplePost(accessToken, "/api/mobile/requests/$requestId/decline", body)
    }

    private fun simplePost(accessToken: String, path: String, body: String?): Result<Unit> {
        return try {
            val connection = openAuthorizedConnection(path, "POST", accessToken)

            if (body != null) {
                connection.doOutput = true
                connection.outputStream.use { stream ->
                    stream.write(body.toByteArray(Charsets.UTF_8))
                }
            }

            val code = connection.responseCode
            readResponse(connection, code)
            connection.disconnect()

            if (code == HttpURLConnection.HTTP_OK) {
                Result.success(Unit)
            } else {
                errorResultByCode(code)
            }
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    private fun openAuthorizedConnection(path: String, method: String, accessToken: String): HttpURLConnection {
        val url = URL("$baseUrl$path")
        val connection = (url.openConnection() as HttpURLConnection)
        connection.requestMethod = method
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        connection.setRequestProperty("Authorization", "Bearer $accessToken")
        connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        return connection
    }

    private fun readResponse(connection: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        if (stream == null) return ""
        return stream.bufferedReader().use { it.readText() }
    }

    private fun errorResultByCode(code: Int): Result<Nothing> {
        return if (code == HttpURLConnection.HTTP_UNAUTHORIZED) {
            Result.failure(IOException("Сессия истекла. Войдите снова."))
        } else if (code == HttpURLConnection.HTTP_FORBIDDEN) {
            Result.failure(IOException("Доступ запрещен."))
        } else {
            Result.failure(IOException("Ошибка API: $code"))
        }
    }
}
