package id.pla.equalizer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.audiofx.AudioEffect
import android.media.audiofx.DynamicsProcessing
import android.os.Build
import android.os.IBinder
import kotlin.math.sqrt

/**
 * Akses global semaksimal yang Android izinkan untuk aplikasi biasa.
 *
 * Android tidak memberi aplikasi biasa jalan untuk menyisipkan kode
 * DSP sendiri ke jalur suara semua aplikasi lain; itu hanya bisa
 * pustaka efek milik pabrikan. Jalan resmi yang tersedia:
 * 1. Efek DynamicsProcessing pada sesi keluaran global (sesi 0),
 *    cara lama yang masih bekerja di banyak HP.
 * 2. Sesi suara yang disiarkan aplikasi pemutar lewat
 *    ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION.
 *
 * DynamicsProcessing mendukung saluran kiri/kanan dengan parameter
 * sendiri-sendiri, jadi kontrol per saluran Bos tetap berlaku.
 * Mesin DSP buatan sendiri berjalan penuh di pemutar PLA.
 */
class LayananGlobal : Service() {

    private val efek = mutableMapOf<Int, DynamicsProcessing>()
    private var penerimaSesi: BroadcastReceiver? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        PenyimpanPengaturan.muat(this)
        buatSaluranNotifikasi()
        val notifikasi = buatNotifikasi()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                ID_NOTIFIKASI, notifikasi,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(ID_NOTIFIKASI, notifikasi)
        }
        daftarPenerimaSesi()
        pasangEfek(0)
        perbaruiKeadaan()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            AKSI_TERAPKAN -> terapkanSemua()
            AKSI_BERHENTI -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        penerimaSesi?.let { runCatching { unregisterReceiver(it) } }
        penerimaSesi = null
        efek.values.forEach { runCatching { it.release() } }
        efek.clear()
        KeadaanSuara.globalAktif = false
        KeadaanSuara.jumlahSesiGlobal = 0
        KeadaanSuara.globalKeterangan = "dimatikan"
        super.onDestroy()
    }

    private fun daftarPenerimaSesi() {
        val penerima = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val sesi = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, -1)
                if (sesi <= 0) return
                when (intent.action) {
                    AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION ->
                        pasangEfek(sesi)
                    AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> {
                        efek.remove(sesi)?.let { runCatching { it.release() } }
                        perbaruiKeadaan()
                    }
                }
            }
        }
        penerimaSesi = penerima
        val saringan = IntentFilter().apply {
            addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
            addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(penerima, saringan, RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(penerima, saringan)
        }
    }

    private fun pasangEfek(sesi: Int) {
        if (efek.containsKey(sesi)) {
            terapkanKe(efek[sesi] ?: return)
            return
        }
        try {
            val konfigurasi = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2, // saluran kiri dan kanan
                true, PITA_PLA.size, // PreEQ menyala, jumlah pita
                false, 0, // kompresor multiband mati
                false, 0, // PostEQ mati
                true // pembatas menyala
            ).build()
            val dp = DynamicsProcessing(0, sesi, konfigurasi)
            dp.enabled = true
            efek[sesi] = dp
            terapkanKe(dp)
        } catch (e: Exception) {
            if (sesi == 0) {
                KeadaanSuara.globalKeterangan =
                    "sesi global tidak didukung HP ini"
            }
        }
        perbaruiKeadaan()
    }

    /** Terapkan pengaturan PLA ke satu efek, kiri dan kanan terpisah. */
    private fun terapkanKe(dp: DynamicsProcessing) {
        for (saluran in 0..1) {
            val atur = KeadaanSuara.pengaturanUntuk(saluranKanan = saluran == 1)
            try {
                // Volume jadi satu per saluran: kanan ya kanan,
                // kiri ya kiri. Pembatas menjaga puncak.
                dp.setInputGainbyChannel(saluran, atur.volumeSaluranDb)
                val eq = DynamicsProcessing.Eq(true, true, PITA_PLA.size)
                for (i in PITA_PLA.indices) {
                    val potong = if (i < PITA_PLA.lastIndex) {
                        sqrt(PITA_PLA[i].frekuensiHz * PITA_PLA[i + 1].frekuensiHz)
                    } else {
                        20000.0
                    }
                    eq.setBand(
                        i,
                        DynamicsProcessing.EqBand(
                            true, potong.toFloat(), atur.karakterPitaDb[i]
                        )
                    )
                }
                dp.setPreEqByChannelIndex(saluran, eq)
            } catch (e: Exception) {
                // Satu saluran gagal tidak boleh menjatuhkan layanan.
            }
        }
    }

    private fun terapkanSemua() {
        efek.values.forEach { terapkanKe(it) }
        perbaruiKeadaan()
    }

    private fun perbaruiKeadaan() {
        KeadaanSuara.jumlahSesiGlobal = efek.size
        KeadaanSuara.globalAktif = efek.isNotEmpty()
        KeadaanSuara.globalKeterangan = when {
            efek.containsKey(0) && efek.size > 1 ->
                "menyala, sesi global dan ${efek.size - 1} sesi aplikasi"
            efek.containsKey(0) -> "menyala di sesi global"
            efek.isNotEmpty() -> "menyala di ${efek.size} sesi aplikasi"
            else -> "tidak ada sesi yang bisa dikontrol di HP ini"
        }
    }

    private fun buatSaluranNotifikasi() {
        val manajer = getSystemService(NotificationManager::class.java)
        val saluran = NotificationChannel(
            SALURAN_NOTIFIKASI, "Equalizer global",
            NotificationManager.IMPORTANCE_LOW
        )
        saluran.description = "Equalizer PLA mengontrol musik aplikasi lain"
        manajer.createNotificationChannel(saluran)
    }

    private fun buatNotifikasi(): Notification {
        val buka = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val berhenti = PendingIntent.getService(
            this, 1,
            Intent(this, LayananGlobal::class.java).setAction(AKSI_BERHENTI),
            PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, SALURAN_NOTIFIKASI)
            .setContentTitle("Equalizer global menyala")
            .setContentText("Ketuk untuk membuka PLA Equalizer")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(buka)
            .addAction(
                Notification.Action.Builder(
                    null, "Matikan", berhenti
                ).build()
            )
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val ID_NOTIFIKASI = 4101
        private const val SALURAN_NOTIFIKASI = "equalizer-global"
        const val AKSI_TERAPKAN = "id.pla.equalizer.TERAPKAN"
        const val AKSI_BERHENTI = "id.pla.equalizer.BERHENTI"

        fun nyalakan(context: Context) {
            val intent = Intent(context, LayananGlobal::class.java)
            context.startForegroundService(intent)
        }

        fun terapkan(context: Context) {
            if (!KeadaanSuara.globalAktif) return
            val intent = Intent(context, LayananGlobal::class.java)
                .setAction(AKSI_TERAPKAN)
            runCatching { context.startService(intent) }
        }

        fun matikan(context: Context) {
            context.stopService(Intent(context, LayananGlobal::class.java))
        }
    }
}
