package com.dam2.parcial2

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.dam2.parcial2.databinding.ActivityMapBinding
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class MapActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityMapBinding
    private var googleMap: GoogleMap? = null

    //Reemplaza por las coordenadas reales de tu negocio
    private val negocioLatLng = LatLng(13.71622, -89.20323)
    private val tituloMarcador = "Mi negocio"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)
        title = "Ubicación del negocio"

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.mapFragment) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // Agrega un marcador y mueve la cámara
        map.addMarker(MarkerOptions().position(negocioLatLng).title(tituloMarcador))
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(negocioLatLng, 15f))

        // Controles básicos
        map.uiSettings.isZoomControlsEnabled = true
        map.uiSettings.isCompassEnabled = true
        map.uiSettings.isMapToolbarEnabled = true
    }
}
