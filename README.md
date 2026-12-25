# PLA Equalizer

Equalizer dan crossover buatan sendiri, ditulis dengan Bahasa
Nusantara. Tidak ada Java, Kotlin, XML, atau Gradle di pohon ini.

Aturan suara Bos rasa:

- Volume satu per saluran: kanan kanan, kiri kiri. Kontrol per
  saluran bisa dinyalakan (terpisah) atau dimatikan (gabung).
- Pita 31 hertz sampai 16 kilohertz, termasuk 44 hertz, hanya
  kontrol karakter. Tidak ada volume per pita.
- Volume per jalur hanya milik crossover rendah, tengah, tinggi.
- Karakter 44 hertz: bass panjang, halus, bergetar.
- Mesin suara buatan sendiri, hangat dan lembut, treble tidak kasar.

Pemutar musik di dalam aplikasi memakai mesin suara sendiri.
Suara semua aplikasi memakai jalur global Android semaksimal yang
Android izinkan.

CI menyusun dua tahap tanpa JDK dan Gradle: cermin menyusun
penyusun Nusantara, lalu penyusun Nusantara menyusun aplikasi ini.
Bila secret kunci bersama PLA belum dipasang, APK berlabel uji dan
tidak masuk PLA Store.

Badan aplikasi terpisah per bagian di `nusantara/bagian/`:
kepala-beranda, layar equalizer/crossover, pengaturan-utama,
pemilih-lagu, pemutar, dan fungsi equalizer/crossover.
`ci/bangun.py` menggabungkannya urut nama berkas sebelum
penyusun bekerja, supaya memperbaiki satu bagian tidak
mengutak-atik bagian lain. Penyusun Bahasa Nusantara sendiri
belum mendukung impor antar berkas, jadi pemisahan ini di
tingkat berkas badan dan modul runtime penyusun, bukan
impor bahasa.
