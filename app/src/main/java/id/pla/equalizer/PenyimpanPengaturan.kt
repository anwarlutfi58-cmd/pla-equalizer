package id.pla.equalizer

import android.content.Context
import android.content.SharedPreferences

/** Keadaan pengaturan yang dipakai bersama tampilan dan layanan global. */
object KeadaanSuara {
    @Volatile
    var kontrolPerSaluran: Boolean = false

    @Volatile
    var bersama: PengaturanSaluran = PengaturanSaluran()

    @Volatile
    var kiri: PengaturanSaluran = PengaturanSaluran()

    @Volatile
    var kanan: PengaturanSaluran = PengaturanSaluran()

    @Volatile
    var globalAktif: Boolean = false

    @Volatile
    var globalKeterangan: String = "belum dinyalakan"

    @Volatile
    var jumlahSesiGlobal: Int = 0

    fun pengaturanUntuk(saluranKanan: Boolean): PengaturanSaluran =
        if (!kontrolPerSaluran) bersama
        else if (saluranKanan) kanan else kiri
}

object PenyimpanPengaturan {
    private const val NAMA = "pengaturan-equalizer"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(NAMA, Context.MODE_PRIVATE)

    fun muat(context: Context) {
        val p = prefs(context)
        KeadaanSuara.kontrolPerSaluran = p.getBoolean("perSaluran", false)
        KeadaanSuara.bersama = muatSaluran(p, "bersama")
        KeadaanSuara.kiri = muatSaluran(p, "kiri")
        KeadaanSuara.kanan = muatSaluran(p, "kanan")
    }

    fun simpan(context: Context) {
        val e = prefs(context).edit()
        e.putBoolean("perSaluran", KeadaanSuara.kontrolPerSaluran)
        simpanSaluran(e, "bersama", KeadaanSuara.bersama)
        simpanSaluran(e, "kiri", KeadaanSuara.kiri)
        simpanSaluran(e, "kanan", KeadaanSuara.kanan)
        e.apply()
    }

    private fun muatSaluran(p: SharedPreferences, awalan: String): PengaturanSaluran {
        val hasil = PengaturanSaluran()
        for (i in PITA_PLA.indices) {
            hasil.karakterPitaDb[i] = p.getFloat("$awalan-pita-$i", 0f)
        }
        hasil.volumeSaluranDb = p.getFloat("$awalan-volume", 0f)
        hasil.jalurRendahDb = p.getFloat("$awalan-rendah", 0f)
        hasil.jalurTengahDb = p.getFloat("$awalan-tengah", 0f)
        hasil.jalurTinggiDb = p.getFloat("$awalan-tinggi", 0f)
        hasil.kehangatan = p.getBoolean("$awalan-hangat", true)
        return hasil
    }

    private fun simpanSaluran(
        e: SharedPreferences.Editor,
        awalan: String,
        atur: PengaturanSaluran
    ) {
        for (i in PITA_PLA.indices) {
            e.putFloat("$awalan-pita-$i", atur.karakterPitaDb[i])
        }
        e.putFloat("$awalan-volume", atur.volumeSaluranDb)
        e.putFloat("$awalan-rendah", atur.jalurRendahDb)
        e.putFloat("$awalan-tengah", atur.jalurTengahDb)
        e.putFloat("$awalan-tinggi", atur.jalurTinggiDb)
        e.putBoolean("$awalan-hangat", atur.kehangatan)
    }
}
