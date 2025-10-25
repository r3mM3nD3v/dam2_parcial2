package com.dam2.parcial2

import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.dam2.parcial2.data.local.AppDatabase
import com.dam2.parcial2.data.local.UsuarioEntity
import com.dam2.parcial2.data.prefs.SesionPrefs
import com.dam2.parcial2.databinding.ActivityPerfilBinding
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class PerfilActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPerfilBinding
    private val dbLocal by lazy { AppDatabase.get(this).usuarioDao() }
    private val prefs by lazy { SesionPrefs(this) }
    private val dbRemote by lazy { Firebase.firestore }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPerfilBinding.inflate(layoutInflater)
        setContentView(binding.root)
        title = "Perfil"

        cargarDesdeLocal()

        binding.btnRefrescar.setOnClickListener { refrescarDesdeNube() }
        binding.btnReintentar.setOnClickListener { reintentarPendiente() }
        binding.btnEditarNombre.setOnClickListener { mostrarDialogoEditarNombre() }
    }

    // ------- UI / Carga local -------
    private fun cargarDesdeLocal() {
        lifecycleScope.launch {
            val email = prefs.getEmail()
            if (email == null) {
                binding.tvEmail.text = "-"
                binding.tvNombre.text = "-"
                binding.tvSync.text = ""
                toast("No hay sesión activa")
                return@launch
            }

            val usuario = withContext(Dispatchers.IO) { dbLocal.getByEmail(email) }
            binding.tvEmail.text = email
            binding.tvNombre.text = usuario?.nombre ?: "(sin nombre)"
            binding.tvSync.text = when (usuario?.lastSyncState) {
                "PENDIENTE" -> "⚠️ Cambios pendientes por sincronizar"
                "OK" -> "✔ Datos sincronizados"
                else -> ""
            }
        }
    }

    // ------- Editar nombre (optimista + sync) -------
    private fun mostrarDialogoEditarNombre() {
        val email = prefs.getEmail() ?: run {
            toast("No hay sesión activa"); return
        }
        val et = EditText(this).apply {
            hint = "Nuevo nombre (≥ 7)"
            setText(binding.tvNombre.text?.toString()?.takeIf { it != "(sin nombre)" } ?: "")
        }

        AlertDialog.Builder(this)
            .setTitle("Editar nombre")
            .setView(et)
            .setPositiveButton("Guardar") { _, _ ->
                val nuevoNombre = et.text.toString().trim()
                if (nuevoNombre.length < 7) {
                    toast("El nombre debe tener al menos 7 caracteres")
                } else {
                    actualizarNombre(email, nuevoNombre)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun actualizarNombre(email: String, nuevoNombre: String) {
        lifecycleScope.launch {
            // 1) Actualiza local en modo optimista y marca PENDIENTE
            withContext(Dispatchers.IO) {
                dbLocal.updateNombre(email, nuevoNombre, "PENDIENTE")
            }
            binding.tvNombre.text = nuevoNombre
            binding.tvSync.text = "⚠️ Cambios pendientes por sincronizar"

            // 2) Intenta subir a Firestore
            try {
                dbRemote.collection("usuarios").document(email)
                    .update("nombre", nuevoNombre).await()

                // 3) Si subió OK, marca local como OK
                withContext(Dispatchers.IO) {
                    dbLocal.updateNombre(email, nuevoNombre, "OK")
                }
                binding.tvSync.text = "✔ Datos sincronizados"
                toast("Nombre actualizado en la nube 🌐")
            } catch (e: Exception) {
                // Se queda como PENDIENTE (ya marcado)
                toast("Sin conexión. Se guardó localmente (pendiente).")
            }
        }
    }

    // ------- Refrescar desde la nube -------
    private fun refrescarDesdeNube() {
        lifecycleScope.launch {
            val email = prefs.getEmail() ?: return@launch
            try {
                val snap = dbRemote.collection("usuarios").document(email).get().await()
                if (snap.exists()) {
                    val nombre = snap.getString("nombre") ?: "(sin nombre)"
                    val passwordHash = snap.getString("passwordHash") ?: ""
                    withContext(Dispatchers.IO) {
                        dbLocal.upsert(UsuarioEntity(email, nombre, passwordHash, "OK"))
                    }
                    binding.tvNombre.text = nombre
                    binding.tvSync.text = "✔ Datos sincronizados (refrescados)"
                    toast("Perfil actualizado desde la nube")
                } else {
                    toast("No existe perfil en la nube")
                }
            } catch (_: Exception) {
                toast("No fue posible refrescar (sin conexión)")
            }
        }
    }

    // ------- Reintentar subida de pendientes -------
    private fun reintentarPendiente() {
        lifecycleScope.launch {
            val email = prefs.getEmail() ?: return@launch
            val usuario = withContext(Dispatchers.IO) { dbLocal.getByEmail(email) }

            if (usuario == null) {
                toast("No hay usuario local"); return@launch
            }
            if (usuario.lastSyncState != "PENDIENTE") {
                toast("No hay nada pendiente"); return@launch
            }

            try {
                val data = mapOf(
                    "email" to usuario.email,
                    "nombre" to usuario.nombre,
                    "passwordHash" to usuario.passwordHash
                )
                dbRemote.collection("usuarios").document(email).set(data).await()
                withContext(Dispatchers.IO) {
                    dbLocal.updateNombre(email, usuario.nombre, "OK")
                }
                binding.tvSync.text = "✔ Datos sincronizados"
                toast("Sincronización completada")
            } catch (_: Exception) {
                toast("Sigue sin conexión. Intenta más tarde.")
            }
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}