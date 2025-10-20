package com.example.fotolocationapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var btnTomarFoto: Button
    private lateinit var btnVerHistorial: Button
    private lateinit var imgFoto: ImageView
    private lateinit var txtUbicacion: TextView
    private lateinit var txtLink: TextView
    
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var latitudActual: Double = 0.0
    private var longitudActual: Double = 0.0
    private var fotoBitmap: Bitmap? = null

    // Launcher para capturar foto
    private val tomarFotoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val imageBitmap = result.data?.extras?.get("data") as? Bitmap
            fotoBitmap = imageBitmap
            imgFoto.setImageBitmap(imageBitmap)
            obtenerUbicacion()
        }
    }

    // Launcher para permisos
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        
        if (cameraGranted && locationGranted) {
            abrirCamara()
        } else {
            Toast.makeText(this, "Se necesitan permisos de cámara y ubicación", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        inicializarVistas()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        btnTomarFoto.setOnClickListener {
            verificarPermisos()
        }

        btnVerHistorial.setOnClickListener {
            val intent = Intent(this, HistorialActivity::class.java)
            startActivity(intent)
        }

        txtLink.setOnClickListener {
            if (latitudActual != 0.0 && longitudActual != 0.0) {
                abrirGoogleMaps()
            }
        }
    }

    private fun inicializarVistas() {
        btnTomarFoto = findViewById(R.id.btnTomarFoto)
        btnVerHistorial = findViewById(R.id.btnVerHistorial)
        imgFoto = findViewById(R.id.imgFoto)
        txtUbicacion = findViewById(R.id.txtUbicacion)
        txtLink = findViewById(R.id.txtLink)
    }

    private fun verificarPermisos() {
        when {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                abrirCamara()
            }
            else -> {
                requestPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.CAMERA,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    private fun abrirCamara() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        tomarFotoLauncher.launch(intent)
    }

    private fun obtenerUbicacion() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                latitudActual = location.latitude
                longitudActual = location.longitude
                
                txtUbicacion.text = "Ubicación: $latitudActual, $longitudActual"
                val linkMaps = "https://www.google.com/maps/@$latitudActual,$longitudActual,15z"
                txtLink.text = linkMaps
                
                guardarDatos()
            } else {
                Toast.makeText(this, "No se pudo obtener la ubicación", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun guardarDatos() {
        try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "foto_$timestamp"
            
            // Guardar imagen
            val fotoFile = File(filesDir, "$fileName.jpg")
            fotoBitmap?.let { bitmap ->
                FileOutputStream(fotoFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
            }
            
            // Guardar ubicación en archivo de texto
            val txtFile = File(filesDir, "$fileName.txt")
            val linkMaps = "https://www.google.com/maps/@$latitudActual,$longitudActual,15z"
            val contenido = """
                Fecha: ${SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())}
                Latitud: $latitudActual
                Longitud: $longitudActual
                Link de Google Maps: $linkMaps
                Archivo de foto: ${fotoFile.name}
            """.trimIndent()
            
            txtFile.writeText(contenido)
            
            Toast.makeText(this, "Foto y ubicación guardadas exitosamente", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun abrirGoogleMaps() {
        val uri = Uri.parse("https://www.google.com/maps/@$latitudActual,$longitudActual,15z")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        startActivity(intent)
    }
}