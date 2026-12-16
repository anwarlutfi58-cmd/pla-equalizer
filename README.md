# PLA Equalizer

Equalizer dan crossover buatan sendiri dari nol, perintah Bos rasa.

Rancangan Bos: volume jadi satu per saluran, kanan ya kanan, kiri
ya kiri. Pita equalizer adalah kontrol karakter: menaikkan
karakter pita seperti 60 Hz memperkuat karakternya saja, tidak ada
volume per pita. Volume sendiri per jalur hanya milik crossover
(low, mid, high), karena karakternya dia sendiri. Karakter tiap
pita tetap konsisten saat dinaikkan dan tidak terpengaruh volume
saluran.

- Karakter pita 31 Hz sampai 16 kHz, termasuk pita 44 Hz yang
  bass-nya panjang dan bergetar halus.
- Satu volume per saluran, dengan kontrol per saluran kanan/kiri
  yang bisa dinyalakan dan dimatikan. Mati berarti kedua saluran
  jadi satu.
- Crossover rendah, tengah, tinggi dengan volume tiap jalur.
  Karakter jalur rendah lembut dan panjang.
- Kehangatan analog lembut, pengolahan laju contoh lebih tinggi.
- Pemutar musik sendiri dengan mesin suara PLA penuh.
- Akses global semaksimal yang Android izinkan untuk mengontrol
  musik aplikasi lain.

Mesin suara ditulis sendiri, bukan mesin equalizer orang lain.
