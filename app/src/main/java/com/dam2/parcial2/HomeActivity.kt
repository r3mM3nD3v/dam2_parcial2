package com.dam2.parcial2

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.dam2.parcial2.data.local.AppDatabase
import com.dam2.parcial2.data.prefs.SesionPrefs
import com.dam2.parcial2.databinding.ActivityHomeBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private val dbLocal by lazy { AppDatabase.get(this).usuarioDao() }
    private val prefs by lazy { SesionPrefs(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        title = "Inicio"

        // Cargar saludo
        lifecycleScope.launch {
            val email = prefs.getEmail()
            if (email != null) {
                val usuario = withContext(Dispatchers.IO) { dbLocal.getByEmail(email) }
                binding.tvSaludo.text = "¡Hola ${usuario?.nombre ?: "Usuario"}!"
            } else {
                binding.tvSaludo.text = "¡Hola!"
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_home, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.opMapa -> {
                startActivity(Intent(this, MapActivity::class.java))
                true
            }
            R.id.opPerfil -> {
                startActivity(Intent(this, PerfilActivity::class.java))
                true
            }
            R.id.opCerrarSesion -> {
                // Limpia prefs y vuelve a Login
                prefs.clear()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}