package com.example.belajarmobile

import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class SecondActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_NAMA = "extra_nama"
        const val EXTRA_EMAIL = "extra_email"
        const val EXTRA_UMUR = "extra_umur"
        const val EXTRA_KATEGORI = "extra_kategori"
        const val EXTRA_LOKASI = "extra_lokasi"
        const val EXTRA_FOTO_PATH = "extra_foto_path"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_second)

        val tvInisial = findViewById<TextView>(R.id.tvInisial)
        val ivFotoDiterima = findViewById<ImageView>(R.id.ivFotoDiterima)
        val tvNamaDiterima = findViewById<TextView>(R.id.tvNamaDiterima)
        val tvEmailDiterima = findViewById<TextView>(R.id.tvEmailDiterima)
        val tvUmurDiterima = findViewById<TextView>(R.id.tvUmurDiterima)
        val tvLokasiDiterima = findViewById<TextView>(R.id.tvLokasiDiterima)
        val btnKembali = findViewById<Button>(R.id.btnKembali)

        val nama = intent.getStringExtra(EXTRA_NAMA)
        val email = intent.getStringExtra(EXTRA_EMAIL)
        val umur = intent.getIntExtra(EXTRA_UMUR, -1)
        val kategori = intent.getStringExtra(EXTRA_KATEGORI)
        val lokasi = intent.getStringExtra(EXTRA_LOKASI)
        val fotoPath = intent.getStringExtra(EXTRA_FOTO_PATH)

        tvNamaDiterima.text = nama ?: "(nama tidak terkirim)"
        tvEmailDiterima.text = email ?: "(email tidak terkirim)"
        tvUmurDiterima.text = if (umur >= 0) {
            "Umur: $umur tahun • $kategori"
        } else {
            "Umur: (tidak terkirim)"
        }
        tvLokasiDiterima.text = "📍 Lokasi: ${lokasi ?: "Belum ada lokasi tersimpan"}"

        tvInisial.text = nama
            ?.split(" ")
            ?.filter { it.isNotEmpty() }
            ?.take(2)
            ?.joinToString("") { it.first().uppercase() }
            ?: "?"

        if (!fotoPath.isNullOrEmpty()) {
            val file = File(fotoPath)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    ivFotoDiterima.setImageBitmap(bitmap)
                    ivFotoDiterima.visibility = View.VISIBLE
                    tvInisial.visibility = View.GONE
                }
            }
        }

        btnKembali.setOnClickListener {
            finish()
        }
    }
}
