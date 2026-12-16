package id.pla.equalizer

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Uji mesin suara buatan sendiri: kontrol karakter per pita,
 * satu volume per saluran kanan/kiri, volume jalur hanya milik
 * crossover, dan karakter konsisten terhadap volume saluran.
 */
class MesinSuaraTest {

    private val fs = 48000

    private fun nada(frekuensi: Double, detik: Double, amp: Double = 0.3): FloatArray {
        val jumlah = (fs * detik).toInt()
        return FloatArray(jumlah) {
            (amp * sin(2 * PI * frekuensi * it / fs)).toFloat()
        }
    }

    private fun rms(x: FloatArray, dari: Int = x.size / 2): Double {
        var jumlah = 0.0
        for (i in dari until x.size) jumlah += x[i].toDouble() * x[i]
        return sqrt(jumlah / (x.size - dari))
    }

    private fun prosesSatu(
        masuk: FloatArray,
        atur: PengaturanSaluran,
        volumeMaster: Double = 1.0
    ): FloatArray {
        val mesin = MesinSaluran(fs)
        mesin.pengaturan = atur
        mesin.volumeMaster = volumeMaster
        val keluar = FloatArray(masuk.size)
        mesin.prosesBlok(masuk, keluar, masuk.size)
        return keluar
    }

    private fun rataTanpaHangat(): PengaturanSaluran =
        PengaturanSaluran().apply { kehangatan = false }

    @Test
    fun rentangPita31Sampai16kDengan44() {
        assertEquals(31.0, PITA_PLA.first().frekuensiHz, 0.0)
        assertEquals(16000.0, PITA_PLA.last().frekuensiHz, 0.0)
        assertTrue(PITA_PLA.any { it.frekuensiHz == 44.0 })
    }

    @Test
    fun karakterPita60NaikEnamDesibel() {
        val masuk = nada(60.0, 1.0)
        val rata = prosesSatu(masuk, rataTanpaHangat())
        val naik = rataTanpaHangat().apply {
            karakterPitaDb[PITA_PLA.indexOfFirst { it.frekuensiHz == 60.0 }] = 6f
        }
        val hasil = prosesSatu(masuk, naik)
        val selisihDb = 20 * log10(rms(hasil) / rms(rata))
        assertTrue("naik $selisihDb dB", selisihDb in 5.4..6.6)
    }

    @Test
    fun karakter44TetapSaatVolumeNaik() {
        // Ledakan nada 44 Hz lalu diam: bentuk ekor getaran
        // ternormalisasi harus sama, bass tetap panjang halus.
        val jumlah = (fs * 1.5).toInt()
        val masuk = FloatArray(jumlah) {
            if (it < fs / 4) (0.15 * sin(2 * PI * 44.0 * it / fs)).toFloat()
            else 0f
        }
        fun bentukEkor(naikDb: Float): DoubleArray {
            val atur = rataTanpaHangat().apply {
                karakterPitaDb[PITA_PLA.indexOfFirst { it.frekuensiHz == 44.0 }] = naikDb
            }
            val y = prosesSatu(masuk, atur)
            val ekor = DoubleArray(5)
            for (j in 0 until 5) {
                val awal = ((0.30 + j * 0.05) * fs).toInt()
                var jumlahKuadrat = 0.0
                val n = (0.05 * fs).toInt()
                for (i in awal until awal + n) {
                    jumlahKuadrat += y[i].toDouble() * y[i]
                }
                ekor[j] = sqrt(jumlahKuadrat / n)
            }
            return DoubleArray(5) { ekor[it] / ekor[0] }
        }
        // Pada karakter rata keluaran sesudah nada mati memang
        // diam; bandingkan bentuk ekor karakter naik 6 dan 12.
        val bentuk0 = bentukEkor(6f)
        val bentuk12 = bentukEkor(12f)
        for (j in 0 until 5) {
            assertTrue(
                "ekor $j berubah: ${bentuk0[j]} vs ${bentuk12[j]}",
                abs(bentuk0[j] - bentuk12[j]) < 0.08
            )
        }
        // Ekor benar-benar ada: getaran berlanjut sesudah nada mati.
        assertTrue(bentuk0[1] > 0.01)
    }

    @Test
    fun bassKonsistenTerhadapVolumeMaster() {
        val masuk = FloatArray(fs) {
            (0.25 * sin(2 * PI * 60.0 * it / fs) +
                0.1 * sin(2 * PI * 1000.0 * it / fs)).toFloat()
        }
        val atur = PengaturanSaluran().apply {
            karakterPitaDb[PITA_PLA.indexOfFirst { it.frekuensiHz == 60.0 }] = 9f
        }
        val penuh = prosesSatu(masuk, atur, 1.0)
        val pelan = prosesSatu(masuk, atur, 0.1)
        var selisihTerbesar = 0.0
        for (i in masuk.indices) {
            selisihTerbesar = maxOf(
                selisihTerbesar, abs(pelan[i] - penuh[i] * 0.1f).toDouble()
            )
        }
        assertTrue("selisih $selisihTerbesar", selisihTerbesar < 1e-6)
    }

    @Test
    fun kontrolPerSaluranSendiriDanBersama() {
        val mono = nada(60.0, 0.5)
        val stereo = FloatArray(mono.size * 2)
        for (i in mono.indices) {
            stereo[i * 2] = mono[i]
            stereo[i * 2 + 1] = mono[i]
        }
        val rata = rataTanpaHangat()
        val kiriNaik = rataTanpaHangat().apply {
            karakterPitaDb[PITA_PLA.indexOfFirst { it.frekuensiHz == 60.0 }] = 12f
        }

        fun jalankan(
            perSaluran: Boolean,
            kiri: PengaturanSaluran,
            kanan: PengaturanSaluran
        ): FloatArray {
            val mesin = MesinStereo(fs)
            mesin.kontrolPerSaluran = perSaluran
            mesin.terapkan(kiri, kanan)
            val keluar = FloatArray(stereo.size)
            mesin.prosesStereo(stereo, keluar, mono.size)
            return keluar
        }

        val dasar = jalankan(true, rata, rata)
        val sendiri = jalankan(true, kiriNaik, rata)
        var selisihKanan = 0.0
        var selisihKiri = 0.0
        for (i in mono.indices) {
            selisihKanan = maxOf(
                selisihKanan,
                abs(sendiri[i * 2 + 1] - dasar[i * 2 + 1]).toDouble()
            )
            selisihKiri = maxOf(
                selisihKiri,
                abs(sendiri[i * 2] - dasar[i * 2]).toDouble()
            )
        }
        assertEquals(0.0, selisihKanan, 0.0)
        assertTrue(selisihKiri > 0.05)

        // Mati: satu kontrol bersama, kedua saluran bergerak sama.
        val bersama = jalankan(false, kiriNaik, rata)
        var selisihBersama = 0.0
        for (i in mono.indices) {
            selisihBersama = maxOf(
                selisihBersama,
                abs(bersama[i * 2] - bersama[i * 2 + 1]).toDouble()
            )
        }
        assertEquals(0.0, selisihBersama, 0.0)
    }

    @Test
    fun volumeSatuPerSaluranKananKiriSendiri() {
        val mono = nada(60.0, 0.5)
        val stereo = FloatArray(mono.size * 2)
        for (i in mono.indices) {
            stereo[i * 2] = mono[i]
            stereo[i * 2 + 1] = mono[i]
        }
        fun jalankan(
            perSaluran: Boolean,
            kiri: PengaturanSaluran,
            kanan: PengaturanSaluran
        ): FloatArray {
            val mesin = MesinStereo(fs)
            mesin.kontrolPerSaluran = perSaluran
            mesin.terapkan(kiri, kanan)
            val keluar = FloatArray(stereo.size)
            mesin.prosesStereo(stereo, keluar, mono.size)
            return keluar
        }
        val rata = rataTanpaHangat()
        val kiriPelan = rataTanpaHangat().apply { volumeSaluranDb = -12f }
        val dasar = jalankan(true, rata, rata)
        val hasil = jalankan(true, kiriPelan, rata)
        var selisihKanan = 0.0
        for (i in mono.indices) {
            selisihKanan = maxOf(
                selisihKanan,
                abs(hasil[i * 2 + 1] - dasar[i * 2 + 1]).toDouble()
            )
        }
        // Volume kiri turun, kanan tidak berubah sama sekali.
        assertEquals(0.0, selisihKanan, 0.0)
        val kiri = FloatArray(mono.size) { hasil[it * 2] }
        val kiriDasar = FloatArray(mono.size) { dasar[it * 2] }
        val selisihDb = 20 * log10(rms(kiri) / rms(kiriDasar))
        assertTrue("volume kiri $selisihDb dB", selisihDb in -12.6..-11.4)
        // Kontrol per saluran mati: volume bersama untuk keduanya.
        val bersama = jalankan(false, kiriPelan, rata)
        var selisihBersama = 0.0
        for (i in mono.indices) {
            selisihBersama = maxOf(
                selisihBersama,
                abs(bersama[i * 2] - bersama[i * 2 + 1]).toDouble()
            )
        }
        assertEquals(0.0, selisihBersama, 0.0)
    }

    @Test
    fun jalurCrossoverMandiri() {
        // Menaikkan jalur rendah tidak mengubah nada tinggi, dan
        // menaikkan jalur tinggi tidak mengubah bass rendah.
        val nadaTinggi = nada(6000.0, 0.5)
        val dasarTinggi = prosesSatu(nadaTinggi, rataTanpaHangat())
        val rendahNaik = rataTanpaHangat().apply { jalurRendahDb = 12f }
        val hasilTinggi = prosesSatu(nadaTinggi, rendahNaik)
        val rasioTinggi = rms(hasilTinggi) / rms(dasarTinggi)
        assertTrue("rasio tinggi $rasioTinggi", rasioTinggi in 0.98..1.02)

        val nadaRendah = nada(50.0, 1.0)
        val dasarRendah = prosesSatu(nadaRendah, rataTanpaHangat())
        val tinggiNaik = rataTanpaHangat().apply { jalurTinggiDb = 12f }
        val hasilRendah = prosesSatu(nadaRendah, tinggiNaik)
        val rasioRendah = rms(hasilRendah) / rms(dasarRendah)
        assertTrue("rasio rendah $rasioRendah", rasioRendah in 0.98..1.02)

        // Volume jalur rendah sendiri benar-benar menaikkan bass.
        val bassNaik = prosesSatu(nadaRendah, rendahNaik)
        val selisihDb = 20 * log10(rms(bassNaik) / rms(dasarRendah))
        assertTrue("jalur rendah naik $selisihDb dB", selisihDb > 8.0)
    }
}
