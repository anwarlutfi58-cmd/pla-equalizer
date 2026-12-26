# Catatan Rilis PLA Equalizer

Versi uji 1.0.22 (26 Desember 2026, audit diam-diam
atas v1.0.21 terkirim, vonis Bos atas v1.0.21 belum
ada): empat cacat yang sudah ketemu ditambal supaya
Bos tidak menguji versi yang cacatnya diketahui.
Pertama, status dan tombol tidak disinkronkan saat
utas audio mati sendiri: ekor jalankanAudio kini
menulis balik laguBerbunyi, nadaBerbunyi, labelPutar,
dan statusEqualizer dari keadaan nyata sebelum
keadaanAudio dinolkan, lagu atau nada selesai dan
gagal terbaca jelas, nada contoh ikut memasang label
Berhenti, dan onResume tiap layar menyegarkan status
dari keadaanAudio lalu tulisan layar. Kedua,
berhentiLagu di onDestroy Beranda kini hanya bila
isFinishing dan bukan isChangingConfigurations,
jadi rotasi dan penghancuran Beranda di latar oleh
sistem tidak membunuh lagu; cek itu hanya di
onDestroy peluncur, tungguJeda dan runtime tetap
terlarang memeriksa isFinishing. Ketiga, write
AudioTrack negatif atau trek hilang berhenti terang
dengan pengumuman galat dan status sinkron di
putarBerkas, putarContoh, dan putarDataPCM; write
nol sesaat ditunggu 10 ms, jeda bukan gagal, lima
puluh nol berturut di luar jeda gagal terang, sisa
chunk tidak dibuang diam-diam. Keempat, beban
berkala utas audio dihapus: medan badan di-cache
sekali dari Hitung, 27 Field, bacaPengaturanEq dan
hitungKoefisien hanya jalan bila versiPengaturan
yang dinaikkan penangan geser dan preset berubah
atau laju sampel berubah, tanpa 22
NoSuchFieldException dan refleksi tiap baca.
Karakter, volume, koefisien, dan hasil DSP tidak
diubah; kuras codec tambahan dilewati karena risiko
mengubah urutan bunyi. Berpasangan penyusun umum5
dan cermin susun_gabungan kedua repo, badan pemilih
dan fungsi equalizer/crossover tidak diubah, satu
tombol Putar/Berhenti, label tepat sekali, aturan
bahasa 0.9 tidak berubah. Gerbang periksa_apk kedua
repo diperluas dan terbukti menolak APK v1.0.21 lama
serta menerima v1.0.22. Bootstrap gen1 sama gen2
byte-identik, dexdump resmi dan soft-fail bersih.
Kunci uji tetap RSA 2048 bit di luar repo, bukan
kunci bersama PLA, tidak masuk PLA Store. Emulator
rusak dini pada sesi ini, jadi bunyi, rotasi, dan
selesai sendiri belum terbukti di Galaxy A06,
menunggu vonis Bos.

Versi uji 1.0.21 (26 Desember 2026, perbaikan dari
uji Bos): Bos melaporkan tombol Kembali dari menu
membuat lagu sunyi, status tetap memutar, harus Stop
lalu Putar dari nol, dan suara patah-patah berselang.
Akar sunyi bukan onDestroy lagi: tungguJeda memeriksa
isFinishing pada konteks layar depan; menu yang baru
finish terbaca sebelum Beranda onResume, jadi utas
audio menganggap navigasi biasa sebagai perintah
berhenti. Blok isFinishing di tungguJeda dihapus
berpasangan penyusun umum5 dan cermin susun_gabungan
kedua repo; sinyal berhenti hanya mintaBerhenti dari
berhentiLagu, tombol Putar/Berhenti dan onDestroy
Beranda. Gerbang periksa_apk kedua repo kini menolak
tungguJeda yang memanggil Activity.isFinishing dan
mewajibkan prioritas utas audio, terbukti menolak APK
v1.0.20 lama. Patah-patah diperbaiki tanpa mengubah
karakter, volume, atau hasil DSP: penampung
AudioTrack max(4x minBuffer, 65536) cap 131072 byte,
prioritas utas audio -16 lewat
Process.setThreadPriority, chunk codec di atas 4096
short diiris sampai habis tidak dibuang lagi (FLAC,
WAV, blok besar), write diulang sampai tuntas dan
berhenti membatalkan sisa, play sesudah write pertama
berhasil termasuk sesudah ganti laju sampel, nada
contoh, dan PCM. Bootstrap gen1 sama gen2
byte-identik, dexdump resmi dan soft-fail bersih.
Badan terpisah pemilih, pemutar, dan
equalizer/crossover tidak diubah. Aturan bahasa 0.9
tidak berubah, label tepat sekali, satu tombol
Putar/Berhenti utuh. Kunci uji tetap RSA 2048 bit di
luar repo, bukan kunci bersama PLA, tidak masuk PLA
Store. Emulator repro rusak pada sesi ini, jadi bunyi
sesudah kembali dari menu dan hilangnya patah-patah
belum terbukti di Galaxy A06, menunggu vonis Bos;
bukti deterministiknya gerbang DEX di atas.

Versi uji 1.0.20 (25 Desember 2026, perbaikan dari
uji Bos): Bos melaporkan lagu mati sesudah keluar
menu Equalizer/Crossover/Preset, sedangkan status
tetap membacakan sedang diputar. Akarnya bukan
koefisien, volume, atau DSP: penyusun membuat tiap
layar Activity sendiri dan onDestroy semua layar
memanggil berhentiLagu, jadi menutup menu membunuh
lagu Beranda, sedangkan status dan label badan tidak
disentuh runtime sehingga tetap Lagu diputar dan
Berhenti. Kini berhentiLagu di onDestroy hanya dari
layar utama Beranda, layar menu hanya tutupSemua.
Tiap layar mendapat onResume yang menyegarkan
konteks RuntimeFrasa lewat pasangKonteks dan konteks
PustakaBerkas ke layar yang di depan, supaya konteks
tidak menunjuk Activity menu yang sudah finish dan
pemeriksaan isFinishing di tungguJeda tidak membunuh
utas audio. Diperbaiki berpasangan penyusun umum5
dan cermin susun_gabungan kedua repo; cermin satu
Activity mendapat onResume setara dan komentar
penanda akar. Gerbang periksa_apk kedua repo kini
menolak onDestroy layar bukan peluncur yang
memanggil berhentiLagu, mewajibkan berhentiLagu di
onDestroy peluncur bila runtime audio ada, dan
mewajibkan onResume pasangKonteks tiap Activity;
terbukti menolak APK v1.0.19 lama. Audit DEX akhir:
berhentiLagu hanya di onDestroy LayarBeranda,
onResume pasangKonteks di keenam layar. Bootstrap
gen1 sama gen2 byte-identik. Badan terpisah pemilih,
pemutar, dan equalizer/crossover tidak diubah.
Aturan bahasa 0.9 tidak berubah, label tepat sekali,
satu tombol Putar/Berhenti utuh. Kunci uji tetap
RSA 2048 bit di luar repo, bukan kunci bersama PLA,
tidak masuk PLA Store. Bukti ketuk emulator urutan
baru, Putar lalu buka dan kembali tiap menu selagi
berbunyi, menyusul; bunyi sesudah keluar menu belum
terbukti di Galaxy A06, menunggu vonis Bos.

Versi uji 1.0.19 (25 Desember 2026, perbaikan akar
terbukti emulator dari uji Bos): akar crash Pilih lagu
sejak v1.0.13 bukan intent dan bukan diagnostik.
buatDecoder mengembalikan MediaCodec tetapi emisi
kembalinya memakai return kategori 1 (0x0F) di dua
titik, seharusnya return-object (0x11), jadi ART
menolak seluruh kelas RuntimeFrasa dengan VerifyError
saat pertama disentuh: Pilih lagu, Nada contoh, dan
onPause semuanya keluar sebelum pemilih sempat jalan.
v1.0.12 bisa memilih karena decoder lunak itu belum
ada. Diperbaiki berpasangan di penyusun umum5
(jnKembali 0 1) dan cermin susun_gabungan
(kembali objek) kedua repo. Audit seluruh DEX juga
menemukan akses private lintas kelas yang pasti
IllegalAccessError: konteks dan umumkan dari layar
penerima hasil, jalankanAudio, keadaanAudio, dan
mintaBerhenti dari RfUtasAudio; kelimanya kini public
static di penyusun dan cermin. Kembali jatuh-tembus
fungsi hasil byte di cermin juga diperbaiki menjadi
return-object sama penyusun, 137 titik kelas cacat
yang sama di DEX penyusun. Gerbang periksa_apk kedua
repo kini menolak return berkategori salah terhadap
proto dan akses anggota private lintas kelas, dan
terbukti menolak APK v1.0.18 lama. Badan terpisah
pemilih, pemutar, dan equalizer/crossover tidak
diubah. Aturan bahasa 0.9 tidak berubah, label tepat
sekali, satu tombol Putar/Berhenti utuh. Kunci uji
tetap RSA 2048 bit di luar repo, bukan kunci bersama
PLA, tidak masuk PLA Store. Bukti ketuk emulator resmi
Android 14 x86_64 pada APK akhir persis ini: pasang
dan buka Beranda, Pilih lagu membuka pemilih berkas
tanpa FATAL, lagu contoh dipilih dan kembali ke
Beranda, Putar mengubah tombol yang sama menjadi
Berhenti dengan status Lagu diputar dan utas
MediaCodec hidup, Berhenti mengembalikan Putar,
Nada contoh berstatus Nada contoh diputar, dan
menu Equalizer, Crossover, Preset, Pengaturan,
Bantuan semuanya terbuka dan kembali, pid tetap
sama, logcat tanpa FATAL EXCEPTION, VerifyError,
IllegalAccessError, atau NoSuchMethod/FieldError.
Emulator tanpa audio jadi bunyi tidak didengar di
sini; belum terbukti di Galaxy A06, menunggu vonis
Bos.


Versi uji 1.0.18 (25 Desember 2026, perbaikan regresi
dari uji Bos): v1.0.12 bisa memilih lagu lalu crash
saat Putar; sejak v1.0.13 memilih lagu justru crash
dan nada contoh juga langsung keluar. Audit banding
persis menemukan satu-satunya perubahan jalur pemilih
v1.0.12 ke v1.0.13 adalah diagnostik baru
(pasangPenangkapCrash dan umumkanCatatanCrash di
pilihLagu, tandaiTahap/catatCrash di utas audio dan
buatTrek, handler global yang memanggil catatCrash
lalu killProcess), sedangkan intent dan DSP sama.
v1.0.14 sampai v1.0.17 menambah tandaiTahap,
catatCrash, cadangan GET_CONTENT, dan addFlags di
jalur pemilih. Kini perilaku pemilih kembali persis
v1.0.12: satu intent OPEN_DOCUMENT tanpa addFlags,
tanpa cadangan, umumkan Pilih berkas lagu. Semua
panggilan diagnostik dicabut dari jalur pilih lagu,
hasil pilihan, Putar, nada contoh, utas audio,
buatTrek, dan pembaca berkas; handler global tidak
lagi dipasang, tidak memanggil catatCrash, dan tidak
ada killProcess. Perkerasan Putar v1.0.13 yang tidak
menyentuh pemilih dijaga: decoder perangkat lunak
lebih dulu, jepit laju/saluran/penyangga, keadaan
AudioTrack, format keluaran, keadaan menutup.
Catch-all di Pilih lagu, Nada contoh, Putar, dan
utas audio mengumumkan nama galat persisnya tanpa
aplikasi keluar. Konteks hasil pilihan dipasang
sungguhan dari layar penerima hasil dan tidak
ditimpa salinan lama; lagu disimpan dulu baru
diumumkan. Badan aplikasi terpisah per bagian di
nusantara/bagian (kepala-beranda, layar dan fungsi
equalizer/crossover, pengaturan-utama, pemilih-lagu,
pemutar) digabung ci/bangun.py urut nama berkas;
gabungannya persis badan lama. Penyusun belum
mendukung impor antar berkas, jadi pemisahan
penyusun masih modul runtime terpisah jelas di dalam
penyusun-umum5 dan cerminnya, bukan berkas penyusun
terpisah. Aturan bahasa 0.9 tidak berubah, label
tepat sekali, satu tombol Putar/Berhenti utuh.
Kunci uji tetap RSA 2048 bit di luar repo, bukan
kunci bersama PLA, tidak masuk PLA Store. Belum
terbukti di Galaxy A06 dan emulator, menunggu uji
Bos.

Versi uji 1.0.17 (25 Desember 2026, perbaikan hasil
pemilih dari uji Bos): v1.0.14 dan v1.0.15 masih error
ketika memilih lagu. Audit DEX menemukan hasil pilihan
bisa gagal diam-diam: konteks tidak disegarkan dari
layar penerima hasil, galat hasil ditelan tanpa
pengumuman, catatan crash palsu dari cadangan pemilih
diumumkan pada ketukan berikutnya, dan penanda tahap
ditulis selesai sebelum lagu tersimpan. Kini konteks
dipasang dari layar penerima, galat hasil diumumkan
dengan nama galat persisnya, catatan palsu dihapus,
tahap selesai hanya sesudah lagu tersimpan atau
pilihan dibatalkan. Intent pemilih bentuk terbukti
v1.0.12 tanpa addFlags, izin menetap hanya bila HP
memberikannya, perkerasan Putar utuh. Kunci uji tetap
RSA 2048 bit di luar repo, bukan kunci bersama PLA,
tidak masuk PLA Store. Belum terbukti di Galaxy A06,
menunggu uji Bos.

Versi uji 1.0.15 (25 Desember 2026): intent pemilih
dikembalikan ke bentuk v1.0.12 tanpa addFlags, izin
menetap dimasker dari flag hasil, galat pemilih dan
hasil diumumkan dengan nama galat persisnya. Masih
error memilih lagu di HP Bos, digantikan v1.0.17.

Versi uji 1.0.14 (24 Desember 2026, perbaikan pemilih
berkas dari uji Bos): pemilih berkas v1.0.13 crash saat
diketuk. Seluruh jalur pilih lagu kini dalam penangkap
galat, penanda tahap memilih lagu dicatat sebelum
pemilih dibuka, izin baca berkas diminta pada intent,
dan bila pemilih dokumen ditolak HP ada cadangan
pemilih isi audio yang kegagalannya diumumkan terang
tanpa aplikasi keluar. Hasil pilihan ditangkap galatnya
dan izin menetap hanya diambil bila HP memberikannya.
Perkerasan Putar v1.0.13 tetap utuh. Kunci uji tetap
RSA 2048 bit di luar repo, bukan kunci bersama PLA,
tidak masuk PLA Store. Belum terbukti pemilih, Putar,
dan TalkBack di Galaxy A06, menunggu uji Bos.

Versi uji 1.0.13 (24 Desember 2026, perbaikan crash
Putar dari uji Bos): jalur Putar diperkeras di penyusun
Nusantara dan cermin berpasangan. Kegagalan apa pun di
utas UI maupun utas audio kini ditangkap, dicatat, dan
diumumkan terang tanpa aplikasi keluar; penanda tahap
terakhir dan catatan crash tersimpan di berkas internal
dan diumumkan sekali pada pembukaan berikutnya supaya
titik berhenti berikutnya terbukti, bukan ditebak.
Laju contoh, saluran, dan ukuran penyangga dijepit ke
rentang aman, keadaan AudioTrack wajib terinisialisasi
sebelum berbunyi, perubahan format keluaran dibaca,
dan decoder perangkat lunak Android dipilih lebih dulu
bila tersedia untuk lagu itu sebelum cadangan decoder
perangkat. Label satu tombol Putar/Berhenti kini jujur:
berubah hanya bila putaran benar-benar mulai atau
berhenti. Kunci uji tetap RSA 2048 bit di luar repo,
bukan kunci bersama PLA, tidak masuk PLA Store.
Penyusun sama persis dengan Nusantara v0.8.17.

Versi uji 1.0.12 (23 Desember 2026, perbaikan mendesak
uji Bos): Beranda kini satu tombol Putar yang berubah
menjadi Berhenti saat lagu berbunyi, tombol Jeda, Lanjut,
dan Berhenti terpisah dihapus. Bahasa Nusantara mendapat
tombol nilai terikat (tombol "Putar" nilai labelPutar)
di penyusun dan cermin berpasangan, label diperbarui
sesudah penangan dan terbaca tepat sekali. Crash saat
Putar: bacaPengaturanEq yang dulu jalan di utas UI
tanpa penangkap dipindah ke utas audio di bawah
catch-all jalankanAudio, konteks diambil di awal
Putar, jadi kegagalan pertama tidak membunuh proses. Kunci uji
tetap RSA 2048 bit di luar repo, bukan kunci bersama
PLA, tidak masuk PLA Store.

Versi uji 1.0.11 (23 Desember 2026, perbaikan mendesak
sekelas Nusantara v0.8.14): emisi ikon memanggil
BitmapDrawable(Context,Bitmap) yang tidak ada di Android
dan crash NoSuchMethodError saat layar berikon dibuka;
diperbaiki menjadi BitmapDrawable(Resources,Bitmap) di
penyusun Nusantara dan cermin berpasangan, sekalian
TextView.getText menjadi CharSequence. Gerbang periksa
APK menolak rujukan yang tidak ada di Android itu.
Penyusun sama persis dengan Nusantara v0.8.13. Kunci uji
tetap RSA 2048 bit di luar repo, bukan kunci bersama
PLA, tidak masuk PLA Store.

Versi uji 1.0.10 (23 Desember 2026, penerapan Rabu):
perbaikan crash saat dibuka yang terbukti di emulator
Android resmi: emisi View.setPaneTitle dihapus karena
metode itu tidak ada di Android (NoSuchMethodError di
onCreate), judul heading tetap tepat sekali. Isi lain
sama dengan 1.0.9 di bawah.
layar panjang kini bisa digulir sampai unsur terakhir
karena susunan tegak setiap layar dibungkus ScrollView
satu anak dengan judul heading tepat sekali dan
urutan fokus tidak berubah. Label tidak dobel: label
klik butir preset menjadi Pilih judul sedangkan butir
buka layar tetap Buka judul, label geser karakter dan
volume terlihat mata di atas SeekBar tetapi tidak
terbaca dobel oleh TalkBack, dan pengumuman preset
terdengar tepat sekali dari status tanpa Toast ulang.
Gerbang soft-fail verifikator ART dan dexdump resmi
tetap wajib lulus di CI, tahap1, DEX tersimpan, tahap2,
dan periksa APK. Penyusun pohon ini sama persis dengan
penyusun Nusantara v0.8.12. Rumus versi CI digeser
1.0.(run-8) berkode 10005+run supaya run 18 berikutnya
menerbitkan 1.0.10 kode 10023, di atas 1.0.9 kode
10022 yang crash saat dibuka dan tidak dikirim ke Bos.
Kunci uji tetap RSA 2048 bit di luar repo untuk APK
yang dikirim ke Bos, bukan kunci bersama PLA, tidak
masuk PLA Store. Belum terbukti terpasang, terbuka,
berbunyi, dan terbaca rapi dengan TalkBack di HP
Galaxy A06, jadi belum disebut 100 persen.

PLA Equalizer ditulis ulang dengan Bahasa Nusantara, susunan
mengikuti Manager, mesin suara buatan sendiri. Volume satu per
saluran kanan dan kiri, pita 31 hertz sampai 16 kilohertz hanya
karakter, volume per jalur hanya crossover rendah, tengah, dan
tinggi. Pemutar musik sendiri dan nada contoh di dalam aplikasi,
ditambah suara semua aplikasi semaksimal yang Android izinkan.

Perbaikan tanda tangan: nilai blok tanda tangan v2 kini
memakai bungkus urutan berpanjang penanda berpanjang sesuai
spesifikasi resmi Android, sehingga APK diterima pemasang
Android. Pemeriksa APK diperketat dan menolak bentuk lama.

Perbaikan berikutnya dari pohon lokal v1.0.6 uji yang sudah
dikirim ke Bos (66.173 byte): entri tersimpan APK kini sejajar
4 byte, kunci uji RSA 2048 bit tetap, dan perintah buka layar
tidak lagi memanggil dirinya sendiri. Pemeriksa APK menolak
kunci di bawah 2048 bit, entri tidak sejajar, dan pola rekursi
itu. Rumus versi CI digeser supaya run berikutnya menerbitkan
v1.0.7 berkode 10020 dan tidak mengulang v1.0.4 sampai v1.0.6
yang dibangun lokal berkode 10017 sampai 10019.

Perbaikan invoke runtime suara (22 Desember 2026, lokal):
jumlah register invoke cermin kini menghitung kata register
argumen lebar, move-result lebar tidak lagi dobel, rfPasang
membongkar kode register dengan sisaBagi sehingga outs_size
tidak nol, delegate dialog dan rujukan SeekBar hanya lahir
bila geser dipakai, dan bukanBit memakai opcode not-int
124. Bangun ulang dua tahap menghasilkan APK sama persis
v1.0.6 uji terkirim (66.173 byte); cermin pohon asal gagal
audit invoke Math.tan, cermin sesudah perbaikan lulus.

Perbaikan verifikator DEX (22 Desember 2026, lokal): shorty
proto larik kini L bukan kurung siku, daerah try dipecah tak
tumpang tindih, metode privat tidak lagi di daftar virtual
dan run utas audio publik maya, register id/dialogKini dan
penghitung putarBerkas dimuat ulang/reset di titik gabung,
neg-float dan konversi float/double runtime suara memakai
opcode yang benar, jalankanAudio registernya cukup untuk
pengumuman v9, dan gerbang dexdump resmi tanpa -j wajib
lulus di tahap1, DEX tersimpan, tahap2, dan periksa APK.
Tambalan soft-fail verifikator ART: register tangkap
kesalahan tidak lagi campur tipe sesudah try, throw
hanya Kesalahan, medan Kesalahan dibaca sesudah
check-cast, konversi float dan long memakai register
bertipe benar, jalankanAudio registernya sepuluh
supaya pengumuman v9 di dalam metode, penghitung
berkala putarBerkas pindah ke register yang tidak
ditindih register lebar antrean, dan pengumuman
kamera memakai register yang sudah mati. Penyusun
pohon ini sama persis dengan penyusun Nusantara
v0.8.10.

Penerapan Rabu 23 Desember 2026: penyusun, cermin, dan
pembangkit sumber daya disinkronkan utuh dari pohon
gabungan Nusantara terbaru (bootstrap gen1 sama gen2
terbukti), menggantikan salinan penyusun lama pohon
ini, supaya sumber tidak mundur dari ZIP v1.0.7 yang
disiapkan lokal tetapi tautan unduhnya ditahan dan
belum terkirim ke Bos. Rumus versi CI digeser lagi
1.0.(run-9) berkode 10004+run supaya run Rabu
menerbitkan v1.0.8 kode 10021, di atas perbaikan
mendesak v1.0.7 kode 10020 yang disiapkan lokal
tetapi ditahan dan belum terkirim, bukan
menerbitkan ulang versi dan kode sama dengan isi
berbeda. Gerbang dexdump resmi tanpa -j wajib lulus
di CI, tahap1, DEX tersimpan, tahap2, dan periksa
APK; langkah CI memeriksa dexdump runner lebih dulu
dan berhenti terang bila tidak ada. APK untuk Bos
dibangun lokal kunci uji tetap RSA 2048 bit dan
dikirim terpisah dari ZIP sumber; APK CI jangan
dikirim. Belum terbukti terpasang, terbuka, berbunyi,
dan terbaca rapi dengan TalkBack di HP Galaxy A06.

Perbaikan pemilih berkas kedua, 25 Desember 2026: Bos
melaporkan v1.0.14 masih error ketika memilih lagu.
Intent pemilih dikembalikan ke bentuk terbukti v1.0.12
(OPEN_DOCUMENT dan cadangan GET_CONTENT tanpa addFlags
izin URI pada intent permintaan; flag izin hanya dibaca
dari intent hasil). Izin persisten hanya diambil dengan
flag baca yang benar-benar diberikan dan ditawarkan
persisten. Kegagalan membuka pemilih dan kegagalan hasil
pilihan kini dicatat dan diumumkan dengan nama galat
persisnya, tidak diam dan tidak keluar aplikasi.
Penyusun dan cermin berpasangan di kedua repo.
Equalizer v1.0.15 uji menunggu uji Bos di Galaxy A06;
belum disebut terbukti sebelum vonis Bos.
