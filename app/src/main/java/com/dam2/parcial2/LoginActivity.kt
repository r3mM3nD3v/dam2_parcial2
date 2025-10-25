package com.dam2.parcial2

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.dam2.parcial2.data.local.AppDatabase
import com.dam2.parcial2.data.prefs.SesionPrefs
import com.dam2.parcial2.databinding.ActivityLoginBinding
import com.dam2.parcial2.util.Seguridad
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val dbLocal by lazy { AppDatabase.get(this).usuarioDao() }
    private val prefs by lazy { SesionPrefs(this) }
    private val dbRemote by lazy { Firebase.firestore }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Autocompletar si "Recordarme" estaba activo
        prefs.getEmail()?.let { binding.etEmail.setText(it) }
        prefs.getPwd()?.let { binding.etPassword.setText(it) }

        binding.btnIngresar.setOnClickListener { intentarLogin() }
        binding.tvRegistrarme.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun emailValido(s: String) =
        Patterns.EMAIL_ADDRESS.matcher(s).matches()

    private fun passValida(p: String) =
        p.length >= 8 && Regex("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{8,}$").matches(p)

    private fun intentarLogin() {
        val email = binding.etEmail.text.toString().trim()
        val pass = binding.etPassword.text.toString()

        if (!emailValido(email)) { toast("Email inválido"); return }
        if (!passValida(pass)) { toast("Contraseña inválida"); return }

        val passHash = Seguridad.sha256(pass)

        // Recordarme (opcional académico)
        if (binding.chipRecordarme.isChecked) prefs.saveCreds(email, pass) else prefs.clear()

        // 1) Intento remoto: Firestore
        dbRemote.collection("usuarios").document(email).get()
            .addOnSuccessListener { snap ->
                if (snap.exists()) {
                    val remoteHash = snap.getString("passwordHash") ?: ""
                    if (remoteHash == passHash) {
                        // OK remoto → pasar a Home
                        irAHome(email)
                    } else {
                        toast("Credenciales incorrectas")
                    }
                } else {
                    // No existe en remoto → intentar local
                    loginLocal(email, passHash)
                }
            }
            .addOnFailureListener {
                // Offline o error → fallback local
                loginLocal(email, passHash)
            }
    }

    private fun loginLocal(email: String, passHash: String) {
        lifecycleScope.launch {
            val u = withContext(Dispatchers.IO) { dbLocal.getByEmail(email) }
            if (u != null && u.passwordHash == passHash) {
                irAHome(email)
            } else {
                toast("No se encontró el usuario local o credenciales incorrectas")
            }
        }
    }

    private fun irAHome(email: String) {
        toast("Bienvenido $email")
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}