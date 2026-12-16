package id.pla.equalizer

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import id.pla.design.PlaCheckRow
import id.pla.design.PlaChoiceRow
import id.pla.design.PlaHairline
import id.pla.design.PlaIcons
import id.pla.design.PlaInfoRow
import id.pla.design.PlaLiveStatus
import id.pla.design.PlaMenuRow
import id.pla.design.PlaPrimaryButton
import id.pla.design.PlaScreen
import id.pla.design.PlaSecondaryButton
import id.pla.design.PlaSectionTitle
import id.pla.design.PlaSpacing
import id.pla.design.PlaTheme
import id.pla.design.PlaTopBar
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PenyimpanPengaturan.muat(this)
        val versi = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull() ?: "0.1.0"
        setContent {
            PlaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AplEqualizer(versi)
                }
            }
        }
    }
}

private enum class Layar { BERANDA, EQUALIZER, PEMUTAR, BANTUAN }

@Composable
fun AplEqualizer(versi: String) {
    val context = LocalContext.current
    var layar by remember { mutableStateOf(Layar.BERANDA) }
    var status by remember { mutableStateOf<String?>(null) }
    var segar by remember { mutableStateOf(0) }
    val pemutar = remember { PemutarPla(context.applicationContext) }

    DisposableEffect(pemutar) {
        pemutar.saatBerubah = { pesan -> status = pesan }
        onDispose { pemutar.hentikan() }
    }

    fun simpanDanTerapkan(pesan: String? = null) {
        PenyimpanPengaturan.simpan(context)
        LayananGlobal.terapkan(context)
        segar++
        if (pesan != null) status = pesan
    }

    key(layar) {
        PlaScreen(
            title = when (layar) {
                Layar.BERANDA -> "Beranda PLA Equalizer"
                Layar.EQUALIZER -> "Equalizer"
                Layar.PEMUTAR -> "Pemutar musik"
                Layar.BANTUAN -> "Bantuan"
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PlaSpacing.m)
            ) {
                when (layar) {
                    Layar.BERANDA -> {
                        PlaTopBar(title = "PLA Equalizer")
                        PlaLiveStatus(status)
                        PlaMenuRow(
                            icon = PlaIcons.Sound,
                            title = "Equalizer",
                            subtitle = "Karakter 31 Hz sampai 16 kHz"
                        ) { layar = Layar.EQUALIZER }
                        PlaHairline()
                        PlaMenuRow(
                            icon = PlaIcons.Open,
                            title = "Pemutar musik",
                            subtitle = "Mesin suara PLA penuh"
                        ) { layar = Layar.PEMUTAR }
                        PlaHairline()
                        PlaMenuRow(
                            icon = PlaIcons.Help,
                            title = "Bantuan"
                        ) { layar = Layar.BANTUAN }
                        PlaSectionTitle("Akses global")
                        key(segar) {
                            PlaCheckRow(
                                text = "Kontrol musik aplikasi lain",
                                checked = KeadaanSuara.globalAktif
                            ) { nyala ->
                                if (nyala) {
                                    if (Build.VERSION.SDK_INT >= 33 &&
                                        context.checkSelfPermission(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        (context as? ComponentActivity)
                                            ?.requestPermissions(
                                                arrayOf(
                                                    Manifest.permission
                                                        .POST_NOTIFICATIONS
                                                ), 7
                                            )
                                    }
                                    LayananGlobal.nyalakan(context)
                                    status = "Equalizer global dinyalakan"
                                } else {
                                    LayananGlobal.matikan(context)
                                    status = "Equalizer global dimatikan"
                                }
                                segar++
                            }
                            PlaInfoRow(
                                label = "Keadaan global",
                                value = KeadaanSuara.globalKeterangan
                            )
                        }
                        Spacer(Modifier.height(PlaSpacing.l))
                        PlaInfoRow(label = "Versi", value = versi)
                        Spacer(Modifier.height(PlaSpacing.l))
                    }

                    Layar.EQUALIZER -> {
                        PlaTopBar(title = "Equalizer", onBack = { layar = Layar.BERANDA })
                        PlaLiveStatus(status)
                        key(segar) {
                            PlaCheckRow(
                                text = "Kontrol per saluran",
                                checked = KeadaanSuara.kontrolPerSaluran
                            ) { nyala ->
                                if (nyala) {
                                    KeadaanSuara.kiri =
                                        KeadaanSuara.bersama.salin()
                                    KeadaanSuara.kanan =
                                        KeadaanSuara.bersama.salin()
                                    KeadaanSuara.kontrolPerSaluran = true
                                    simpanDanTerapkan(
                                        "Kontrol per saluran menyala, " +
                                            "kiri dan kanan sendiri-sendiri"
                                    )
                                } else {
                                    KeadaanSuara.bersama =
                                        KeadaanSuara.kiri.salin()
                                    KeadaanSuara.kontrolPerSaluran = false
                                    simpanDanTerapkan(
                                        "Kontrol per saluran mati, " +
                                            "kedua saluran jadi satu"
                                    )
                                }
                            }
                        }
                        var saluranKanan by remember { mutableStateOf(false) }
                        if (KeadaanSuara.kontrolPerSaluran) {
                            PlaChoiceRow(
                                text = "Saluran kiri",
                                selected = !saluranKanan
                            ) {
                                saluranKanan = false
                                status = "Mengatur saluran kiri"
                            }
                            PlaChoiceRow(
                                text = "Saluran kanan",
                                selected = saluranKanan
                            ) {
                                saluranKanan = true
                                status = "Mengatur saluran kanan"
                            }
                        }
                        val atur = KeadaanSuara.pengaturanUntuk(saluranKanan)
                        val namaSaluran = when {
                            !KeadaanSuara.kontrolPerSaluran -> ""
                            saluranKanan -> " kanan"
                            else -> " kiri"
                        }

                        PlaSectionTitle("Volume saluran")
                        BarisGeser(
                            label = "Volume$namaSaluran",
                            nilaiDb = atur.volumeSaluranDb,
                            rentang = -24f..6f,
                            saatUbah = { atur.volumeSaluranDb = it; segar++ },
                            saatSelesai = {
                                simpanDanTerapkan(
                                    "Volume$namaSaluran " +
                                        formatDb(atur.volumeSaluranDb)
                                )
                            }
                        )

                        PlaSectionTitle("Pilihan cepat")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    atur.ratakan()
                                    simpanDanTerapkan("Semua karakter pita rata")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = PlaSpacing.touchMin)
                            ) { Text("Rata") }
                            Spacer(Modifier.padding(horizontal = PlaSpacing.xs))
                            OutlinedButton(
                                onClick = {
                                    atur.ratakan()
                                    atur.karakterPitaDb[1] = 4f
                                    atur.karakterPitaDb[2] = 5f
                                    atur.karakterPitaDb[3] = 3f
                                    atur.karakterPitaDb[5] = 1f
                                    simpanDanTerapkan("Bass hangat dipilih")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = PlaSpacing.touchMin)
                            ) { Text("Bass hangat") }
                            Spacer(Modifier.padding(horizontal = PlaSpacing.xs))
                            OutlinedButton(
                                onClick = {
                                    atur.ratakan()
                                    atur.karakterPitaDb[8] = 1f
                                    atur.karakterPitaDb[11] = 2f
                                    atur.karakterPitaDb[13] = 3f
                                    atur.karakterPitaDb[14] = 2f
                                    simpanDanTerapkan("Jernih dipilih")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = PlaSpacing.touchMin)
                            ) { Text("Jernih") }
                        }

                        PlaSectionTitle("Karakter pita")
                        PITA_PLA.forEachIndexed { indeks, pita ->
                            BarisGeser(
                                label = "Karakter ${pita.nama}$namaSaluran",
                                nilaiDb = atur.karakterPitaDb[indeks],
                                saatUbah = { nilai ->
                                    atur.karakterPitaDb[indeks] = nilai
                                    segar++
                                },
                                saatSelesai = {
                                    simpanDanTerapkan(
                                        "Karakter ${pita.nama}$namaSaluran " +
                                            formatKarakter(atur.karakterPitaDb[indeks])
                                    )
                                }
                            )
                        }

                        PlaSectionTitle("Crossover")
                        BarisGeser(
                            label = "Jalur rendah$namaSaluran",
                            nilaiDb = atur.jalurRendahDb,
                            saatUbah = { atur.jalurRendahDb = it; segar++ },
                            saatSelesai = {
                                simpanDanTerapkan(
                                    "Jalur rendah$namaSaluran " +
                                        formatDb(atur.jalurRendahDb)
                                )
                            }
                        )
                        BarisGeser(
                            label = "Jalur tengah$namaSaluran",
                            nilaiDb = atur.jalurTengahDb,
                            saatUbah = { atur.jalurTengahDb = it; segar++ },
                            saatSelesai = {
                                simpanDanTerapkan(
                                    "Jalur tengah$namaSaluran " +
                                        formatDb(atur.jalurTengahDb)
                                )
                            }
                        )
                        BarisGeser(
                            label = "Jalur tinggi$namaSaluran",
                            nilaiDb = atur.jalurTinggiDb,
                            saatUbah = { atur.jalurTinggiDb = it; segar++ },
                            saatSelesai = {
                                simpanDanTerapkan(
                                    "Jalur tinggi$namaSaluran " +
                                        formatDb(atur.jalurTinggiDb)
                                )
                            }
                        )

                        PlaSectionTitle("Kehangatan")
                        key(segar) {
                            PlaCheckRow(
                                text = "Kehangatan analog$namaSaluran",
                                checked = atur.kehangatan
                            ) { nyala ->
                                atur.kehangatan = nyala
                                simpanDanTerapkan(
                                    if (nyala) "Kehangatan analog menyala"
                                    else "Kehangatan analog mati"
                                )
                            }
                        }
                        Spacer(Modifier.height(PlaSpacing.l))
                    }

                    Layar.PEMUTAR -> {
                        PlaTopBar(title = "Pemutar musik", onBack = {
                            layar = Layar.BERANDA
                        })
                        PlaLiveStatus(status)
                        val pemilih = rememberLauncherForActivityResult(
                            ActivityResultContracts.OpenDocument()
                        ) { uri: Uri? ->
                            if (uri == null) {
                                status = "Tidak ada berkas dipilih"
                            } else {
                                val judul = namaBerkas(context, uri)
                                pemutar.mainkanBerkas(uri, judul)
                            }
                        }
                        Spacer(Modifier.height(PlaSpacing.m))
                        PlaPrimaryButton(text = "Pilih berkas musik", onClick = {
                            pemilih.launch(arrayOf("audio/*"))
                        })
                        Spacer(Modifier.height(PlaSpacing.m))
                        PlaSecondaryButton(text = "Putar musik contoh", onClick = {
                            pemutar.mainkanContoh()
                        })
                        Spacer(Modifier.height(PlaSpacing.m))
                        PlaSecondaryButton(text = "Jeda atau lanjut", onClick = {
                            status = pemutar.jedaAtauLanjut()
                        })
                        Spacer(Modifier.height(PlaSpacing.m))
                        PlaSecondaryButton(text = "Berhenti", onClick = {
                            if (pemutar.sedangMain) {
                                pemutar.hentikan()
                                status = "Musik berhenti"
                            } else {
                                status = "Belum ada musik yang diputar"
                            }
                        })
                        Spacer(Modifier.height(PlaSpacing.l))
                        Text(
                            "Geser karakter pita di Equalizer saat musik " +
                                "bermain, perubahan langsung terdengar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Layar.BANTUAN -> {
                        PlaTopBar(title = "Bantuan", onBack = { layar = Layar.BERANDA })
                        PlaLiveStatus(status)
                        BantuanIsi()
                    }
                }
            }
        }
    }
}

fun formatDb(db: Float): String {
    val bulat = db.roundToInt()
    return when {
        bulat > 0 -> "naik $bulat desibel"
        bulat < 0 -> "turun ${-bulat} desibel"
        else -> "rata"
    }
}

fun formatKarakter(db: Float): String {
    val bulat = db.roundToInt()
    return when {
        bulat > 0 -> "naik $bulat"
        bulat < 0 -> "turun ${-bulat}"
        else -> "rata"
    }
}

@Composable
private fun BarisGeser(
    label: String,
    nilaiDb: Float,
    rentang: ClosedFloatingPointRange<Float> = -12f..12f,
    saatUbah: (Float) -> Unit,
    saatSelesai: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PlaSpacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics {}
            )
            Text(
                if (label.startsWith("Karakter")) formatKarakter(nilaiDb)
                else formatDb(nilaiDb),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
        Slider(
            value = nilaiDb,
            onValueChange = { saatUbah(it.roundToInt().toFloat()) },
            onValueChangeFinished = saatSelesai,
            valueRange = rentang,
            steps = (rentang.endInclusive - rentang.start).toInt() - 1,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PlaSpacing.touchMin)
                .semantics {
                    contentDescription = label
                    stateDescription =
                        if (label.startsWith("Karakter")) {
                            formatKarakter(nilaiDb)
                        } else {
                            formatDb(nilaiDb)
                        }
                }
        )
    }
}

@Composable
private fun BantuanIsi() {
    val paragraf = listOf(
        "Cara mencoba" to
            "Buka Pemutar musik, ketuk Putar musik contoh. Lalu kembali, " +
            "buka Equalizer, naikkan karakter 44 Hz dan dengarkan " +
            "bass-nya tetap panjang dan halus bergetar, karakternya " +
            "yang menguat, bukan berubah jadi kasar.",
        "Kontrol per saluran" to
            "Nyalakan Kontrol per saluran bila kiri dan kanan mau diatur " +
            "sendiri-sendiri. Matikan bila kedua saluran mau jadi satu. " +
            "Saat dimatikan, pengaturan saluran kiri yang dipakai bersama.",
        "Crossover" to
            "Jalur rendah, tengah, dan tinggi punya volume sendiri. " +
            "Karakter jalur rendah lembut dan panjang, volumenya saja " +
            "yang berubah saat digeser.",
        "Akses global" to
            "Nyalakan Kontrol musik aplikasi lain di Beranda untuk " +
            "mengontrol musik dari aplikasi lain semaksimal yang " +
            "Android izinkan. Sebagian aplikasi dan sebagian HP " +
            "membatasi jalan ini, jadi hasilnya bisa berbeda tiap " +
            "aplikasi. Di Pemutar musik PLA, mesin suara buatan " +
            "sendiri bekerja penuh dan pasti.",
        "Volume dan karakter" to
            "Volume jadi satu per saluran: kanan ya kanan, kiri ya " +
            "kiri. Pita equalizer adalah kontrol karakter, bukan " +
            "volume. Volume sendiri per jalur hanya milik crossover " +
            "rendah, tengah, dan tinggi, karena karakternya sendiri.",
        "Mesin suara sendiri" to
            "Pita, crossover, dan kehangatan di pemutar PLA dihitung " +
            "mesin buatan sendiri, bukan mesin equalizer orang lain. " +
            "Karakter tiap pita tetap konsisten saat dinaikkan dan " +
            "tidak terpengaruh volume saluran."
    )
    paragraf.forEach { (judul, isi) ->
        PlaSectionTitle(judul)
        Text(
            isi,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
    Spacer(Modifier.height(PlaSpacing.l))
}

private fun namaBerkas(context: android.content.Context, uri: Uri): String {
    var nama = "musik pilihan"
    runCatching {
        context.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { kursor ->
            if (kursor.moveToFirst()) {
                val indeks = kursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (indeks >= 0) {
                    kursor.getString(indeks)?.let { nama = it }
                }
            }
        }
    }
    return nama
}
