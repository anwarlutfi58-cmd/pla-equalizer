package id.pla.equalizer

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Bukti aturan tampilan tetap Bos rasa: nama dan versi satu kali,
 * label TalkBack bersih, tangkapan layar render disimpan untuk
 * diperiksa sendiri sebelum bilang selesai.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TampilanEqualizerTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun simpanTangkapanLayar(namaBerkas: String) {
        val gambar: Bitmap? = try {
            composeRule.onRoot().captureToImage().asAndroidBitmap()
        } catch (e: Throwable) {
            println("captureToImage gagal, mencoba gambar jendela: ${e.message}")
            try {
                val akar = composeRule.activity.window.decorView
                val lebar = if (akar.width > 0) akar.width else 1080
                val tinggi = if (akar.height > 0) akar.height else 1920
                akar.measure(
                    android.view.View.MeasureSpec.makeMeasureSpec(
                        lebar, android.view.View.MeasureSpec.EXACTLY
                    ),
                    android.view.View.MeasureSpec.makeMeasureSpec(
                        tinggi, android.view.View.MeasureSpec.EXACTLY
                    )
                )
                akar.layout(0, 0, lebar, tinggi)
                val bitmap = Bitmap.createBitmap(
                    lebar, tinggi, Bitmap.Config.ARGB_8888
                )
                akar.draw(android.graphics.Canvas(bitmap))
                bitmap
            } catch (e2: Throwable) {
                println("Tangkapan layar gagal dibuat: ${e2.message}")
                null
            }
        }
        if (gambar == null) return
        try {
            val folder = File("build/tangkapan-layar")
            folder.mkdirs()
            FileOutputStream(File(folder, namaBerkas)).use { aliran ->
                gambar.compress(Bitmap.CompressFormat.PNG, 100, aliran)
            }
            println("Tangkapan layar tersimpan: $namaBerkas")
        } catch (e: Throwable) {
            println("Tangkapan layar gagal disimpan: ${e.message}")
        }
    }

    private fun periksaLabelKlikBersih() {
        val simpul = composeRule.onAllNodes(hasClickAction())
            .fetchSemanticsNodes()
        for (node in simpul) {
            val deskripsi = node.config.getOrElseNullable(
                SemanticsProperties.ContentDescription
            ) { null }?.joinToString(" ") ?: ""
            val teks = node.config.getOrElseNullable(
                SemanticsProperties.Text
            ) { null }?.joinToString(" ") { it.text } ?: ""
            val label = (deskripsi + " " + teks).trim()
            assertTrue("label kosong pada simpul klik", label.isNotEmpty())
            // Tidak ada kata dobel berurutan seperti "emoji emoji".
            val kata = label.lowercase().split(Regex("\\s+"))
            for (i in 1 until kata.size) {
                assertTrue(
                    "kata dobel pada label: $label",
                    kata[i] != kata[i - 1]
                )
            }
        }
    }

    @Test
    fun berandaNamaDanVersiSatuKali() {
        composeRule.waitForIdle()
        val jumlahNama = composeRule.onAllNodesWithText("PLA Equalizer")
            .fetchSemanticsNodes().size
        assertTrue("nama tampil $jumlahNama kali", jumlahNama == 1)
        val jumlahVersi = composeRule.onAllNodesWithText("Versi")
            .fetchSemanticsNodes().size
        assertTrue("versi tampil $jumlahVersi kali", jumlahVersi == 1)
        composeRule.onNode(
            SemanticsMatcher.expectValue(
                SemanticsProperties.PaneTitle, "Beranda PLA Equalizer"
            )
        ).assertExists()
        periksaLabelKlikBersih()
        simpanTangkapanLayar("beranda-pla-equalizer.png")
    }

    @Test
    fun layarEqualizerLabelPitaBersih() {
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(
            "Equalizer, Karakter 31 Hz sampai 16 kHz"
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Kontrol per saluran")
            .assertExists()
        composeRule.onNodeWithContentDescription("Volume")
            .performScrollTo().assertExists()
        composeRule.onNodeWithContentDescription("Karakter 31 Hz")
            .performScrollTo().assertExists()
        composeRule.onNodeWithContentDescription("Karakter 44 Hz")
            .performScrollTo().assertExists()
        composeRule.onNodeWithContentDescription("Karakter 16 kHz")
            .performScrollTo().assertExists()
        composeRule.onNodeWithContentDescription("Jalur rendah")
            .performScrollTo().assertExists()
        composeRule.onNodeWithContentDescription("Jalur tengah")
            .performScrollTo().assertExists()
        composeRule.onNodeWithContentDescription("Jalur tinggi")
            .performScrollTo().assertExists()
        periksaLabelKlikBersih()
        simpanTangkapanLayar("equalizer-pla.png")
    }

    @Test
    fun layarPemutarDanBantuan() {
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(
            "Pemutar musik, Mesin suara PLA penuh"
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Putar musik contoh")
            .assertExists()
        simpanTangkapanLayar("pemutar-pla.png")
    }
}
