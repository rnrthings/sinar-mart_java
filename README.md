# SinarMart

Aplikasi kasir (POS) toko Sinar Mart. Dibuat dengan Java Swing dan database MariaDB/MySQL `db_sinar_mart`.

## Fitur

- Login pengguna: `pemilik`, `rina`, `admin_gudang` (password `uji12345`).
- Form kasir: cari barang, tambah ke keranjang, ubah jumlah, batalkan item (dengan konfirmasi).
- Pembayaran tunai: hitung subtotal, diskon 5% di atas Rp100.000, total, dan kembalian.
- Struk transaksi.
- Stok barang berkurang setelah transaksi lunas.
- Simpan lokal, kirim ke server, dan antrean bila server mati.
- Kunci unik mencegah transaksi ganda saat kirim ulang.

## Struktur folder

```
src/        kode program
  form/     tampilan Swing
  model/    aturan hitung (Transaksi, Barang, Pembayaran, Struk)
  service/  logika bisnis dan database
  sinkronasi/ antrean kirim
  util/     bantuan JSON
  koneksi/  koneksi database
test/       uji otomatis dan bukti uji
sql/        skrip data uji
data/       berkas penyimpanan lokal
dist/       hasil build (SinarMart.jar dan folder lib)
```

## Syarat

- JDK 21 atau lebih baru.
- Database `db_sinar_mart` dengan data uji dari `sql/`.
- Pustaka di `dist/lib`: `jbcrypt-0.4.jar`, `mariadb-java-client-4.0.0.jar`, `mysql-connector-j-26.7.0.jar`.

## Menjalankan

Dari NetBeans: buka proyek, lalu Run.

Dari terminal:

```
java -cp "dist/SinarMart.jar;dist/lib/*" sinarmart.Main
```

## Membangun jar

```
JDK="/c/Program Files/Java/jdk-21/bin"
JARS="dist/lib/jbcrypt-0.4.jar;dist/lib/mariadb-java-client-4.0.0.jar;dist/lib/mysql-connector-j-26.7.0.jar"

"$JDK/javac.exe" -encoding UTF-8 -cp "$JARS" -d build/classes $(find src -name '*.java')
printf 'Main-Class: sinarmart.Main\n\n' > build/mf.txt
"$JDK/jar.exe" cfm dist/SinarMart.jar build/mf.txt -C build/classes .
```

## Uji otomatis

Kompilasi `src` lebih dulu dengan JDK yang sama seperti di atas, lalu kompilasi uji.

```
JDK="/c/Program Files/Java/jdk-21/bin"
JARS="dist/lib/jbcrypt-0.4.jar;dist/lib/mariadb-java-client-4.0.0.jar;dist/lib/mysql-connector-j-26.7.0.jar"

"$JDK/javac.exe" -encoding UTF-8 -cp "build/classes;$JARS" -d build/test-kelas test/*.java
"$JDK/java.exe" -Djava.awt.headless=true -cp "build/test-kelas;build/classes;$JARS" UjiOtomatis
```

Hasil terakhir: `LULUS: 16 GAGAL: 0`.

Bila muncul pesan `class file has wrong version`, artinya `build/classes` dibuat oleh JDK yang lebih baru. Jalankan ulang perintah kompilasi `src` dengan JDK yang dipakai untuk uji.

Contoh lain:

- `ContohResponsHilang` — memperagakan respons hilang lalu kirim ulang tetap satu transaksi.
- `UjiSkenario` — uji 15 skenario.

Berkas hasil uji ada di `test/`:

- `HASIL_UJI_OTOMATIS.md` — tabel uji otomatis.
- `KESIMPULAN_LKPD.md` — kesimpulan.
- `bukti/uji_otomatis.png` — tangkapan layar hasil uji.

## Catatan

- Pengurangan stok dijalankan di `service.TransaksiService.simpanTransaksi`.
- Jalankan `sql/perubahan_p1.sql` untuk menambah kolom `transaksi.nomor_referensi` dan tabel `permintaan_harga`.
- Jangan ubah `src/koneksi/Koneksi.java` bila tidak perlu.
