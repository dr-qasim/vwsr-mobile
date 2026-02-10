package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class RequestDetailActivity : AppCompatActivity() {

    private val requestApi = ServiceRequestApi()
    private lateinit var sessionManager: SessionManager

    private var requestId: Int = 0

    private lateinit var requestNumberText: TextView
    private lateinit var statusText: TextView
    private lateinit var typeText: TextView
    private lateinit var dateText: TextView
    private lateinit var machineText: TextView
    private lateinit var addressText: TextView
    private lateinit var placeText: TextView
    private lateinit var serialText: TextView
    private lateinit var inventoryText: TextView
    private lateinit var notesText: TextView
    private lateinit var historyText: TextView
    private lateinit var declineReasonText: EditText
    private lateinit var acceptButton: Button
    private lateinit var declineButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_request_detail)

        sessionManager = SessionManager(this)
        requestId = intent.getIntExtra(EXTRA_REQUEST_ID, 0)

        if (requestId <= 0 || !sessionManager.hasAccessToken()) {
            openLogin()
            return
        }

        requestNumberText = findViewById(R.id.requestNumberText)
        statusText = findViewById(R.id.statusText)
        typeText = findViewById(R.id.typeText)
        dateText = findViewById(R.id.dateText)
        machineText = findViewById(R.id.machineText)
        addressText = findViewById(R.id.addressText)
        placeText = findViewById(R.id.placeText)
        serialText = findViewById(R.id.serialText)
        inventoryText = findViewById(R.id.inventoryText)
        notesText = findViewById(R.id.notesText)
        historyText = findViewById(R.id.historyText)
        declineReasonText = findViewById(R.id.declineReasonText)
        acceptButton = findViewById(R.id.acceptButton)
        declineButton = findViewById(R.id.declineButton)

        acceptButton.setOnClickListener { acceptRequest() }
        declineButton.setOnClickListener { declineRequest() }
    }

    override fun onResume() {
        super.onResume()
        loadRequestData()
    }

    private fun loadRequestData() {
        val accessToken = sessionManager.getAccessToken()
        if (accessToken.isBlank()) {
            openLogin()
            return
        }

        setButtonsEnabled(false)

        Thread {
            val detailResult = requestApi.getRequestDetail(accessToken, requestId)
            val historyResult = requestApi.getStatusHistory(accessToken, requestId)

            runOnUiThread {
                setButtonsEnabled(true)

                if (detailResult.isSuccess) {
                    showDetail(detailResult.getOrNull()!!)
                } else {
                    val message = detailResult.exceptionOrNull()?.message ?: "Ошибка загрузки наряда"
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }

                if (historyResult.isSuccess) {
                    showHistory(historyResult.getOrNull().orEmpty())
                } else {
                    historyText.text = "История недоступна"
                }
            }
        }.start()
    }

    private fun showDetail(detail: ServiceRequestDetail) {
        requestNumberText.text = "Наряд: ${detail.number}"
        statusText.text = "Статус: ${detail.status}"
        typeText.text = "Тип: ${detail.serviceType}"
        dateText.text = "Плановая дата: ${detail.plannedDate}"
        machineText.text = "ТА: ${detail.vendingMachineName}"
        addressText.text = "Адрес: ${detail.address.ifBlank { "-" }}"
        placeText.text = "Место: ${detail.place.ifBlank { "-" }}"
        serialText.text = "Серийный номер: ${detail.serialNumber.ifBlank { "-" }}"
        inventoryText.text = "Инвентарный номер: ${detail.inventoryNumber.ifBlank { "-" }}"

        val noteParts = mutableListOf<String>()
        if (detail.notes.isNotBlank()) {
            noteParts.add(detail.notes)
        }
        if (detail.declineReason.isNotBlank()) {
            noteParts.add("Причина отказа: ${detail.declineReason}")
        }

        notesText.text = if (noteParts.isEmpty()) "Примечание: -" else "Примечание: ${noteParts.joinToString(" | ")}"
    }

    private fun showHistory(historyItems: List<ServiceRequestStatusHistoryItem>) {
        if (historyItems.isEmpty()) {
            historyText.text = "-"
            return
        }

        val text = historyItems.joinToString("\n") { item ->
            val by = if (item.changedBy.isBlank()) "-" else item.changedBy
            "${item.changedAt} • ${item.status} • $by"
        }
        historyText.text = text
    }

    private fun acceptRequest() {
        val accessToken = sessionManager.getAccessToken()
        if (accessToken.isBlank()) {
            openLogin()
            return
        }

        setButtonsEnabled(false)
        Thread {
            val result = requestApi.acceptRequest(accessToken, requestId)
            runOnUiThread {
                setButtonsEnabled(true)
                if (result.isSuccess) {
                    Toast.makeText(this, "Наряд принят", Toast.LENGTH_SHORT).show()
                    loadRequestData()
                } else {
                    val message = result.exceptionOrNull()?.message ?: "Ошибка"
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun declineRequest() {
        val reason = declineReasonText.text.toString().trim()
        if (reason.isBlank()) {
            declineReasonText.error = "Укажите причину отказа"
            return
        }

        val accessToken = sessionManager.getAccessToken()
        if (accessToken.isBlank()) {
            openLogin()
            return
        }

        setButtonsEnabled(false)
        Thread {
            val result = requestApi.declineRequest(accessToken, requestId, reason)
            runOnUiThread {
                setButtonsEnabled(true)
                if (result.isSuccess) {
                    Toast.makeText(this, "Наряд отклонен", Toast.LENGTH_SHORT).show()
                    loadRequestData()
                } else {
                    val message = result.exceptionOrNull()?.message ?: "Ошибка"
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        acceptButton.isEnabled = enabled
        declineButton.isEnabled = enabled
    }

    private fun openLogin() {
        sessionManager.clear()
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    companion object {
        const val EXTRA_REQUEST_ID = "extra_request_id"
    }
}
