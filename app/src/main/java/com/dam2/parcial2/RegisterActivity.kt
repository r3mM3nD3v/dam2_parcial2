package com.dam2.parcial2

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.dam2.parcial2.data.local.AppDatabase
import com.dam2.parcial2.data.local.UsuarioEntity
import com.dam2.parcial2.databinding.ActivityRegisterBinding
import com.dam2.parcial2.util.Seguridad
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val dbLocal by lazy { AppDatabase.get(this).usuarioDao() }
    private val dbRemote by lazy { Firebase.firestore }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnCrearCuenta.setOnClickListener { registrar() }
    }

    private fun emailValido(s: String) =
        Patterns.EMAIL_ADDRESS.matcher(s).matches()

    private fun passValida(p: String) =
        p.length >= 8 && Regex("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{8,}$").matches(p)

    private fun registrar() {
        val email = binding.etEmail.text.toString().trim()
        val nombre = binding.etNombre.text.toString().trim()
        val pass = binding.etPassword.text.toString()

        if (!emailValido(email)) { toast("Email inválido"); return }
        if (nombre.length < 7) { toast("Nombre debe tener ≥ 7 caracteres"); return }
        if (!passValida(pass)) { toast("Contraseña alfanumérica ≥ 8"); return }

        val passHash = Seguridad.sha256(pass)

        lifecycleScope.launch {
            try {
                // 1) Guardar en Firestore
                val data = mapOf(
                    "email" to email,
                    "nombre" to nombre,
                    "passwordHash" to passHash
                )
                dbRemote.collection("usuarios").document(email).set(data).await()

                // 2) Guardar en Room
                withContext(Dispatchers.IO) {
                    dbLocal.upsert(UsuarioEntity(email, nombre, passHash, "OK"))
                }

                toast("Usuario registrado")
                finish() // volver a Login
            } catch (e: Exception) {
                e.printStackTrace()
                // Intenta al menos guardar local marcado PENDIENTE
                withContext(Dispatchers.IO) {
                    dbLocal.upsert(UsuarioEntity(email, nombre, passHash, "PENDIENTE"))
                }
                toast("Guardado local pendiente de sincronizar")
                finish()
            }
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}