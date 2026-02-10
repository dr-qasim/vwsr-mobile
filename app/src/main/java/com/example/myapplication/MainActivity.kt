package com.example.myapplication

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import android.content.Intent

class MainActivity : AppCompatActivity() {

    private val authApi = AuthApi()
    private lateinit var sessionManager: SessionManager
    private lateinit var emailEt: EditText
    private lateinit var passwordEt: EditText
    private lateinit var btn: Button

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sessionManager = SessionManager(this)

        emailEt = findViewById(R.id.emailText)
        passwordEt = findViewById(R.id.passwordText)
        btn = findViewById(R.id.btnSignIn)

        if (sessionManager.hasAccessToken()) {
            tryRestoreSessionByRefresh()
            return
        }

        btn.setOnClickListener {
            val email = emailEt.text.toString().trim()
            val pass = passwordEt.text.toString()

            if (email.isEmpty()) {
                emailEt.error = "Введите email"
                return@setOnClickListener
            }

            if (pass.isEmpty()) {
                passwordEt.error = "Введите пароль"
                return@setOnClickListener
            }

            setControlsEnabled(false)

            Thread {
                val result = authApi.login(email, pass)

                runOnUiThread {
                    setControlsEnabled(true)

                    if (result.isSuccess) {
                        val authResult = result.getOrNull()!!
                        sessionManager.saveAuth(
                            accessToken = authResult.accessToken,
                            refreshToken = authResult.refreshToken,
                            fullName = authResult.fullName,
                            role = authResult.role
                        )
                        openHome()
                    } else {
                        val message = result.exceptionOrNull()?.message ?: "Ошибка входа"
                        passwordEt.error = message
                    }
                }
            }.start()
        }
    }

    private fun openHome() {
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }

    private fun setControlsEnabled(enabled: Boolean) {
        emailEt.isEnabled = enabled
        passwordEt.isEnabled = enabled
        btn.isEnabled = enabled
    }

    private fun tryRestoreSessionByRefresh() {
        val refreshToken = sessionManager.getRefreshToken()
        if (refreshToken.isBlank()) {
            sessionManager.clear()
            return
        }

        setControlsEnabled(false)

        Thread {
            val result = authApi.refreshToken(refreshToken)

            runOnUiThread {
                setControlsEnabled(true)

                if (result.isSuccess) {
                    val authResult = result.getOrNull()!!
                    sessionManager.saveAuth(
                        accessToken = authResult.accessToken,
                        refreshToken = authResult.refreshToken,
                        fullName = authResult.fullName,
                        role = authResult.role
                    )
                    openHome()
                } else {
                    sessionManager.clear()
                }
            }
        }.start()
    }
}
