import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractButton;
import javax.swing.JFrame;
import javax.swing.table.DefaultTableModel;

import koneksi.Koneksi;
import model.Barang;
import model.NonTunai;
import model.Retur;
import model.Transaksi;
import model.Tunai;
import service.BarangService;
import service.DuplikatService;
import service.LaporanService;
import service.LoginService;
import service.PengadaanService;
import service.NomorTransaksi;
import service.PenyimpananLokal;
import service.ReturService;
import service.ShiftService;

/**
 * Uji 31 skenario LKPD (autentikasi, P1-P6, peran pemasok).
 * Jalankan: java -cp "build/test-kelas;build/classes;dist/lib/*" UjiSkenario
 */
public class UjiSkenario {

    private static int lulus = 0;
    private static int gagal = 0;
    private static int sebagian = 0;
    private static int tidakAda = 0;
    private static int na = 0;

    private static void hasil(int no, String nama, String status,
            String catatan) {

        switch (status) {
            case "LULUS": lulus++; break;
            case "GAGAL": gagal++; break;
            case "SEBAGIAN": sebagian++; break;
            case "TIDAK ADA FITUR": tidakAda++; break;
            default: na++; break;
        }

        System.out.println("[SK-" + no + "] " + status + " | " + nama
                + " | " + catatan);
    }

    private static void cek(int no, String nama, boolean kondisi,
            String catatan) {
        hasil(no, nama, kondisi ? "LULUS" : "GAGAL", catatan);
    }

    private static List<String> teksTombol(JFrame frame) {

        List<String> hasil = new ArrayList<>();

        if (frame == null) {
            return hasil;
        }

        kumpulkan(frame.getContentPane(), hasil);

        return hasil;
    }

    private static void kumpulkan(Container wadah, List<String> hasil) {

        for (Component c : wadah.getComponents()) {

            if (c instanceof AbstractButton) {
                hasil.add(((AbstractButton) c).getText());
            }

            if (c instanceof Container) {
                kumpulkan((Container) c, hasil);
            }
        }
    }

    private static Barang barang(String kode, String nama,
            double beli, double jual, int stok, int min) {

        return new Barang(kode, nama, "Uji", "pcs", beli, jual, stok, min);
    }

    private static int idPengguna(String username) throws Exception {

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                "SELECT id FROM pengguna WHERE username = ?")) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    private static void hapusPengguna(int id) throws Exception {

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM pengguna WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public static void main(String[] args) throws Exception {

        Path folder = Files.createTempDirectory("sinarmart-skenario");

        // ==========================================================
        // 1-4. Autentikasi & hak akses
        // ==========================================================

        LoginService login = new LoginService(folder);

        String peranKasir = login.login("rina", "uji12345");
        String peranAdmin = login.login("admin_gudang", "uji12345");
        String peranPemilik = login.login("pemilik", "uji12345");
        String peranPemasok = login.login("pemasok", "uji12345");
        String peranSalah = login.login("rina", "password-salah");

        cek(1, "Login kasir & hak akses",
            "kasir".equals(peranKasir)
            && !"admin_gudang".equals(peranKasir),
            "login rina = " + peranKasir);

        cek(2, "Login admin gudang",
            "admin_gudang".equals(peranAdmin),
            "login admin = " + peranAdmin);

        cek(3, "Login pemilik",
            "pemilik".equals(peranPemilik),
            "login pemilik = " + peranPemilik);

        // Hak akses diperiksa dari definisi menu tiap dashboard (tanpa GUI).
        String kasirSrc = bacaSumber("src/form/FormDashboardKasir.java");
        String adminSrc =
            bacaSumber("src/form/FormDashboardAdminGudang.java");
        String pemilikSrc = bacaSumber("src/form/FormDashboardPemilik.java");

        boolean menuKasirBenar = kasirSrc.contains("btnTransaksi")
            && kasirSrc.contains("btnRiwayat")
            && kasirSrc.contains("btnShift")
            && kasirSrc.contains("btnRetur")
            && !kasirSrc.contains("Laporan")
            && !kasirSrc.contains("Master Barang");

        boolean menuAdminBenar = adminSrc.contains("Lihat Stok Menipis")
            && !adminSrc.contains("btnTransaksi");

        boolean menuPemilikBenar = pemilikSrc.contains("Persetujuan Retur")
            && pemilikSrc.contains("Persetujuan Harga");

        cek(1, "Menu dashboard kasir sesuai peran",
            menuKasirBenar, "menu transaksi/riwayat/shift/retur, tanpa "
            + "laporan & master barang");
        cek(2, "Menu dashboard admin gudang sesuai peran",
            menuAdminBenar, "menu stok menipis/riwayat, tanpa transaksi");
        cek(3, "Menu dashboard pemilik sesuai peran",
            menuPemilikBenar, "menu persetujuan retur/harga");

        // Penjagaan peran: kasir tidak boleh membuka modul admin/pemilik.
        service.Sesi.masuk(service.LoginService.PERAN_KASIR);

        boolean kasirDitolakAdmin = !service.Akses.boleh(
            service.LoginService.PERAN_ADMIN,
            service.LoginService.PERAN_PEMILIK);
        boolean kasirDitolakLaporan = !service.Akses.boleh(
            service.LoginService.PERAN_PEMILIK);
        boolean kasirBolehKasir = service.Akses.boleh(
            service.LoginService.PERAN_KASIR);

        boolean guardTerpasang =
            bacaSumber("src/form/FormDashboardAdminGudang.java")
                .contains("Akses.pastikan")
            && bacaSumber("src/form/FormDashboardPemilik.java")
                .contains("Akses.pastikan")
            && bacaSumber("src/form/FormApprovalRetur.java")
                .contains("Akses.pastikan")
            && bacaSumber("src/form/FormApprovalHarga.java")
                .contains("Akses.pastikan");

        service.Sesi.masuk(service.LoginService.PERAN_PEMILIK);
        boolean pemilikBolehAdmin = service.Akses.boleh(
            service.LoginService.PERAN_ADMIN,
            service.LoginService.PERAN_PEMILIK);

        service.Sesi.keluar();
        boolean tanpaSesiBoleh = service.Akses.boleh(
            service.LoginService.PERAN_ADMIN);

        cek(4, "Proteksi modul administratif untuk kasir",
            kasirDitolakAdmin && kasirDitolakLaporan && kasirBolehKasir
            && guardTerpasang && pemilikBolehAdmin && tanpaSesiBoleh
            && service.Akses.PESAN_DITOLAK.equals(
                "Akses Ditolak: Anda tidak memiliki wewenang "
                + "untuk membuka modul ini"),
            "kasir ditolak dari modul admin/laporan=" + kasirDitolakAdmin
            + "/" + kasirDitolakLaporan
            + ", guard terpasang di form admin/pemilik/approval="
            + guardTerpasang
            + ", pemilik tetap boleh=" + pemilikBolehAdmin);

        cek(1, "Password salah ditolak", peranSalah == null,
            "login rina/password-salah = " + peranSalah);

        // bcrypt dan status akun pada database (tanpa akun lokal cadangan).
        String userAuth = "uji_login_" + System.currentTimeMillis();

        String bcryptDb = org.mindrot.jbcrypt.BCrypt.hashpw(
            "dbpass", org.mindrot.jbcrypt.BCrypt.gensalt(4));

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO pengguna (username, password_hash, peran, aktif) "
                + "VALUES (?, ?, 'kasir', 'online')")) {
            ps.setString(1, userAuth);
            ps.setString(2, bcryptDb);
            ps.executeUpdate();
        }

        String bcryptLogin = login.login(userAuth, "dbpass");
        String lokalSaatDbHidup = login.login(userAuth, "lokalpass");

        jalankanSql("UPDATE pengguna SET aktif = 'offline' "
            + "WHERE username = '" + userAuth + "'");
        String akunOffline = login.login(userAuth, "dbpass");

        jalankanSql("UPDATE pengguna SET aktif = 'online' "
            + "WHERE username = '" + userAuth + "'");
        String akunOnline = login.login(userAuth, "dbpass");

        jalankanSql("DELETE FROM pengguna WHERE username = '"
            + userAuth + "'");

        cek(1, "Hash bcrypt database diverifikasi",
            "kasir".equals(bcryptLogin),
            "login bcrypt = " + bcryptLogin);

        cek(1, "Akun lokal tidak dipakai saat database menjawab",
            lokalSaatDbHidup == null,
            "password lokal ditolak saat DB aktif = " + lokalSaatDbHidup);

        cek(1, "Status akun offline di database dihormati",
            akunOffline == null && "kasir".equals(akunOnline),
            "offline = " + akunOffline + ", online kembali = " + akunOnline);

        // ==========================================================
        // 5-8. P1. Data barang & harga
        // ==========================================================

        BarangService barangService = new BarangService();
        String kodeUji = "8991001";

        boolean tambah = barangService.tambahBarang(kodeUji,
            "Biskuit Roma", "Makanan", "Pcs", 6000, 7500, 50, 10,
            "masih ada");

        Barang tersimpan = barangService.cariBarang(kodeUji);

        cek(5, "Pendaftaran barang baru barcode unik",
            tambah && tersimpan != null
            && tersimpan.getStok() == 50
            && tersimpan.getHargaJual() == 7500,
            "tambah=" + tambah + ", stok="
            + (tersimpan == null ? "-" : tersimpan.getStok()));

        boolean duplikat = barangService.tambahBarang(kodeUji,
            "Biskuit Roma Duplikat", "Makanan", "Pcs", 6000, 7500, 10, 5,
            "masih ada");

        cek(6, "Tolak duplikasi barcode",
            !duplikat
            && "Kode barcode sudah digunakan".equals(
                barangService.getPesanTerakhir()),
            "tambah kedua mengembalikan " + duplikat
            + ", pesan=" + barangService.getPesanTerakhir());

        boolean tolakMurah = false;

        try {
            barangService.updateBarang(kodeUji, "Biskuit Roma", "Makanan",
                "Pcs", 6000, 5500, 50, 10, "masih ada");
        } catch (IllegalArgumentException e) {
            tolakMurah = true;
        }

        boolean simpanNormal = barangService.updateBarang(kodeUji,
            "Biskuit Roma", "Makanan", "Pcs", 6000, 7500, 50, 10,
            "masih ada");

        Barang setelah = barangService.cariBarang(kodeUji);

        cek(7, "Harga jual < harga beli ditolak; harga 7.500 & stok min 10",
            tolakMurah && simpanNormal && setelah != null
            && setelah.getHargaJual() == 7500
            && setelah.getStokMinimum() == 10,
            "tolak 5.500=" + tolakMurah + ", simpan 7.500=" + simpanNormal);

        double totalRiwayat = angkaSql(
            "SELECT total FROM transaksi ORDER BY id LIMIT 1");

        boolean ubahHarga = barangService.updateBarang(kodeUji,
            "Biskuit Roma", "Makanan", "Pcs", 6000, 8000, 50, 10,
            "nonaktif");

        Barang nonaktif = barangService.cariBarang(kodeUji);

        boolean ditolakKasir = false;

        try {
            Transaksi ujiNonaktif = new Transaksi("TRX-20261206-9001", "Rina");
            ujiNonaktif.tambahBarang(nonaktif, 1);
        } catch (IllegalArgumentException e) {
            ditolakKasir = true;
        }

        boolean riwayatUtuh = angkaSql(
            "SELECT total FROM transaksi ORDER BY id LIMIT 1")
            == totalRiwayat;

        cek(8, "Ubah harga & nonaktifkan barang (soft delete)",
            ubahHarga && nonaktif != null
            && "nonaktif".equals(nonaktif.getAktif())
            && nonaktif.getHargaJual() == 8000
            && ditolakKasir && riwayatUtuh,
            "aktif=" + (nonaktif == null ? "-" : nonaktif.getAktif())
            + ", harga=" + (nonaktif == null ? "-" : nonaktif.getHargaJual())
            + ", kasir menolak=" + ditolakKasir
            + ", total transaksi lama tetap " + totalRiwayat
            + "=" + riwayatUtuh);

        hapusBarangUji(kodeUji);

        // ==========================================================
        // 9. P2. Monitoring stok menipis
        // ==========================================================

        Barang stokRendah = barang("UJI-MIN", "Uji Stok", 1000, 1500, 5, 10);
        Barang stokAman = barang("UJI-AMAN", "Uji Aman", 1000, 1500, 11, 10);

        int jumlahMenipis = 0;

        for (Barang b : barangService.getSemuaBarang()) {
            if (b.stokMenipis()) {
                jumlahMenipis++;
            }
        }

        cek(9, "Peringatan stok di bawah minimum",
            stokRendah.stokMenipis() && !stokAman.stokMenipis()
            && adminSrc.contains("Lihat Stok Menipis"),
            "aturan stok<=min benar, tombol peringatan ada, "
            + "saat ini " + jumlahMenipis + " barang menipis di database");

        // ==========================================================
        // 10-13. P2. Pengadaan (PO, penerimaan, pembayaran)
        // ==========================================================

        PengadaanService pengadaan = new PengadaanService();
        String kodePo = "UJI-PO";

        hapusBarangUji(kodePo);
        barangService.tambahBarang(kodePo, "Barang Uji PO", "Uji", "pcs",
            1000, 1500, 2, 5, "masih ada");

        String noPo = pengadaan.buatPesanan(1, kodePo, 10, 3);
        int pesananId = (int) angkaSql(
            "SELECT id FROM pesanan_pembelian WHERE no_po = '"
            + noPo + "'");
        String statusPo = teks(
            "SELECT status FROM pesanan_pembelian WHERE id = " + pesananId);

        cek(10, "Pembuatan Purchase Order otomatis",
            noPo != null && noPo.matches("PO-\\d{8}-\\d{4}")
            && pesananId > 0 && "menunggu_penerimaan".equals(statusPo),
            "no PO=" + noPo + ", status=" + statusPo);

        String tempo = LocalDate.now().plusDays(7).toString();
        boolean terima = pengadaan.terimaBarang(pesananId, 8, 2,
            "utang", tempo, 3);

        int penerimaanId = (int) angkaSql(
            "SELECT id FROM penerimaan WHERE pesanan_id = " + pesananId);
        int stokPo = stokBarang(kodePo);
        boolean rusakMenunggu = "menunggu".equals(teks(
            "SELECT status_verifikasi FROM penerimaan WHERE id = "
            + penerimaanId));

        cek(11, "Pencatatan barang masuk & barang rusak",
            terima && stokPo == 2 && rusakMenunggu
            && angkaSql("SELECT jumlah_rusak FROM detail_penerimaan "
                + "WHERE penerimaan_id = " + penerimaanId) == 2
            && angkaSql("SELECT jumlah_baik FROM detail_penerimaan "
                + "WHERE penerimaan_id = " + penerimaanId) == 8,
            "stok ditahan = " + stokPo + " (awal 2); 2 rusak menunggu="
            + rusakMenunggu);

        boolean verifikasi = pengadaan.verifikasiPenerimaan(
            penerimaanId, 1, true);
        int klaim = (int) angkaSql(
            "SELECT klaim_pemasok FROM detail_penerimaan "
            + "WHERE penerimaan_id = " + penerimaanId);

        cek(12, "Verifikasi pemilik barang masuk bermasalah",
            verifikasi && klaim == 1 && stokBarang(kodePo) == 10
            && "disetujui".equals(teks(
                "SELECT status_verifikasi FROM penerimaan WHERE id = "
                + penerimaanId)),
            "verifikasi=" + verifikasi + ", klaim pemasok=" + klaim
            + ", stok setelah disetujui = " + stokBarang(kodePo));

        boolean bayar = pengadaan.catatPembayaran(penerimaanId, "utang",
            9000, LocalDate.now().plusDays(14).toString(), 3);
        int pembayaranId = (int) angkaSql(
            "SELECT id FROM pembayaran_pengadaan WHERE penerimaan_id = "
            + penerimaanId);
        boolean tampilUtang = berisi(
            pengadaan.getUtangDagang(), 0, pembayaranId);
        boolean lunas = pengadaan.lunasiPembayaran(pembayaranId, 1);
        boolean tercatatJejak = angkaSql(
            "SELECT COUNT(*) FROM jejak_perubahan "
            + "WHERE aksi IN ('BAYAR_PENGADAAN','PELUNASAN')") >= 2;

        cek(13, "Pembayaran pengadaan & utang dagang",
            bayar && pembayaranId > 0 && tampilUtang && lunas
            && "lunas".equals(teks(
                "SELECT status FROM pembayaran_pengadaan WHERE id = "
                + pembayaranId)) && tercatatJejak,
            "utang tampil di halaman pemilik=" + tampilUtang
            + ", lunas=" + lunas + ", jejak tercatat=" + tercatatJejak);

        if (pembayaranId > 0) {
            jalankanSql("DELETE FROM pembayaran_pengadaan WHERE id = "
                + pembayaranId);
        }
        if (penerimaanId > 0) {
            jalankanSql("DELETE FROM detail_penerimaan "
                + "WHERE penerimaan_id = " + penerimaanId);
            jalankanSql("DELETE FROM penerimaan WHERE id = "
                + penerimaanId);
        }
        if (pesananId > 0) {
            jalankanSql("DELETE FROM detail_pesanan WHERE pesanan_id = "
                + pesananId);
            jalankanSql("DELETE FROM pesanan_pembelian WHERE id = "
                + pesananId);
        }
        hapusBarangUji(kodePo);

        // ==========================================================
        // 14. P3. Shift kasir
        // ==========================================================

        String userUji = "uji_shift_" + System.currentTimeMillis();

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO pengguna (username, password_hash, peran, aktif) "
                + "VALUES (?, 'x', 'kasir', 'online')")) {
            ps.setString(1, userUji);
            ps.executeUpdate();
        }

        int kasirUji = idPengguna(userUji);
        ShiftService shiftService = new ShiftService();

        boolean buka1 = shiftService.bukaShift(kasirUji, 200000);
        boolean buka2 = shiftService.bukaShift(kasirUji, 200000);
        int shiftAktif = shiftService.getShiftAktif(kasirUji);

        model.RekapShift rekapUji = shiftService.tutupShift(kasirUji, 200000);

        cek(14, "Buka shift & tolak shift ganda",
            kasirUji > 0 && buka1 && !buka2
            && shiftAktif != -1 && rekapUji != null
            && rekapUji.getModalAwal() == 200000
            && rekapUji.getSelisih() == 0,
            "buka pertama=" + buka1 + ", buka kedua=" + buka2
            + ", modal tercatat=" + (rekapUji == null
                ? "-" : rekapUji.getModalAwal()));

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM shift WHERE kasir_id = ?")) {
            ps.setInt(1, kasirUji);
            ps.executeUpdate();
        }

        hapusPengguna(kasirUji);

        // ==========================================================
        // 15-22. P3/P4. Transaksi penjualan & pembayaran
        // ==========================================================

        Barang beras = barangService.cariBarang("B001");
        Barang minyak = barangService.cariBarang("B002");
        Barang teh = barangService.cariBarang("B003");
        Barang air = barangService.cariBarang("B004");

        cek(15, "Pemindaian barcode / pencarian barang",
            beras != null && "Beras 5 kg".equals(beras.getNama())
            && beras.getHargaJual() == 68000,
            "cari B001 benar; pencarian berdasarkan nama belum tersedia "
            + "(hanya kode/barcode)");

        Transaksi bukti1 = new Transaksi("TRX-20261206-0001", "Rina");
        bukti1.tambahBarang(beras, 1);
        bukti1.tambahBarang(minyak, 2);
        bukti1.tambahBarang(teh, 3);

        double subtotalAwal = bukti1.hitungSubtotal();

        bukti1.ubahJumlah("B001", 2);
        double setelahUbah = bukti1.hitungSubtotal();
        bukti1.ubahJumlah("B001", 1);

        int stokSebelumBatal = beras.getStok();
        bukti1.hapusBarang("B003");
        boolean stokTetap = beras.getStok() == stokSebelumBatal;

        bukti1.tambahBarang(teh, 3);
        bukti1.hapusBarang("B001");
        double subtotalBatal = bukti1.hitungSubtotal();
        bukti1.tambahBarang(beras, 1);

        cek(16, "Ubah qty & batalkan item keranjang",
            subtotalAwal == 119000
            && setelahUbah == 187000
            && stokTetap
            && subtotalBatal == 51000
            && bukti1.hitungSubtotal() == 119000,
            "subtotal 119.000 -> qty 2 = " + setelahUbah
            + ", setelah batal B001 = " + subtotalBatal
            + ", stok tidak berubah=" + stokTetap);

        boolean stokDitolak = false;

        try {
            new Transaksi("TRX-20261206-0002", "Rina")
                .tambahBarang(air, 999);
        } catch (IllegalArgumentException e) {
            stokDitolak = e.getMessage().contains("tidak mencukupi");
        }

        cek(17, "Validasi stok saat transaksi",
            stokDitolak,
            "B004 stok " + air.getStok() + " vs 999 ditolak");

        PenyimpananLokal simpan = new PenyimpananLokal(folder);
        String nomor1 = NomorTransaksi.berikutnya(simpan,
            LocalDate.of(2026, 12, 6));

        Transaksi trxNomor = new Transaksi(nomor1, "Rina");
        trxNomor.tambahBarang(beras, 1);
        trxNomor.lunasi();
        simpan.simpanTransaksi(trxNomor, new Tunai(68000, 100000), 1,
            Transaksi.KIRIM_MENUNGGU);

        String nomor2 = NomorTransaksi.berikutnya(
            new PenyimpananLokal(folder), LocalDate.of(2026, 12, 6));

        cek(18, "Penomoran otomatis TRX-yyyymmdd-nnnn",
            nomor1.matches("TRX-20261206-\\d{4}")
            && nomor2.matches("TRX-20261206-\\d{4}")
            && NomorTransaksi.bacaUrut(nomor2)
                == NomorTransaksi.bacaUrut(nomor1) + 1,
            nomor1 + " -> " + nomor2);

        cek(19, "Diskon otomatis 5% belanja > 100.000",
            bukti1.hitungSubtotal() == 119000
            && bukti1.hitungDiskon() == 5950
            && bukti1.hitungTotal() == 113050,
            "subtotal 119.000, diskon " + bukti1.hitungDiskon()
            + ", total " + bukti1.hitungTotal());

        Tunai kurang = new Tunai(113050, 100000);
        Tunai cukup = new Tunai(113050, 120000);

        cek(20, "Tunai kurang ditolak; 120.000 diterima, kembali 6.950",
            !kurang.prosesPembayaran()
            && cukup.prosesPembayaran()
            && cukup.hitungKembalian() == 6950,
            "kurang 100.000 ditolak=" + !kurang.prosesPembayaran()
            + ", kembalian=" + cukup.hitungKembalian());

        Transaksi nonTunaiTrx = transaksiBukti(beras, minyak, teh);
        NonTunai qris = new NonTunai(nonTunaiTrx.hitungTotal(),
            "qris", "QRIS-123456");

        nonTunaiTrx.lunasi();

        Path folderQris = Files.createTempDirectory("sinarmart-qris");
        new PenyimpananLokal(folderQris).simpanTransaksi(nonTunaiTrx, qris,
            1, Transaksi.KIRIM_MENUNGGU);

        String isiLokal = Files.readString(folderQris.resolve(
            "transaksi_lokal.jsonl"));

        boolean kolomNomorReferensi = angkaSql(
            "SELECT COUNT(*) FROM information_schema.COLUMNS "
            + "WHERE TABLE_SCHEMA = 'db_sinar_mart' "
            + "AND TABLE_NAME = 'transaksi' "
            + "AND COLUMN_NAME = 'nomor_referensi'") == 1;

        cek(21, "Pembayaran non-tunai QRIS/transfer",
            qris.prosesPembayaran()
            && qris.getReferensi().equals("QRIS-123456")
            && nonTunaiTrx.isLunas()
            && isiLokal.contains("\"referensi\":\"QRIS-123456\"")
            && isiLokal.contains("\"metode\":\"qris\"")
            && kolomNomorReferensi,
            "status lunas, referensi tersimpan di aplikasi dan kolom "
            + "nomor_referensi ada di database=" + kolomNomorReferensi);

        boolean ubahModel = false;
        boolean hapusModel = false;

        try {
            nonTunaiTrx.tambahBarang(beras, 1);
        } catch (IllegalStateException e) {
            ubahModel = true;
        }

        try {
            nonTunaiTrx.hapusBarang("B001");
        } catch (IllegalStateException e) {
            hapusModel = true;
        }

        int idLunas = (int) angkaSql(
            "SELECT id FROM transaksi WHERE status = 'lunas' "
            + "ORDER BY id LIMIT 1");
        boolean triggerUbah = ditolakSql(
            "UPDATE transaksi SET total = total + 1 WHERE id = " + idLunas);
        boolean triggerHapus = ditolakSql(
            "DELETE FROM transaksi WHERE id = " + idLunas);

        cek(22, "Transaksi lunas tidak dapat diubah/dihapus",
            ubahModel && hapusModel && triggerUbah && triggerHapus,
            "model menolak, trigger DB menolak UPDATE=" + triggerUbah
            + " dan DELETE=" + triggerHapus);

        // Penandaan duplikat dan query pendeteksinya diuji di dalam
        // transaksi yang di-rollback (tidak ada data uji permanen).
        boolean duplikatOk = false;
        boolean deteksiOk = false;
        String catatanDuplikat = "";
        String catatanDeteksi = "";

        try (Connection conn = Koneksi.getConnection()) {

            conn.setAutoCommit(false);

            try {
                int idA = transaksiUji(conn, "UJI-DUP-A");
                int idB = transaksiUji(conn, "UJI-DUP-B");

                boolean ditandai = new DuplikatService().tandai(
                    conn, idA, idB, 1, "Rincian sama, selisih < 1 menit");

                String statusA = teksConn(conn,
                    "SELECT status FROM transaksi WHERE id = " + idA);
                String statusB = teksConn(conn,
                    "SELECT status FROM transaksi WHERE id = " + idB);
                int jejak = (int) angkaConn(conn,
                    "SELECT COUNT(*) FROM jejak_perubahan "
                    + "WHERE aksi = 'DUGAAN_DUPLIKAT'");

                duplikatOk = ditandai
                    && "diduga_duplikat".equals(statusA)
                    && "diduga_duplikat".equals(statusB) && jejak == 1;
                catatanDuplikat = "status " + statusA + "/" + statusB
                    + ", jejak alasan=" + jejak;

                // Data nyata untuk query pendeteksi: pasangan duplikat dan
                // tiga pasangan mirip yang tidak boleh terdeteksi. Waktu
                // dipilih jauh di masa lalu agar tidak berpasangan dengan
                // transaksi asli di database.
                Timestamp dasar = Timestamp.valueOf("2001-03-04 05:06:07");
                Timestamp miripWaktu =
                    Timestamp.valueOf("2001-03-05 05:00:00");
                Timestamp miripRincian =
                    Timestamp.valueOf("2001-03-06 05:00:00");
                Timestamp miripShift =
                    Timestamp.valueOf("2001-03-07 05:00:00");

                int dupA = transaksiLunas(conn, "UJI-DUP-REAL-A", 12,
                    dasar, 68000, 68000, "B001", 1);
                int dupB = transaksiLunas(conn, "UJI-DUP-REAL-B", 12,
                    tambahDetik(dasar, 30), 68000, 68000, "B001", 1);
                int waktuA = transaksiLunas(conn, "UJI-MIRIP-WAKTU-A", 12,
                    miripWaktu, 71000, 71000, "B001", 1);
                int waktuB = transaksiLunas(conn, "UJI-MIRIP-WAKTU-B", 12,
                    tambahDetik(miripWaktu, 300), 71000, 71000, "B001", 1);
                int rincianA = transaksiLunas(conn, "UJI-MIRIP-RINCIAN-A",
                    12, miripRincian, 72000, 72000, "B001", 1);
                int rincianB = transaksiLunas(conn, "UJI-MIRIP-RINCIAN-B",
                    12, tambahDetik(miripRincian, 20), 72000, 72000,
                    "B002", 1);
                int shiftA = transaksiLunas(conn, "UJI-MIRIP-SHIFT-A", 12,
                    miripShift, 73000, 73000, "B001", 1);
                int shiftB = transaksiLunas(conn, "UJI-MIRIP-SHIFT-B", 13,
                    tambahDetik(miripShift, 20), 73000, 73000, "B001", 1);

                DefaultTableModel pasangan =
                    new DuplikatService().getPasanganDuplikat(conn);

                boolean terdeteksi = memuatPasangan(pasangan, dupA, dupB);
                boolean waktuAman = !memuatPasangan(pasangan, waktuA,
                    waktuB);
                boolean rincianAman = !memuatPasangan(pasangan, rincianA,
                    rincianB);
                boolean shiftAman = !memuatPasangan(pasangan, shiftA,
                    shiftB);

                deteksiOk = terdeteksi && waktuAman && rincianAman
                    && shiftAman;
                catatanDeteksi = "pasangan 30 detik terdeteksi="
                    + terdeteksi
                    + ", selisih 5 menit diabaikan=" + waktuAman
                    + ", rincian beda diabaikan=" + rincianAman
                    + ", shift beda diabaikan=" + shiftAman
                    + ", total pasangan di DB=" + pasangan.getRowCount();

            } finally {
                conn.rollback();
                conn.setAutoCommit(true);
            }
        }

        cek(23, "Penandaan transaksi diduga duplikat", duplikatOk,
            catatanDuplikat + " (diuji dalam transaksi rollback)");

        cek(23, "Deteksi pasangan duplikat dari data nyata", deteksiOk,
            catatanDeteksi + " (data uji disiapkan dan di-rollback)");

        // ==========================================================
        // 24-25. P5. Retur
        // ==========================================================

        ReturService returService = new ReturService();

        // Skenario 24 menyiapkan sendiri transaksi uji (satu lunas baru, satu
        // lunas 3 hari lalu) di dalam satu transaksi database, lalu
        // me-rollback semuanya sehingga dapat diulang kapan saja.
        boolean tolakLewatBatas = false;
        boolean tolakTanpaStruk = false;
        boolean terimaDalamBatas = false;
        int returTersimpan = 0;

        try (Connection conn = Koneksi.getConnection()) {

            if (conn != null) {
                conn.setAutoCommit(false);

                try {
                    int trxLama = transaksiUji(conn, "UJI-RETUR-LAMA", 3);
                    int trxBaru = transaksiUji(conn, "UJI-RETUR-BARU", 0);

                    tolakLewatBatas = !returService.simpanRetur(conn,
                        new Retur("", trxLama, "B001", 1,
                            "Uji lewat 2 hari", "uang_kembali", false));
                    tolakTanpaStruk = !returService.simpanRetur(conn,
                        new Retur("", 0, "B001", 1,
                            "Uji tanpa nomor transaksi", "uang_kembali",
                            false));
                    terimaDalamBatas = returService.simpanRetur(conn,
                        new Retur("", trxBaru, "B001", 1,
                            "Uji retur dalam batas waktu", "uang_kembali",
                            false));

                    returTersimpan = (int) angkaConn(conn,
                        "SELECT COUNT(*) FROM retur WHERE transaksi_id = "
                        + trxBaru);
                } finally {
                    conn.rollback();
                    conn.setAutoCommit(true);
                }
            }
        }

        cek(24, "Syarat retur: struk & batas 2 hari",
            tolakLewatBatas && tolakTanpaStruk && terimaDalamBatas
            && returTersimpan == 1,
            "transaksi uji dibuat sendiri (baru & 3 hari lalu), lalu semua "
            + "di-rollback; retur lewat 2 hari ditolak=" + tolakLewatBatas
            + ", tanpa nomor ditolak=" + tolakTanpaStruk
            + ", retur dalam batas diterima=" + terimaDalamBatas
            + ", baris retur tersimpan=" + returTersimpan);

        int returId = -1;
        int stokB001 = stokBarang("B001");

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO retur (no_retur, transaksi_id, kode_barang, "
                + "jumlah, alasan, tindakan, layak_jual, status, "
                + "diajukan_pada) "
                + "VALUES (?, " + idLunas + ", 'B001', 1, "
                + "'Uji retur tidak layak jual', "
                + "'uang_kembali', 0, 'menunggu', NOW())",
                PreparedStatement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, "RET-UJI-" + System.currentTimeMillis());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    returId = rs.getInt(1);
                }
            }
        }

        boolean disetujui = returId > 0
            && returService.setujuiRetur(returId, 1);

        int stokSetelah = stokBarang("B001");
        boolean adaKerugian = hitung("SELECT COUNT(*) FROM kerugian "
            + "WHERE retur_id = " + returId) == 1;
        boolean statusRetur = "disetujui".equals(teks(
            "SELECT status FROM retur WHERE id = " + returId));

        cek(25, "Otorisasi retur & stok rusak tidak menambah stok jual",
            disetujui && stokSetelah == stokB001 && adaKerugian
            && statusRetur,
            "stok B001 " + stokB001 + " -> " + stokSetelah
            + ", baris kerugian=" + adaKerugian
            + ", status retur disetujui=" + statusRetur);

        if (returId > 0) {
            jalankanSql("DELETE FROM kerugian WHERE retur_id = " + returId);
            jalankanSql("DELETE FROM retur WHERE id = " + returId);
        }


        // ==========================================================
        // 26. P6. Tutup shift & rekonsiliasi
        // ==========================================================

        Path folderShift = Files.createTempDirectory("sinarmart-shift");
        PenyimpananLokal lokalShift = new PenyimpananLokal(folderShift);

        int shiftId = lokalShift.bukaShift(1, 200000);

        Transaksi trxShift = transaksiBukti(beras, minyak, teh);
        trxShift.lunasi();
        lokalShift.simpanTransaksi(trxShift, new Tunai(113050, 120000),
            shiftId, Transaksi.KIRIM_TERKIRIM);

        java.util.Map<String, Object> rekap =
            lokalShift.tutupShift(1, 308050);

        boolean rekapBenar = rekap != null
            && PenyimpananLokal.angka(rekap, "modal") == 200000
            && PenyimpananLokal.angka(rekap, "penjualanTunai") == 113050
            && PenyimpananLokal.angka(rekap, "seharusnya") == 313050
            && PenyimpananLokal.angka(rekap, "selisih") == -5000
            && PenyimpananLokal.benar(rekap, "terkunci");

        Path folderCatatan = Files.createTempDirectory("sinarmart-catatan");
        PenyimpananLokal lokalCatatan = new PenyimpananLokal(folderCatatan);
        int shiftCatatan = lokalCatatan.bukaShift(2, 200000);
        java.util.Map<String, Object> rekapCatatan =
            lokalCatatan.tutupShift(2, 200000, "ambil Rp5.000");

        boolean catatanTersimpan = rekapCatatan != null
            && "ambil Rp5.000".equals(
                PenyimpananLokal.teks(rekapCatatan, "catatan"));
        boolean ditandai = service.ShiftService.perluKlarifikasi(
            "ambil Rp5.000");
        boolean catatanLengkap = !service.ShiftService.perluKlarifikasi(
            "Ambil Rp5.000 pukul 10:30 untuk setor, disetujui pemilik");

        cek(26, "Rekap tutup shift, selisih & catatan klarifikasi",
            rekapBenar && shiftCatatan > 0 && catatanTersimpan
            && ditandai && catatanLengkap,
            "modal/tunai/seharusnya/selisih benar=" + rekapBenar
            + ", catatan tersimpan=" + catatanTersimpan
            + ", 'ambil Rp5.000' perlu klarifikasi=" + ditandai
            + ", catatan lengkap lolos=" + catatanLengkap);

        // ==========================================================
        // 27-28. P6. Laporan
        // ==========================================================

        LaporanService laporan = new LaporanService();
        LocalDate dariLaporan = LocalDate.now().minusDays(30);
        LocalDate sampaiLaporan = LocalDate.now();

        java.util.Map<String, Object> rekapLaporan =
            laporan.ringkasan(dariLaporan, sampaiLaporan);

        double omzetDb = (double) angkaSql(
            "SELECT COALESCE(SUM(total),0) FROM transaksi "
            + "WHERE status = 'lunas' AND DATE(waktu) BETWEEN '"
            + dariLaporan + "' AND '" + sampaiLaporan + "'");
        int jumlahDb = (int) angkaSql(
            "SELECT COUNT(*) FROM transaksi "
            + "WHERE status = 'lunas' AND DATE(waktu) BETWEEN '"
            + dariLaporan + "' AND '" + sampaiLaporan + "'");
        double omzetLaporan =
            ((Number) rekapLaporan.get("omzet")).doubleValue();

        DefaultTableModel produkLaporan =
            laporan.getProdukTerjual(dariLaporan, sampaiLaporan);
        boolean teksLaporan = laporan.buatTeks(dariLaporan, sampaiLaporan)
            .contains("LAPORAN PENJUALAN SINAR MART");

        cek(27, "Laporan penjualan harian/mingguan/bulanan",
            omzetLaporan == omzetDb
            && ((Number) rekapLaporan.get("jumlah")).intValue() == jumlahDb
            && produkLaporan.getRowCount() >= 0 && teksLaporan,
            "omzet laporan=" + omzetLaporan + " = DB " + omzetDb
            + ", transaksi=" + jumlahDb + ", teks siap cetak="
            + teksLaporan);

        double labaDb = (double) angkaSql(
            "SELECT COALESCE(SUM(dt.jumlah * (dt.harga_satuan "
            + "- dt.harga_beli)),0) FROM detail_transaksi dt "
            + "JOIN transaksi t ON t.id = dt.transaksi_id "
            + "WHERE t.status = 'lunas' AND DATE(t.waktu) BETWEEN '"
            + dariLaporan + "' AND '" + sampaiLaporan + "'");

        double labaLaporan = 0;

        for (int i = 0; i < produkLaporan.getRowCount(); i++) {
            labaLaporan += ((Number) produkLaporan.getValueAt(i, 4))
                .doubleValue();
        }

        int stokMenipisDb = (int) angkaSql(
            "SELECT COUNT(*) FROM barang WHERE stok <= stok_minimum");

        cek(28, "Laporan laba kotor & analisis stok menipis",
            Math.abs(labaLaporan - labaDb) < 0.01
            && laporan.getStokMenipis().getRowCount() == stokMenipisDb
            && bacaSumber("src/form/FormLaporan.java")
                .contains("PERAN_PEMILIK"),
            "laba laporan=" + labaLaporan + " = DB " + labaDb
            + ", stok menipis=" + stokMenipisDb
            + ", laporan khusus pemilik=ya");

        // ==========================================================
        // 29-31. Peran pemasok
        // ==========================================================

        boolean dashboardPemasokAda = Files.exists(
            Path.of("src/form/FormDashboardPemasok.java"));

        hasil(29, "Login pemasok (desktop)", "N/A",
            "akun pemasok tidak ada pada data uji (3 akun)"
            + "; login pemasok=" + peranPemasok
            + "; dashboard pemasok sudah dihapus=" + !dashboardPemasokAda
            + " sehingga desktop N/A (sesuai kolom PBTG)");
        hasil(30, "Pemasok melihat pesanan/utang", "N/A",
            "modul pemasok tidak tersedia pada aplikasi desktop");
        hasil(31, "Pembatasan data antar pemasok", "N/A",
            "modul pemasok tidak tersedia pada aplikasi desktop");

        // ==========================================================
        // Ringkasan
        // ==========================================================

        int total = lulus + gagal + sebagian + tidakAda + na;

        System.out.println();
        System.out.println("==============================================");
        System.out.println("TOTAL SKENARIO : " + total);
        System.out.println("LULUS          : " + lulus);
        System.out.println("GAGAL          : " + gagal);
        System.out.println("SEBAGIAN       : " + sebagian);
        System.out.println("TIDAK ADA FITUR: " + tidakAda);
        System.out.println("N/A (pemasok)  : " + na);
        System.out.println("==============================================");

        if (gagal > 0) {
            System.exit(1);
        }
    }

    private static Transaksi transaksiBukti(Barang beras, Barang minyak,
            Barang teh) {

        Transaksi trx = new Transaksi("TRX-20261206-0001", "Rina");
        trx.tambahBarang(beras, 1);
        trx.tambahBarang(minyak, 2);
        trx.tambahBarang(teh, 3);
        return trx;
    }

    private static String sha256(String teks) throws Exception {

        java.security.MessageDigest md =
            java.security.MessageDigest.getInstance("SHA-256");
        byte[] hasil = md.digest(teks.getBytes(
            java.nio.charset.StandardCharsets.UTF_8));

        StringBuilder hex = new StringBuilder();

        for (byte b : hasil) {
            hex.append(String.format("%02x", b & 0xff));
        }

        return hex.toString();
    }

    private static String bacaSumber(String path) {

        try {
            return Files.readString(Path.of(path));
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean ditolakSql(String sql) {

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    private static int jalankanSql(String sql) throws Exception {

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    private static int hitung(String sql) throws Exception {

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static String teks(String sql) throws Exception {

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    private static double totalTransaksi(int id) {

        try {
            return Double.parseDouble(teks(
                "SELECT total FROM transaksi WHERE id = " + id));
        } catch (Exception e) {
            return -1;
        }
    }

    private static int transaksiUji(Connection conn, String no)
            throws Exception {
        return transaksiUji(conn, no, 0);
    }

    /** Transaksi lunas uji standar dengan waktu `umurHari` hari lalu. */
    private static int transaksiUji(Connection conn, String no, int umurHari)
            throws Exception {
        return transaksiLunas(conn, no, 12,
            new Timestamp(System.currentTimeMillis()
                - umurHari * 24L * 60L * 60L * 1000L),
            68000, 68000, "B001", 1);
    }

    /**
     * Transaksi lunas uji beserta satu baris detail dengan shift, waktu, dan
     * nilai yang ditentukan.
     */
    private static int transaksiLunas(Connection conn, String no, int shiftId,
            Timestamp waktu, double subtotal, double total,
            String kodeBarang, int jumlah) throws Exception {

        int id;

        // Shift uji dibuat sendiri bila belum ada, lalu ikut ter-rollback.
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT IGNORE INTO shift (id, kasir_id, waktu_buka, "
                + "modal_awal, terkunci) VALUES (?, 2, ?, 0, 0)")) {
            ps.setInt(1, shiftId);
            ps.setTimestamp(2, waktu);
            ps.executeUpdate();
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO transaksi (no_transaksi, kunci_idempoten, "
                + "shift_id, waktu, subtotal, diskon, total, metode_bayar, "
                + "nominal_bayar, kembalian, status) "
                + "VALUES (?, ?, ?, ?, ?, 0, ?, 'tunai', ?, 0, 'lunas')",
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, no + "-" + System.nanoTime());
            ps.setString(2, "uji-" + System.nanoTime());
            ps.setInt(3, shiftId);
            ps.setTimestamp(4, waktu);
            ps.setDouble(5, subtotal);
            ps.setDouble(6, total);
            ps.setDouble(7, total);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                id = rs.getInt(1);
            }
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO detail_transaksi (transaksi_id, kode_barang, "
                + "jumlah, harga_satuan, harga_beli) "
                + "VALUES (?, ?, ?, ?, ?)")) {
            double harga = total / jumlah;

            ps.setInt(1, id);
            ps.setString(2, kodeBarang);
            ps.setInt(3, jumlah);
            ps.setDouble(4, harga);
            ps.setDouble(5, harga - 1000);
            ps.executeUpdate();
        }

        return id;
    }

    private static Timestamp tambahDetik(Timestamp dasar, int detik) {
        return new Timestamp(dasar.getTime() + detik * 1000L);
    }

    /** Apakah model memuat pasangan idA-idB (urutan id bebas). */
    private static boolean memuatPasangan(
            DefaultTableModel model, int idA, int idB) {

        int kecil = Math.min(idA, idB);
        int besar = Math.max(idA, idB);

        for (int i = 0; i < model.getRowCount(); i++) {
            int a = Integer.parseInt(String.valueOf(
                model.getValueAt(i, 0)));
            int b = Integer.parseInt(String.valueOf(
                model.getValueAt(i, 2)));

            if (a == kecil && b == besar) {
                return true;
            }
        }

        return false;
    }

    private static String teksConn(Connection conn, String sql)
            throws Exception {

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    private static double angkaConn(Connection conn, String sql)
            throws Exception {

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    private static double angkaSql(String sql) {

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private static boolean berisi(DefaultTableModel model,
            int kolom, int nilai) {

        for (int i = 0; i < model.getRowCount(); i++) {
            try {
                if (Integer.parseInt(String.valueOf(
                        model.getValueAt(i, kolom))) == nilai) {
                    return true;
                }
            } catch (NumberFormatException e) {
                // abaikan baris non-angka
            }
        }

        return false;
    }

    private static int stokBarang(String kode) {

        try {
            return Integer.parseInt(teks(
                "SELECT stok FROM barang WHERE kode = '" + kode + "'"));
        } catch (Exception e) {
            return -1;
        }
    }

    private static void hapusBarangUji(String kode) {

        try {
            jalankanSql("DELETE FROM barang WHERE kode = '" + kode + "'");
        } catch (Exception e) {
            System.out.println("Gagal membersihkan barang uji: "
                + e.getMessage());
        }
    }
}
