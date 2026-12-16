package id.pla.equalizer

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

/**
 * Mesin suara PLA buatan sendiri dari nol.
 *
 * Prinsip sesuai syarat Bos rasa:
 * 1. Karakter tiap pita ditentukan saringan yang tetap.
 * 2. Pita equalizer adalah kontrol karakter, bukan volume:
 *    menaikkan karakter pita 44 Hz memperkuat bass-nya yang
 *    panjang dan bergetar halus tanpa mengubah karakternya.
 * 3. Volume jadi satu per saluran: kanan sendiri, kiri sendiri.
 *    Volume saluran adalah pengali murni paling akhir, sehingga
 *    karakter tiap pita tidak berubah oleh volume saluran.
 *    Volume sendiri per jalur hanya milik crossover.
 * 4. Pengolahan pada laju contoh 2x lebih tinggi (oversampling)
 *    supaya saturasi lembut tidak melipat harmonik jadi alias kasar.
 *
 * Tidak memakai pustaka equalizer orang lain. Saringan diturunkan
 * dari prototipe analog: dua integrator trapesium dalam lingkar
 * umpan balik yang diselesaikan pada sampel yang sama
 * (topology-preserving / zero-delay feedback).
 */

data class Pita(val frekuensiHz: Double, val q: Double, val nama: String)

val PITA_PLA: List<Pita> = listOf(
    Pita(31.0, 2.20, "31 Hz"),
    Pita(44.0, 2.40, "44 Hz"),
    Pita(60.0, 2.40, "60 Hz"),
    Pita(100.0, 2.30, "100 Hz"),
    Pita(160.0, 2.30, "160 Hz"),
    Pita(250.0, 2.20, "250 Hz"),
    Pita(400.0, 2.10, "400 Hz"),
    Pita(630.0, 2.00, "630 Hz"),
    Pita(1000.0, 2.00, "1 kHz"),
    Pita(1600.0, 1.90, "1,6 kHz"),
    Pita(2500.0, 1.85, "2,5 kHz"),
    Pita(4000.0, 1.80, "4 kHz"),
    Pita(6300.0, 1.70, "6,3 kHz"),
    Pita(10000.0, 1.60, "10 kHz"),
    Pita(16000.0, 1.45, "16 kHz")
)

const val SILANG_RENDAH_HZ = 120.0
const val SILANG_TINGGI_HZ = 3000.0

/** Pengaturan satu saluran: karakter tiap pita dan satu volume saluran. */
class PengaturanSaluran(
    val karakterPitaDb: FloatArray = FloatArray(PITA_PLA.size),
    var volumeSaluranDb: Float = 0f,
    var jalurRendahDb: Float = 0f,
    var jalurTengahDb: Float = 0f,
    var jalurTinggiDb: Float = 0f,
    var kehangatan: Boolean = true
) {
    fun salin(): PengaturanSaluran = PengaturanSaluran(
        karakterPitaDb.copyOf(), volumeSaluranDb,
        jalurRendahDb, jalurTengahDb, jalurTinggiDb, kehangatan
    )

    fun ratakan() {
        karakterPitaDb.fill(0f)
        jalurRendahDb = 0f
        jalurTengahDb = 0f
        jalurTinggiDb = 0f
    }

    fun doronganTerbesarDb(): Float {
        var terbesar = 0f
        for (db in karakterPitaDb) if (db > terbesar) terbesar = db
        if (jalurRendahDb > terbesar) terbesar = jalurRendahDb
        if (jalurTengahDb > terbesar) terbesar = jalurTengahDb
        if (jalurTinggiDb > terbesar) terbesar = jalurTinggiDb
        return terbesar
    }
}

fun dbKeLinear(db: Double): Double = 10.0.pow(db / 20.0)

/**
 * Saringan variabel keadaan bentuk topology-preserving.
 * Keluaran rendah, pita ternormalisasi (puncak tepat 1 di frekuensi
 * tengah), dan tinggi tersedia sekaligus dari satu saringan.
 */
class SaringanVariabelKeadaan(fs: Double, frekuensiHz: Double, q: Double) {
    private val g: Double = tan(PI * frekuensiHz / fs)
    private val k: Double = 1.0 / q
    private val penyebut: Double = 1.0 + g * (g + k)
    private var s1 = 0.0
    private var s2 = 0.0

    var rendah = 0.0
        private set
    var pita = 0.0
        private set
    var tinggi = 0.0
        private set

    fun proses(x: Double) {
        val hp = (x - (k + g) * s1 - s2) / penyebut
        val bp = g * hp + s1
        val lp = g * bp + s2
        s1 = 2.0 * bp - s1
        s2 = 2.0 * lp - s2
        rendah = lp
        pita = k * bp
        tinggi = hp
    }

    fun reset() {
        s1 = 0.0
        s2 = 0.0
        rendah = 0.0
        pita = 0.0
        tinggi = 0.0
    }
}

/** Crossover Linkwitz-Riley orde 4: dua Butterworth orde 2 berurutan. */
class SilangLR4(fs: Double, frekuensiHz: Double) {
    private val tahap1 = SaringanVariabelKeadaan(fs, frekuensiHz, 1.0 / sqrt(2.0))
    private val tahapRendah = SaringanVariabelKeadaan(fs, frekuensiHz, 1.0 / sqrt(2.0))
    private val tahapTinggi = SaringanVariabelKeadaan(fs, frekuensiHz, 1.0 / sqrt(2.0))

    var rendah = 0.0
        private set
    var tinggi = 0.0
        private set

    fun proses(x: Double) {
        tahap1.proses(x)
        tahapRendah.proses(tahap1.rendah)
        tahapTinggi.proses(tahap1.tinggi)
        rendah = tahapRendah.rendah
        tinggi = tahapTinggi.tinggi
    }

    fun reset() {
        tahap1.reset(); tahapRendah.reset(); tahapTinggi.reset()
        rendah = 0.0; tinggi = 0.0
    }
}

/**
 * FIR sinc berjendela Kaiser buatan sendiri untuk naik/turun laju
 * contoh. Koefisien dihitung dari rumus sinc ideal.
 */
class FirLolosRendah(fs: Double, potongHz: Double, jumlahTap: Int = 129) {
    val koefisien: DoubleArray

    init {
        val tap = if (jumlahTap % 2 == 0) jumlahTap + 1 else jumlahTap
        val tengah = (tap - 1) / 2.0
        val fc = potongHz / fs
        val beta = 8.6
        val h = DoubleArray(tap)
        var jumlah = 0.0
        for (n in 0 until tap) {
            val m = n - tengah
            val sinc = if (m == 0.0) 1.0 else sin(PI * 2.0 * fc * m) / (PI * 2.0 * fc * m)
            val rasio = m / tengah
            val arg = beta * sqrt(max(0.0, 1.0 - rasio * rasio))
            val jendela = besselI0(arg) / besselI0(beta)
            h[n] = 2.0 * fc * sinc * jendela
            jumlah += h[n]
        }
        for (n in 0 until tap) h[n] /= jumlah
        koefisien = h
    }

    companion object {
        fun besselI0(x: Double): Double {
            var jumlah = 1.0
            var suku = 1.0
            for (k in 1 until 40) {
                val r = x / (2.0 * k)
                suku *= r * r
                jumlah += suku
                if (suku < 1e-15 * jumlah) break
            }
            return jumlah
        }
    }
}

/** Saturasi lembut asimetris ringan untuk kehangatan analog. */
fun saturasiLembut(x: Double, dorongan: Double = 0.7, bias: Double = 0.045): Double {
    if (dorongan <= 0.0) return x
    val tBias = tanh(dorongan * bias)
    val penyebut = dorongan * (1.0 - tBias * tBias)
    return (tanh(dorongan * (x + bias)) - tBias) / penyebut
}

/**
 * Satu saluran mesin suara: oversampling 2x, kehangatan, bank pita
 * paralel, kompensasi ruang kepala, crossover 3 jalur, volume
 * master skalar murni di akhir.
 */
class MesinSaluran(val lajuContoh: Int = 48000) {
    private val faktor = 2
    private val fsTinggi = lajuContoh * faktor.toDouble()
    private val fir = FirLolosRendah(fsTinggi, minOf(21800.0, lajuContoh * 0.455))
    private val riwayatNaik = DoubleArray(fir.koefisien.size)
    private val riwayatTurun = DoubleArray(fir.koefisien.size)
    private var posisiNaik = 0
    private var posisiTurun = 0

    private val saringanPita = PITA_PLA.map {
        SaringanVariabelKeadaan(fsTinggi, it.frekuensiHz, it.q)
    }
    private val silangRendah = SilangLR4(fsTinggi, SILANG_RENDAH_HZ)
    private val silangTinggi = SilangLR4(fsTinggi, SILANG_TINGGI_HZ)
    private val kompensasiFase = SilangLR4(fsTinggi, SILANG_TINGGI_HZ)

    @Volatile
    var pengaturan: PengaturanSaluran = PengaturanSaluran()

    @Volatile
    var volumeMaster: Double = 1.0

    fun reset() {
        riwayatNaik.fill(0.0)
        riwayatTurun.fill(0.0)
        posisiNaik = 0
        posisiTurun = 0
        saringanPita.forEach { it.reset() }
        silangRendah.reset()
        silangTinggi.reset()
        kompensasiFase.reset()
    }

    private fun saringFir(riwayat: DoubleArray, posisi: Int, x: Double): Double {
        riwayat[posisi] = x
        var y = 0.0
        val h = fir.koefisien
        var idx = posisi
        for (i in h.indices) {
            y += h[i] * riwayat[idx]
            idx--
            if (idx < 0) idx = riwayat.size - 1
        }
        return y
    }

    private fun prosesTinggi(xMasuk: Double): Double {
        val p = pengaturan
        var x = xMasuk
        if (p.kehangatan) x = saturasiLembut(x)

        // Bank pita paralel: keluar = masuk + jumlah((karakter-1) * pita).
        // Kontrol pita menaikkan karakternya saja; saringan pita
        // tetap, jadi bentuk karakternya tidak pernah berubah.
        var y = x
        for (i in saringanPita.indices) {
            val saringan = saringanPita[i]
            saringan.proses(x)
            val db = p.karakterPitaDb[i].toDouble()
            if (db != 0.0) {
                y += (dbKeLinear(db) - 1.0) * saringan.pita
            }
        }

        // Crossover 3 jalur Linkwitz-Riley 4.
        silangRendah.proses(y)
        silangTinggi.proses(silangRendah.tinggi)
        kompensasiFase.proses(silangRendah.rendah)
        val rendah = (kompensasiFase.rendah + kompensasiFase.tinggi) *
            dbKeLinear(p.jalurRendahDb.toDouble())
        val tengah = silangTinggi.rendah * dbKeLinear(p.jalurTengahDb.toDouble())
        val tinggi = silangTinggi.tinggi * dbKeLinear(p.jalurTinggiDb.toDouble())
        val jumlah = rendah + tengah + tinggi
        // Pembatas lembut paling akhir sebelum volume master:
        // puncak besar melunak bertahap, tidak terpotong kasar,
        // dan karakter pita yang dinaikkan tetap benar-benar naik.
        val ambang = 0.85
        val besar = kotlin.math.abs(jumlah)
        return if (besar <= ambang) jumlah
        else kotlin.math.sign(jumlah) *
            (ambang + 0.15 * tanh((besar - ambang) / 0.15))
    }

    /** Proses satu sampel laju dasar, kembalikan satu sampel. */
    fun prosesSampel(x: Double): Double {
        var keluar = 0.0
        for (f in 0 until faktor) {
            val sisip = if (f == 0) x * faktor else 0.0
            val naik = saringFir(riwayatNaik, posisiNaik, sisip)
            posisiNaik = (posisiNaik + 1) % riwayatNaik.size
            val olah = prosesTinggi(naik)
            val turun = saringFir(riwayatTurun, posisiTurun, olah)
            posisiTurun = (posisiTurun + 1) % riwayatTurun.size
            if (f == faktor - 1) keluar = turun
        }
        // Volume satu per saluran, pengali murni paling akhir,
        // lalu volume master perangkat lunak juga murni skalar.
        return keluar * dbKeLinear(pengaturan.volumeSaluranDb.toDouble()) *
            volumeMaster
    }

    fun prosesBlok(masuk: FloatArray, keluar: FloatArray, jumlah: Int) {
        for (i in 0 until jumlah) {
            keluar[i] = prosesSampel(masuk[i].toDouble()).toFloat()
        }
    }
}

/**
 * Mesin stereo dengan kontrol per saluran.
 * Menyala: kiri dan kanan sendiri-sendiri.
 * Mati: satu pengaturan bersama menggerakkan kedua saluran.
 */
class MesinStereo(val lajuContoh: Int = 48000) {
    val kiri = MesinSaluran(lajuContoh)
    val kanan = MesinSaluran(lajuContoh)

    @Volatile
    var kontrolPerSaluran: Boolean = false

    fun terapkan(kiriAtur: PengaturanSaluran, kananAtur: PengaturanSaluran) {
        kiri.pengaturan = kiriAtur
        kanan.pengaturan = if (kontrolPerSaluran) kananAtur else kiriAtur
    }

    fun aturVolumeMaster(volume: Double) {
        kiri.volumeMaster = volume
        kanan.volumeMaster = volume
    }

    fun reset() {
        kiri.reset()
        kanan.reset()
    }

    /** Masuk/keluar berselang kiri-kanan (interleaved), float -1..1. */
    fun prosesStereo(masuk: FloatArray, keluar: FloatArray, jumlahBingkai: Int) {
        for (i in 0 until jumlahBingkai) {
            keluar[i * 2] = kiri.prosesSampel(masuk[i * 2].toDouble()).toFloat()
            keluar[i * 2 + 1] = kanan.prosesSampel(masuk[i * 2 + 1].toDouble()).toFloat()
        }
    }
}
