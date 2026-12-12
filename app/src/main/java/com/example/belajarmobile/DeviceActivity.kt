package com.example.belajarmobile

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

// Pertemuan 12 — DeviceActivity:
// Menampilkan 3 fitur perangkat keras:
// 1. Kamera bawaan (TakePicturePreview, tanpa izin CAMERA)
// 2. Lokasi real-time Indonesia via LocationManager (GPS & Network + izin runtime)
// 3. Notifikasi lokal (NotificationChannel + izin Android 13+)
class DeviceActivity : AppCompatActivity() {

    companion object {
        const val CHANNEL_ID = "kartu_profil_info"
        const val NOTIF_ID = 1201
    }

    private lateinit var ivFotoKamera: ImageView
    private lateinit var tvStatusPerangkat: TextView
    private lateinit var btnLokasi: Button

    private var locationManager: LocationManager? = null
    private var sedangMelacak = false

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            tampilkanDanSimpanLokasi(location)
        }

        @Suppress("OVERRIDE_DEPRECATION")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

        override fun onProviderEnabled(provider: String) {}

        override fun onProviderDisabled(provider: String) {
            if (sedangMelacak) {
                tvStatusPerangkat.text =
                    "Provider $provider dimatikan. Aktifkan Lokasi di pengaturan cepat."
            }
        }
    }

    // Latihan 3: kontrak izin notifikasi Android 13+
    private val mintaIzinNotifikasi = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diizinkan ->
        if (diizinkan) {
            tampilkanNotifikasi()
        } else {
            tvStatusPerangkat.text =
                "Izin notifikasi ditolak. Aktifkan di Pengaturan > Aplikasi > Kartu Profil > Notifikasi."
        }
    }

    // Latihan 4: kontrak kamera bawaan (thumbnail, tanpa izin CAMERA)
    private val ambilFoto = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            ivFotoKamera.setImageBitmap(bitmap)
            tvStatusPerangkat.text = "Foto berhasil diambil dari kamera dan ditampilkan di atas."
        } else {
            tvStatusPerangkat.text = "Pengambilan foto dibatalkan oleh pengguna."
        }
    }

    // Latihan 5: kontrak izin lokasi (FINE + COARSE sekaligus)
    private val mintaIzinLokasi = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasil ->
        val fine = hasil[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarse = hasil[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fine || coarse) {
            mulaiLokasiRealTime()
        } else {
            tvStatusPerangkat.text =
                "Izin lokasi ditolak. Aktifkan di Pengaturan > Aplikasi > Kartu Profil > Izin > Lokasi."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_device)

        ivFotoKamera = findViewById(R.id.ivFotoKamera)
        tvStatusPerangkat = findViewById(R.id.tvStatusPerangkat)
        val btnKamera = findViewById<Button>(R.id.btnKamera)
        btnLokasi = findViewById(R.id.btnLokasi)
        val btnNotifikasi = findViewById<Button>(R.id.btnNotifikasi)
        val btnKembali = findViewById<Button>(R.id.btnKembali)

        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        buatChannelNotifikasi()

        // Tombol Kamera
        btnKamera.setOnClickListener {
            try {
                ambilFoto.launch(null)
            } catch (e: Exception) {
                tvStatusPerangkat.text =
                    "Aplikasi kamera tidak ditemukan di perangkat ini (${e.localizedMessage})."
            }
        }

        // Tombol Lokasi Real-Time Indonesia (toggle mulai/henti)
        btnLokasi.setOnClickListener {
            if (sedangMelacak) {
                hentikanLokasiRealTime(perbaruiTeks = true)
            } else {
                periksaDanMulaiLokasi()
            }
        }

        // Tombol Notifikasi Lokal
        btnNotifikasi.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val izinAda = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (izinAda) {
                    tampilkanNotifikasi()
                } else {
                    mintaIzinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                tampilkanNotifikasi()
            }
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }

    override fun onPause() {
        super.onPause()
        if (sedangMelacak) {
            hentikanLokasiRealTime(perbaruiTeks = false)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        hentikanLokasiRealTime(perbaruiTeks = false)
    }

    private fun buatChannelNotifikasi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Info Kartu Profil",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifikasi fitur perangkat Kartu Profil"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun tampilkanNotifikasi() {
        val prefs = getSharedPreferences(MainActivity.PREFS_PROFIL, Context.MODE_PRIVATE)
        val namaProfil = prefs.getString(MainActivity.KEY_NAMA_TERAKHIR, "") ?: ""
        val lokasiProfil = prefs.getString(MainActivity.KEY_LOKASI_TERAKHIR, "") ?: ""

        val pesan = when {
            namaProfil.isNotEmpty() && lokasiProfil.isNotEmpty() ->
                "Halo $namaProfil • Lokasi: $lokasiProfil"
            namaProfil.isNotEmpty() ->
                "Halo $namaProfil, notifikasi Kartu Profil berhasil tampil."
            else ->
                "Notifikasi latihan Pertemuan 12 berhasil tampil."
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifikasi = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Kartu Profil")
            .setContentText(pesan)
            .setStyle(NotificationCompat.BigTextStyle().bigText(pesan))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(NOTIF_ID, notifikasi)
            tvStatusPerangkat.text =
                "Notifikasi tampil di panel atas HP. Geser panel notifikasi untuk membukanya."
        } catch (e: SecurityException) {
            tvStatusPerangkat.text =
                "Izin notifikasi belum diberikan. Aktifkan di Pengaturan > Aplikasi > Kartu Profil."
        }
    }

    private fun periksaDanMulaiLokasi() {
        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fine || coarse) {
            mulaiLokasiRealTime()
        } else {
            mintaIzinLokasi.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun mulaiLokasiRealTime() {
        val manager = locationManager ?: return
        try {
            val gpsAktif = manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val jaringanAktif = manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            if (!gpsAktif && !jaringanAktif) {
                tvStatusPerangkat.text =
                    "GPS/lokasi perangkat mati. Nyalakan Lokasi di pengaturan cepat, lalu coba lagi."
                return
            }

            sedangMelacak = true
            btnLokasi.text = getString(R.string.tombol_henti_lokasi)

            // Tampilkan lokasi terakhir terlebih dahulu bila sudah ada
            val lokasiTerakhir = manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)

            if (lokasiTerakhir != null) {
                tampilkanDanSimpanLokasi(lokasiTerakhir)
            } else {
                tvStatusPerangkat.text =
                    "Mencari sinyal GPS/jaringan real-time di Indonesia...\nPastikan berada di area terbuka atau aktifkan GPS/Wi-Fi."
            }

            // Daftarkan pembaruan lokasi real-time (tiap 2 detik atau bergeser 1 meter)
            if (gpsAktif) {
                manager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    1f,
                    locationListener
                )
            }
            if (jaringanAktif) {
                manager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2000L,
                    1f,
                    locationListener
                )
            }

            Toast.makeText(this, "Pelacakan lokasi real-time aktif", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            sedangMelacak = false
            btnLokasi.text = getString(R.string.tombol_lokasi)
            tvStatusPerangkat.text =
                "Izin lokasi belum diberikan, jadi lokasi tidak bisa dibaca."
        }
    }

    private fun hentikanLokasiRealTime(perbaruiTeks: Boolean) {
        try {
            locationManager?.removeUpdates(locationListener)
        } catch (_: SecurityException) {
        }
        sedangMelacak = false
        btnLokasi.text = getString(R.string.tombol_lokasi)
        if (perbaruiTeks) {
            tvStatusPerangkat.text = "Pelacakan lokasi real-time dihentikan."
        }
    }

    private fun tampilkanDanSimpanLokasi(location: Location) {
        LokasiIndonesiaHelper.uraikanLokasi(this, location) { info ->
            if (isDestroyed || isFinishing) return@uraikanLokasi

            tvStatusPerangkat.text = info.teksLengkap

            val prefs = getSharedPreferences(MainActivity.PREFS_PROFIL, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(MainActivity.KEY_LOKASI_TERAKHIR, info.teksRingkas)
                .putString(MainActivity.KEY_WAKTU_LOKASI, info.waktuIndonesia)
                .apply()
        }
    }
}
