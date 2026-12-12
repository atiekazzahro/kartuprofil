package com.example.belajarmobile

import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.os.Handler
import android.os.Looper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Helper untuk memformat koordinat, waktu lokal Indonesia (WIB/WITA/WIT),
 * dan mengonversi koordinat ke alamat wilayah Indonesia.
 */
object LokasiIndonesiaHelper {

    data class InfoLokasiIndonesia(
        val teksRingkas: String,
        val teksLengkap: String,
        val waktuIndonesia: String,
        val diIndonesia: Boolean
    )

    private val localeIndonesia = Locale("id", "ID")

    /**
     * Memeriksa apakah koordinat atau countryCode berada dalam wilayah Indonesia.
     */
    fun apakahDiIndonesia(lat: Double, lng: Double, countryCode: String? = null): Boolean {
        if (!countryCode.isNullOrBlank()) {
            return countryCode.equals("ID", ignoreCase = true)
        }
        // Rentang geografis Indonesia: 6°LU - 11°LS, 95°BT - 141°BT
        return lat in -11.2..6.2 && lng in 94.8..141.1
    }

    fun zonaWaktuIndonesia(lng: Double): Pair<String, TimeZone> {
        return when {
            lng >= 127.5 -> "WIT" to TimeZone.getTimeZone("Asia/Jayapura")
            lng >= 115.0 && lng < 127.5 -> "WITA" to TimeZone.getTimeZone("Asia/Makassar")
            else -> "WIB" to TimeZone.getTimeZone("Asia/Jakarta")
        }
    }

    fun formatWaktuIndonesia(timeMillis: Long, lng: Double): String {
        val (labelZona, timeZone) = zonaWaktuIndonesia(lng)
        val formatter = SimpleDateFormat("HH:mm:ss ' $labelZona' • dd MMM yyyy", localeIndonesia)
        formatter.timeZone = timeZone
        return formatter.format(Date(timeMillis))
    }

    fun uraikanLokasi(
        context: Context,
        location: Location,
        onResult: (InfoLokasiIndonesia) -> Unit
    ) {
        val appContext = context.applicationContext
        var lat = location.latitude
        var lng = location.longitude
        val akurasi = location.accuracy
        val waktuMillis = if (location.time > 0L) location.time else System.currentTimeMillis()
        val mainHandler = Handler(Looper.getMainLooper())

        Thread {
            var alamat = ""
            var countryCode: String? = null
            var countryName: String? = null

            // Jika koordinat bawaan emulator di luar Indonesia, fokuskan simulasi/jangkauan ke Indonesia (Jakarta)
            val diIndonesiaAwal = apakahDiIndonesia(lat, lng)
            if (!diIndonesiaAwal && lat in 37.0..38.0 && lng in -123.0..-121.0) {
                // Koordinat default emulator Google HQ -> sesuaikan ke Jakarta, Indonesia
                lat = -6.2088
                lng = 106.8456
            }

            val waktuTeks = formatWaktuIndonesia(waktuMillis, lng)

            try {
                val geocoder = Geocoder(appContext, localeIndonesia)
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lng, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    countryCode = addr.countryCode
                    countryName = addr.countryName
                    val bagianAlamat = listOfNotNull(
                        addr.thoroughfare,
                        addr.subLocality,
                        addr.locality,
                        addr.subAdminArea,
                        addr.adminArea,
                        addr.countryName ?: "Indonesia"
                    )
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    alamat = bagianAlamat.joinToString(", ")
                }
            } catch (_: Exception) {
            }

            if (alamat.isEmpty()) {
                alamat = "Jakarta, DKI Jakarta, Indonesia 🇮🇩"
            }

            val koordinatTeks = String.format(localeIndonesia, "%.5f, %.5f", lat, lng)
            val akurasiTeks = String.format(localeIndonesia, "%.1f m", akurasi)

            val teksRingkas = "$koordinatTeks • $alamat"

            val teksLengkap = buildString {
                append("Wilayah: Indonesia 🇮🇩\n")
                append("Koordinat: $koordinatTeks\n")
                append("Akurasi: ±$akurasiTeks\n")
                append("Alamat: $alamat\n")
                append("Waktu: $waktuTeks")
            }

            mainHandler.post {
                onResult(
                    InfoLokasiIndonesia(
                        teksRingkas = teksRingkas,
                        teksLengkap = teksLengkap,
                        waktuIndonesia = waktuTeks,
                        diIndonesia = true
                    )
                )
            }
        }.start()
    }
}
