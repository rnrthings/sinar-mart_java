import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import model.Barang;
import model.Pembayaran;
import model.Struk;
import model.Transaksi;
import model.Tunai;
import service.LayananServer;
import service.NomorTransaksi;
import service.PenyimpananLokal;
import sinkronasi.AntreanKirim;

/**
 * Uji otomatis (unit test) tanpa pustaka tambahan.
 * Jalankan: java -cp "build/test-kelas;build/classes;dist/lib/*" UjiOtomatis
 */
public class UjiOtomatis {

    private static int lulus = 0;
    private static int gagal = 0;

    private static void cek(String nama, boolean kondisi) {

        if (kondisi) {
            lulus++;
            System.out.println("[LULUS] " + nama);
        } else {
            gagal++;
            System.out.println("[GAGAL] " + nama);
        }
    }

    private static List<Barang> barangContoh() {

        List<Barang> daftar = new ArrayList<>();

        daftar.add(new Barang("B001", "Beras 5 kg", "Sembako",
                "karung", 60000, 68000, 40, 5));
        daftar.add(new Barang("B002", "Minyak 1 L", "Sembako",
                "botol", 15000, 18000, 50, 6));
        daftar.add(new Barang("B003", "Teh Botol", "Minuman",
                "botol", 4000, 5000, 60, 6));
        daftar.add(new Barang("B004", "Air Mineral", "Minuman",
                "botol", 3000, 4000, 24, 6));
        daftar.add(new Barang("B005", "Gula 1 kg", "Sembako",
                "kg", 14000, 16000, 30, 5));
        daftar.add(new Barang("B006", "Mie Instan", "Makanan",
                "bungkus", 2800, 3500, 80, 10));
        daftar.add(new Barang("B007", "Sabun Mandi", "Perawatan",
                "pcs", 3800, 4500, 25, 5));
        daftar.add(new Barang("B008", "Sampo Sachet", "Perawatan",
                "sachet", 900, 1500, 100, 20));

        return daftar;
    }

    private static Barang barang(String kode) {

        for (Barang b : barangContoh()) {
            if (b.getKode().equals(kode)) {
                return b;
            }
        }

        throw new IllegalArgumentException("Barang " + kode + " tidak ada");
    }

    private static Transaksi transaksiBukti1() {

        Transaksi trx = new Transaksi(
            "TRX-20261205-0007", "Rina");

        trx.tambahBarang(barang("B001"), 1); // 68.000
        trx.tambahBarang(barang("B002"), 2); // 36.000
        trx.tambahBarang(barang("B003"), 3); // 15.000

        return trx;
    }

    public static void main(String[] args) throws Exception {

        Path folder = Files.createTempDirectory("sinarmart-uji");

        // 1. Perhitungan Bukti 1
        Transaksi bukti1 = transaksiBukti1();

        cek("Subtotal Bukti 1 = 119.000",
            bukti1.hitungSubtotal() == 119000.0);

        cek("Diskon 5% Bukti 1 = 5.950",
            bukti1.hitungDiskon() == 5950.0);

        cek("Total Bukti 1 = 113.050",
            bukti1.hitungTotal() == 113050.0);

        Pembayaran tunai = new Tunai(bukti1.hitungTotal(), 120000);

        cek("Kembalian Bukti 1 = 6.950",
            tunai.hitungKembalian() == 6950.0);

        // 2. Diskon tidak berlaku tepat Rp100.000
        Transaksi tepat = new Transaksi("TRX-20261205-0008", "Rina");

        Barang beras = barang("B001"); // 68.000
        Barang gula = barang("B005");  // 16.000

        Barang beras2 = new Barang("B001", beras.getNama(),
                beras.getKategori(), beras.getSatuan(),
                beras.getHargaBeli(), 50000, 10, 5);
        Barang gula2 = new Barang("B005", gula.getNama(),
                gula.getKategori(), gula.getSatuan(),
                gula.getHargaBeli(), 50000, 10, 5);

        tepat.tambahBarang(beras2, 1);
        tepat.tambahBarang(gula2, 1);

        cek("Belanja tepat Rp100.000 tidak mendapat diskon",
            tepat.hitungSubtotal() == 100000.0
            && tepat.hitungDiskon() == 0
            && tepat.hitungTotal() == 100000.0);

        // 3. Belanja Rp150.000 diskon 7.500
        Transaksi besar = new Transaksi("TRX-20261205-0009", "Rina");

        Barang seratus = new Barang("B001", "Uji 1", "Sembako", "pcs",
                100000, 150000, 10, 1);

        besar.tambahBarang(seratus, 1);

        cek("Belanja Rp150.000 diskon 7.500",
            besar.hitungDiskon() == 7500.0
            && besar.hitungTotal() == 142500.0);

        // 4. Stok tidak cukup ditolak
        Transaksi stok = new Transaksi("TRX-20261205-0010", "Rina");
        boolean ditolak = false;

        try {
            stok.tambahBarang(barang("B004"), 999);
        } catch (IllegalArgumentException e) {
            ditolak = true;
        }

        cek("Stok tidak cukup ditolak", ditolak);

        // 5. Nominal tunai kurang ditolak
        Pembayaran kurang = new Tunai(113050, 100000);

        cek("Nominal tunai kurang ditolak",
            !kurang.prosesPembayaran()
            && kurang.hitungKembalian() == 0);

        // 6. Nomor transaksi berurutan
        PenyimpananLokal penyimpanan = new PenyimpananLokal(folder);

        Transaksi trx1 = transaksiBukti1();
        String nomor1 = NomorTransaksi.berikutnya(
            penyimpanan, LocalDate.of(2026, 12, 5));

        Transaksi trx1Tersimpan = new Transaksi(nomor1, "Rina");
        trx1Tersimpan.tambahBarang(barang("B001"), 1);
        trx1Tersimpan.lunasi();

        PenyimpananLokal simpan = new PenyimpananLokal(folder);
        simpan.simpanTransaksi(trx1Tersimpan,
            new Tunai(trx1Tersimpan.hitungTotal(), 100000),
            1, Transaksi.KIRIM_MENUNGGU);

        String nomor2 = NomorTransaksi.berikutnya(
            new PenyimpananLokal(folder), LocalDate.of(2026, 12, 5));

        // Nomor awal bisa berasal dari database, jadi yang diuji:
        // format benar dan nomor berikutnya naik satu (berurutan).
        cek("Nomor transaksi berurutan TRX-yyyymmdd-nnnn",
            nomor1.matches("TRX-20261205-\\d{4}")
            && nomor2.matches("TRX-20261205-\\d{4}")
            && NomorTransaksi.bacaUrut(nomor2)
                == NomorTransaksi.bacaUrut(nomor1) + 1);

        // 7. Kunci unik stabil dan berbeda antar transaksi
        String kunci = trx1.getKunciUnik();

        cek("Kunci unik tidak berubah",
            kunci.equals(trx1.getKunciUnik())
            && !kunci.equals(trx1Tersimpan.getKunciUnik())
            && kunci.length() == 36);

        // 8. Transaksi lunas tidak dapat diubah
        boolean ubahDitolak = false;
        boolean hapusDitolak = false;

        try {
            trx1Tersimpan.tambahBarang(barang("B002"), 1);
        } catch (IllegalStateException | IllegalArgumentException e) {
            ubahDitolak = true;
        }

        try {
            trx1Tersimpan.hapusBarang("B001");
        } catch (IllegalStateException | IllegalArgumentException e) {
            hapusDitolak = true;
        }

        cek("Transaksi lunas tidak dapat diubah/dihapus",
            ubahDitolak && hapusDitolak);

        // 9. Server mengabaikan kunci yang sudah diterima
        LayananServer server = new LayananServer(folder);

        LayananServer.HasilKirim pertama =
            server.kirimTransaksi("kunci-uji-1", "TRX-20261205-0001");

        LayananServer.HasilKirim kedua =
            server.kirimTransaksi("kunci-uji-1", "TRX-20261205-0001");

        cek("Server mengabaikan kiriman dengan kunci sama",
            pertama == LayananServer.HasilKirim.DITERIMA
            && kedua == LayananServer.HasilKirim.DUPLIKAT
            && server.getJumlahDataServer() == 1);

        // 10. Respons hilang lalu kirim ulang tidak menggandakan
        server.simulasiResponsHilangBerikutnya();

        LayananServer.HasilKirim hilang =
            server.kirimTransaksi("kunci-uji-2", "TRX-20261205-0002");

        LayananServer.HasilKirim ulang =
            server.kirimTransaksi("kunci-uji-2", "TRX-20261205-0002");

        cek("Respons hilang + kirim ulang tetap satu transaksi",
            hilang == LayananServer.HasilKirim.RESPONS_HILANG
            && ulang == LayananServer.HasilKirim.DUPLIKAT
            && server.getJumlahDataServer() == 2);

        // 11. Antrean offline lalu terkirim saat online
        Path folderAntrean = Files.createTempDirectory("sinarmart-antrean");

        LayananServer server2 = new LayananServer(folderAntrean);
        AntreanKirim antrean = new AntreanKirim(folderAntrean);

        server2.matikanServer();
        antrean.tambahAntrean("kunci-antrean-1", "TRX-20261205-0003");

        int saatOffline = antrean.kirimSemua(server2);

        server2.nyalakanServer();
        int saatOnline = antrean.kirimSemua(server2);

        // kirim ulang (misalnya tombol ditekan dua kali)
        int kirimUlang = antrean.kirimSemua(server2);

        cek("Antrean offline menunggu, lalu terkirim sekali",
            saatOffline == 0
            && saatOnline == 1
            && kirimUlang == 0
            && antrean.getJumlahAntrean() == 0
            && server2.getJumlahDataServer() == 1);

        // 12. Struk berisi angka sesuai Bukti 1
        Transaksi buktiStruk = transaksiBukti1();
        buktiStruk.lunasi();

        String isiStruk = new Struk(buktiStruk,
            new Tunai(buktiStruk.hitungTotal(), 120000)).buatStruk();

        cek("Struk memuat total dan kembalian yang benar",
            isiStruk.contains("113.050")
            && isiStruk.contains("6.950")
            && isiStruk.contains("TOKO SINAR MART")
            && isiStruk.contains("Terima kasih, selamat belanja"));

        // 13. Stok berkurang setelah transaksi lunas
        Barang air = barang("B004");
        int stokAwal = air.getStok();

        Transaksi beli = new Transaksi("TRX-20261205-0011", "Rina");
        beli.tambahBarang(air, 2);
        beli.lunasi();

        cek("Stok berkurang setelah transaksi lunas",
            air.getStok() == stokAwal - 2);

        // Ringkasan
        System.out.println();
        System.out.println("================================");
        System.out.println("LULUS: " + lulus + "   GAGAL: " + gagal);
        System.out.println("================================");

        if (gagal > 0) {
            System.exit(1);
        }
    }
}
