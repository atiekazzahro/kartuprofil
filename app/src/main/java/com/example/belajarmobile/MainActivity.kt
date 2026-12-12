package com.example.belajarmobile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.util.Calendar

// VERSI AKHIR Pertemuan 9–12:
// - NestedScrollView untuk scrolling sangat lancar
// - Kamera bawaan dengan izin dynamic (Manifest.permission.CAMERA)
// - Lokasi real-time jangkauan Indonesia (FusedLocation + LocationManager fallback)
// - Navigasi ke SecondActivity, UserListActivity (API), dan DeviceActivity (Pertemuan 12)
class MainActivity : AppCompatActivity() {

    companion object {
        const val PREFS_PROFIL = "profil"
        const val KEY_NAMA_TERAKHIR = "nama_terakhir"
        const val KEY_UMUR_TERAKHIR = "umur_terakhir"
        const val KEY_KATEGORI_TERAKHIR = "kategori_terakhir"
        const val KEY_LOKASI_TERAKHIR = "lokasi_terakhir"
        const val KEY_WAKTU_LOKASI = "waktu_lokasi"
    }

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationManager: LocationManager
    private lateinit var ivFoto: ImageView
    private lateinit var tvLokasiTerakhir: TextView
    private lateinit var tvWaktuLokasi: TextView
    private lateinit var btnUpdateLokasi: Button

    private var sedangMelacakRealTime = false

    private val fusedLocationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val lastLoc = result.lastLocation
            if (lastLoc != null) {
                prosesLokasiIndonesia(lastLoc)
            }
        }
    }

    private val nativeLocationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            prosesLokasiIndonesia(location)
        }

        @Suppress("OVERRIDE_DEPRECATION")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    private val ambilFotoProfilLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            ivFoto.setPadding(0, 0, 0, 0)
            ivFoto.imageTintList = null
            ivFoto.setImageBitmap(bitmap)
            Toast.makeText(this, "Foto profil berhasil diperbarui dari kamera", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Pengambilan foto dibatalkan", Toast.LENGTH_SHORT).show()
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            bukaKamera()
        } else {
            Toast.makeText(this, "Izin kamera diperlukan untuk mengambil foto profil", Toast.LENGTH_SHORT).show()
        }
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            mulaiLokasiRealTime()
        } else {
            Toast.makeText(this, "Izin lokasi ditolak oleh pengguna", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        ivFoto = findViewById(R.id.ivFoto)
        val btnAmbilFotoProfil = findViewById<Button>(R.id.btnAmbilFotoProfil)
        val etNama = findViewById<EditText>(R.id.etNama)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etTahunLahir = findViewById<EditText>(R.id.etTahunLahir)
        val btnSimpan = findViewById<Button>(R.id.btnSimpan)
        val btnBatal = findViewById<Button>(R.id.btnBatal)
        val btnHapusSimpan = findViewById<Button>(R.id.btnHapusSimpan)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val btnLihatPengguna = findViewById<Button>(R.id.btnLihatPengguna)
        val btnFiturPerangkat = findViewById<Button>(R.id.btnFiturPerangkat)
        tvLokasiTerakhir = findViewById(R.id.tvLokasiTerakhir)
        tvWaktuLokasi = findViewById(R.id.tvWaktuLokasi)
        btnUpdateLokasi = findViewById(R.id.btnUpdateLokasi)

        ivFoto.setOnClickListener { bukaKameraDenganIzin() }
        btnAmbilFotoProfil.setOnClickListener { bukaKameraDenganIzin() }

        btnLihatPengguna.setOnClickListener {
            startActivity(Intent(this, UserListActivity::class.java))
        }

        btnFiturPerangkat.setOnClickListener {
            startActivity(Intent(this, DeviceActivity::class.java))
        }

        btnUpdateLokasi.setOnClickListener {
            if (sedangMelacakRealTime) {
                hentikanLokasiRealTime()
            } else {
                mintaAtauUpdateLokasi()
            }
        }

        val prefs = getSharedPreferences(PREFS_PROFIL, Context.MODE_PRIVATE)
        val namaTersimpan = prefs.getString(KEY_NAMA_TERAKHIR, "") ?: ""
        val umurTersimpan = prefs.getInt(KEY_UMUR_TERAKHIR, -1)
        val kategoriTersimpan = prefs.getString(KEY_KATEGORI_TERAKHIR, "") ?: ""
        if (namaTersimpan.isNotEmpty()) {
            etNama.setText(namaTersimpan)
            if (umurTersimpan >= 0 && kategoriTersimpan.isNotEmpty()) {
                tvStatus.text = "Terakhir: $namaTersimpan, $umurTersimpan tahun • $kategoriTersimpan"
            }
        }

        bacaLokasiTersimpan()

        btnSimpan.setOnClickListener {
            val nama = etNama.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val teksTahun = etTahunLahir.text.toString().trim()

            if (nama.isEmpty()) {
                etNama.error = "Nama tidak boleh kosong"
                etNama.requestFocus()
                return@setOnClickListener
            }
            if (email.isEmpty()) {
                etEmail.error = "Email tidak boleh kosong"
                etEmail.requestFocus()
                return@setOnClickListener
            }
            if (!email.contains("@") || !email.contains(".")) {
                etEmail.error = "Format email belum benar (contoh: nama@mail.com)"
                etEmail.requestFocus()
                return@setOnClickListener
            }

            val tahunLahir = teksTahun.toIntOrNull()
            if (tahunLahir == null) {
                etTahunLahir.error = "Tahun lahir harus berupa angka, mis. 2004"
                etTahunLahir.requestFocus()
                return@setOnClickListener
            }
            val tahunSekarang = Calendar.getInstance().get(Calendar.YEAR)
            if (tahunLahir < 1950 || tahunLahir > tahunSekarang) {
                etTahunLahir.error = "Tahun lahir harus antara 1950 dan $tahunSekarang"
                etTahunLahir.requestFocus()
                return@setOnClickListener
            }

            val umur = tahunSekarang - tahunLahir
            val kategori = when (umur) {
                in 0..12 -> "Anak"
                in 13..17 -> "Remaja"
                in 18..59 -> "Dewasa"
                else -> "Lansia"
            }

            prefs.edit()
                .putString(KEY_NAMA_TERAKHIR, nama)
                .putInt(KEY_UMUR_TERAKHIR, umur)
                .putString(KEY_KATEGORI_TERAKHIR, kategori)
                .apply()

            tvStatus.text = "Profil disimpan: $nama"
            Toast.makeText(this, "Halo, $nama!", Toast.LENGTH_SHORT).show()

            val lokasiTersimpan =
                prefs.getString(KEY_LOKASI_TERAKHIR, "Belum ada lokasi tersimpan (Wilayah Indonesia 🇮🇩)")
                    ?: "Belum ada lokasi tersimpan (Wilayah Indonesia 🇮🇩)"

            val intent = Intent(this, SecondActivity::class.java)
            intent.putExtra(SecondActivity.EXTRA_NAMA, nama)
            intent.putExtra(SecondActivity.EXTRA_EMAIL, email)
            intent.putExtra(SecondActivity.EXTRA_UMUR, umur)
            intent.putExtra(SecondActivity.EXTRA_KATEGORI, kategori)
            intent.putExtra(SecondActivity.EXTRA_LOKASI, lokasiTersimpan)
            startActivity(intent)
        }

        btnBatal.setOnClickListener {
            etNama.text.clear()
            etEmail.text.clear()
            etTahunLahir.text.clear()
            etNama.error = null
            etEmail.error = null
            etTahunLahir.error = null
            tvStatus.text = ""
            etNama.requestFocus()
            Toast.makeText(this, "Formulir dibersihkan", Toast.LENGTH_SHORT).show()
        }

        btnHapusSimpan.setOnClickListener {
            prefs.edit().clear().apply()
            etNama.text.clear()
            tvStatus.text = "Data tersimpan dihapus."
            bacaLokasiTersimpan()
        }

        btnSimpan.setOnLongClickListener {
            tvStatus.text = "Tekan biasa tombol Simpan untuk menyimpan & pindah layar"
            true
        }
    }

    private fun bukaKameraDenganIzin() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            bukaKamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun bukaKamera() {
        try {
            ambilFotoProfilLauncher.launch(null)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Kamera tidak tersedia: ${e.localizedMessage}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (!sedangMelacakRealTime) {
            bacaLokasiTersimpan()
        }
    }

    override fun onPause() {
        super.onPause()
        if (sedangMelacakRealTime) {
            hentikanLokasiRealTime()
        }
    }

    private fun mintaAtauUpdateLokasi() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            mulaiLokasiRealTime()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun mulaiLokasiRealTime() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) return

        val gpsAktif = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val networkAktif = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        if (!gpsAktif && !networkAktif) {
            tvLokasiTerakhir.text =
                "GPS/Lokasi perangkat mati. Nyalakan Lokasi di pengaturan HP terlebih dahulu."
            return
        }

        sedangMelacakRealTime = true
        btnUpdateLokasi.text = "Hentikan Lokasi Real-Time"
        tvLokasiTerakhir.text = "Memantau lokasi real-time di Indonesia 🇮🇩..."

        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                if (location != null) {
                    prosesLokasiIndonesia(location)
                }
            }

            val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
                .setMinUpdateIntervalMillis(1500L)
                .build()

            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                fusedLocationCallback,
                Looper.getMainLooper()
            )
        } catch (_: Exception) {
            try {
                val lastLoc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                if (lastLoc != null) {
                    prosesLokasiIndonesia(lastLoc)
                }
                if (gpsAktif) {
                    locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        3000L,
                        1f,
                        nativeLocationListener
                    )
                }
                if (networkAktif) {
                    locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        3000L,
                        1f,
                        nativeLocationListener
                    )
                }
            } catch (_: SecurityException) {
            }
        }
    }

    private fun hentikanLokasiRealTime() {
        sedangMelacakRealTime = false
        btnUpdateLokasi.text = "Mulai Lokasi Real-Time"
        try {
            fusedLocationClient.removeLocationUpdates(fusedLocationCallback)
        } catch (_: Exception) {
        }
        try {
            locationManager.removeUpdates(nativeLocationListener)
        } catch (_: SecurityException) {
        }
    }

    private fun prosesLokasiIndonesia(location: Location) {
        LokasiIndonesiaHelper.uraikanLokasi(this, location) { info ->
            if (isDestroyed || isFinishing) return@uraikanLokasi

            val prefs = getSharedPreferences(PREFS_PROFIL, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_LOKASI_TERAKHIR, info.teksRingkas)
                .putString(KEY_WAKTU_LOKASI, info.waktuIndonesia)
                .apply()

            tvLokasiTerakhir.text = info.teksLengkap
            tvWaktuLokasi.text = "Update real-time: ${info.waktuIndonesia}"
        }
    }

    private fun bacaLokasiTersimpan() {
        val prefs = getSharedPreferences(PREFS_PROFIL, Context.MODE_PRIVATE)
        val lokasiTersimpan = prefs.getString(KEY_LOKASI_TERAKHIR, "") ?: ""
        val waktuTersimpan = prefs.getString(KEY_WAKTU_LOKASI, "") ?: ""

        if (lokasiTersimpan.isNotEmpty()) {
            tvLokasiTerakhir.text = lokasiTersimpan
            tvWaktuLokasi.text = "Waktu: $waktuTersimpan"
        } else {
            tvLokasiTerakhir.text = "Belum ada lokasi tersimpan (Wilayah Indonesia 🇮🇩)"
            tvWaktuLokasi.text = "Waktu: -"
        }
    }
}
