package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private val requestApi = ServiceRequestApi()
    private val requestItems = mutableListOf<ServiceRequestCard>()

    private lateinit var requestListView: ListView
    private lateinit var logoutButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        sessionManager = SessionManager(this)

        if (!sessionManager.hasAccessToken()) {
            openLogin()
            return
        }

        val userNameTv = findViewById<TextView>(R.id.userNameText)
        val userRoleTv = findViewById<TextView>(R.id.userRoleText)
        val cameraButton = findViewById<Button>(R.id.cameraButton)
        val videoButton = findViewById<Button>(R.id.videoButton)
        val noteButton = findViewById<Button>(R.id.noteButton)
        val reportsButton = findViewById<Button>(R.id.reportsButton)
        requestListView = findViewById(R.id.requestListView)
        logoutButton = findViewById(R.id.logoutButton)

        userNameTv.text = sessionManager.getFullName()
        userRoleTv.text = sessionManager.getRole()

        cameraButton.setOnClickListener { Toast.makeText(this, "Экран камеры будет добавлен", Toast.LENGTH_SHORT).show() }
        videoButton.setOnClickListener { Toast.makeText(this, "Экран видео будет добавлен", Toast.LENGTH_SHORT).show() }
        noteButton.setOnClickListener { Toast.makeText(this, "Экран заметок будет добавлен", Toast.LENGTH_SHORT).show() }
        reportsButton.setOnClickListener { Toast.makeText(this, "Экран отчетов будет добавлен", Toast.LENGTH_SHORT).show() }

        requestListView.setOnItemClickListener { _, _, position, _ ->
            if (position < 0 || position >= requestItems.size) return@setOnItemClickListener
            val item = requestItems[position]
            val intent = Intent(this, RequestDetailActivity::class.java)
            intent.putExtra(RequestDetailActivity.EXTRA_REQUEST_ID, item.id)
            startActivity(intent)
        }

        logoutButton.setOnClickListener {
            sessionManager.clear()
            openLogin()
        }
    }

    override fun onResume() {
        super.onResume()
        loadRequests()
    }

    private fun loadRequests() {
        val accessToken = sessionManager.getAccessToken()
        if (accessToken.isBlank()) {
            openLogin()
            return
        }

        logoutButton.isEnabled = false
        Thread {
            val result = requestApi.getRequests(accessToken)

            runOnUiThread {
                logoutButton.isEnabled = true

                if (result.isSuccess) {
                    requestItems.clear()
                    requestItems.addAll(result.getOrNull().orEmpty())
                    renderRequestList()
                } else {
                    val message = result.exceptionOrNull()?.message ?: "Ошибка загрузки нарядов"
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                    if (message.contains("Сессия", ignoreCase = true)) {
                        sessionManager.clear()
                        openLogin()
                    }
                }
            }
        }.start()
    }

    private fun renderRequestList() {
        if (requestItems.isEmpty()) {
            val emptyAdapter = ArrayAdapter(
                this,
                android.R.layout.simple_list_item_1,
                listOf("Наряды не найдены")
            )
            requestListView.adapter = emptyAdapter
            return
        }

        val lines = requestItems.map { item ->
            "${item.number} • ${item.status}\n${item.vendingMachineName}\n${item.plannedDate}"
        }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            lines
        )
        requestListView.adapter = adapter
    }

    private fun openLogin() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
