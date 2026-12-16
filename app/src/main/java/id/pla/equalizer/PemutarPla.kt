package id.pla.equalizer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pemutar musik PLA: berkas diuraikan, lalu tiap sampel melewati
 * mesin suara buatan sendiri sebelum keluar. Ini jalan pasti
 * equalizer dan crossover PLA bekerja penuh.
 */
class PemutarPla(private val context: Context) {

    @Volatile
    var sedangMain: Boolean = false
        private set

    @Volatile
    private var jeda: Boolean = false

    @Volatile
    private var berhentiDiminta: Boolean = false

    private var utas: Thread? = null
    private var trek: AudioTrack? = null

    var saatBerubah: ((String) -> Unit)? = null

    fun mainkanBerkas(uri: Uri, judul: String) {
        hentikan()
        berhentiDiminta = false
        jeda = false
        utas = Thread {
            try {
                putarBerkas(uri)
                if (!berhentiDiminta) kabar("Selesai: $judul")
            } catch (e: Exception) {
                if (!berhentiDiminta) {
                    kabar("Tidak bisa memutar berkas ini")
                }
            } finally {
                sedangMain = false
                jeda = false
                trek?.runCatching { stop() }
                trek?.release()
                trek = null
            }
        }.apply { name = "pemutar-pla"; start() }
        sedangMain = true
        kabar("Memutar: $judul")
    }

    /** Musik contoh buatan sendiri supaya Bos bisa langsung mencoba. */
    fun mainkanContoh() {
        hentikan()
        berhentiDiminta = false
        jeda = false
        utas = Thread {
            try {
                putarContoh()
                if (!berhentiDiminta) kabar("Musik contoh selesai")
            } catch (e: Exception) {
                if (!berhentiDiminta) kabar("Musik contoh gagal diputar")
            } finally {
                sedangMain = false
                jeda = false
                trek?.runCatching { stop() }
                trek?.release()
                trek = null
            }
        }.apply { name = "pemutar-pla-contoh"; start() }
        sedangMain = true
        kabar("Memutar musik contoh")
    }

    fun jedaAtauLanjut(): String {
        if (!sedangMain) return "Belum ada musik yang diputar"
        jeda = !jeda
        if (jeda) {
            trek?.pause()
            return "Musik dijeda"
        }
        trek?.play()
        return "Musik dilanjutkan"
    }

    fun hentikan() {
        berhentiDiminta = true
        jeda = false
        trek?.runCatching { pause(); flush() }
        utas?.join(300)
        utas = null
        sedangMain = false
    }

    private fun kabar(pesan: String) {
        saatBerubah?.invoke(pesan)
    }

    private fun buatTrek(laju: Int): AudioTrack {
        val ukuran = AudioTrack.getMinBufferSize(
            laju, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT
        ).coerceAtLeast(laju / 2 * 4)
        val hasil = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(laju)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(ukuran * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        trek = hasil
        hasil.play()
        return hasil
    }

    private fun mesinBaru(laju: Int): MesinStereo {
        val mesin = MesinStereo(laju)
        mesin.kontrolPerSaluran = KeadaanSuara.kontrolPerSaluran
        mesin.terapkan(KeadaanSuara.kiri, KeadaanSuara.kanan)
        if (!KeadaanSuara.kontrolPerSaluran) {
            mesin.terapkan(KeadaanSuara.bersama, KeadaanSuara.bersama)
        }
        return mesin
    }

    /** Mesin membaca pengaturan terbaru tiap blok, jadi geseran langsung terdengar. */
    private fun segarkanMesin(mesin: MesinStereo) {
        mesin.kontrolPerSaluran = KeadaanSuara.kontrolPerSaluran
        if (KeadaanSuara.kontrolPerSaluran) {
            mesin.terapkan(KeadaanSuara.kiri, KeadaanSuara.kanan)
        } else {
            mesin.terapkan(KeadaanSuara.bersama, KeadaanSuara.bersama)
        }
    }

    private fun tungguJeda() {
        while (jeda && !berhentiDiminta) {
            Thread.sleep(80)
        }
    }

    private fun putarContoh() {
        val laju = 48000
        val trek = buatTrek(laju)
        val mesin = mesinBaru(laju)
        val durasiDetik = 24
        val blok = 2048
        val masuk = FloatArray(blok * 2)
        val keluar = FloatArray(blok * 2)
        // Pola nada: bass 44 dan 60 Hz panjang, nada tengah, kilau atas.
        val pola = doubleArrayOf(44.0, 60.0, 44.0, 80.0, 60.0, 100.0)
        var sampel = 0L
        val total = laju * durasiDetik
        while (sampel < total && !berhentiDiminta) {
            tungguJeda()
            if (berhentiDiminta) break
            segarkanMesin(mesin)
            for (i in 0 until blok) {
                val t = (sampel + i).toDouble() / laju
                val langkah = (t / 2.0).toInt() % pola.size
                val bass = pola[langkah]
                val selubung = 0.75 + 0.25 * sin(2 * PI * 0.25 * t)
                val kiriSuara = selubung * (
                    0.42 * sin(2 * PI * bass * t) +
                        0.16 * sin(2 * PI * 220.0 * t) +
                        0.08 * sin(2 * PI * 880.0 * t) +
                        0.03 * sin(2 * PI * 6600.0 * t)
                    )
                val kananSuara = selubung * (
                    0.42 * sin(2 * PI * bass * t) +
                        0.16 * sin(2 * PI * 277.0 * t) +
                        0.08 * sin(2 * PI * 1108.0 * t) +
                        0.03 * sin(2 * PI * 8800.0 * t)
                    )
                masuk[i * 2] = kiriSuara.toFloat()
                masuk[i * 2 + 1] = kananSuara.toFloat()
            }
            mesin.prosesStereo(masuk, keluar, blok)
            trek.write(keluar, 0, keluar.size, AudioTrack.WRITE_BLOCKING)
            sampel += blok
        }
    }

    private fun putarBerkas(uri: Uri) {
        val pengekstrak = MediaExtractor()
        pengekstrak.setDataSource(context, uri, null)
        var jalurSuara = -1
        var format: MediaFormat? = null
        for (i in 0 until pengekstrak.trackCount) {
            val f = pengekstrak.getTrackFormat(i)
            val jenis = f.getString(MediaFormat.KEY_MIME) ?: ""
            if (jenis.startsWith("audio/")) {
                jalurSuara = i
                format = f
                break
            }
        }
        if (jalurSuara < 0 || format == null) {
            pengekstrak.release()
            throw IllegalArgumentException("Tidak ada jalur suara")
        }
        pengekstrak.selectTrack(jalurSuara)
        val laju = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val saluran = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val jenis = format.getString(MediaFormat.KEY_MIME)!!
        val codec = MediaCodec.createDecoderByType(jenis)
        codec.configure(format, null, null, 0)
        codec.start()
        val trek = buatTrek(laju)
        val mesin = mesinBaru(laju)
        val info = MediaCodec.BufferInfo()
        var masukanSelesai = false
        var keluaranSelesai = false
        try {
            while (!keluaranSelesai && !berhentiDiminta) {
                tungguJeda()
                if (berhentiDiminta) break
                if (!masukanSelesai) {
                    val indeks = codec.dequeueInputBuffer(10000)
                    if (indeks >= 0) {
                        val penyangga = codec.getInputBuffer(indeks)
                        val ukuran = if (penyangga != null) {
                            pengekstrak.readSampleData(penyangga, 0)
                        } else -1
                        if (ukuran < 0) {
                            codec.queueInputBuffer(
                                indeks, 0, 0, 0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            masukanSelesai = true
                        } else {
                            codec.queueInputBuffer(
                                indeks, 0, ukuran,
                                pengekstrak.sampleTime, 0
                            )
                            pengekstrak.advance()
                        }
                    }
                }
                val indeksKeluar = codec.dequeueOutputBuffer(info, 10000)
                if (indeksKeluar >= 0) {
                    val penyangga = codec.getOutputBuffer(indeksKeluar)
                    if (penyangga != null && info.size > 0) {
                        tulisPcm16(penyangga, info, saluran, mesin, trek)
                    }
                    codec.releaseOutputBuffer(indeksKeluar, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        keluaranSelesai = true
                    }
                }
            }
        } finally {
            runCatching { codec.stop() }
            codec.release()
            pengekstrak.release()
        }
    }

    private fun tulisPcm16(
        penyangga: ByteBuffer,
        info: MediaCodec.BufferInfo,
        saluran: Int,
        mesin: MesinStereo,
        trek: AudioTrack
    ) {
        penyangga.position(info.offset)
        penyangga.limit(info.offset + info.size)
        val pendek = penyangga.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val jumlahSampel = pendek.remaining()
        val bingkai = if (saluran >= 2) jumlahSampel / 2 else jumlahSampel
        if (bingkai <= 0) return
        val masuk = FloatArray(bingkai * 2)
        for (i in 0 until bingkai) {
            if (saluran >= 2) {
                masuk[i * 2] = pendek.get() / 32768f
                masuk[i * 2 + 1] = pendek.get() / 32768f
            } else {
                val nilai = pendek.get() / 32768f
                masuk[i * 2] = nilai
                masuk[i * 2 + 1] = nilai
            }
        }
        segarkanMesin(mesin)
        val keluar = FloatArray(bingkai * 2)
        mesin.prosesStereo(masuk, keluar, bingkai)
        trek.write(keluar, 0, keluar.size, AudioTrack.WRITE_BLOCKING)
    }
}
