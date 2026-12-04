import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import koneksi.Koneksi;
import model.Barang;
import model.RekapShift;
import model.Transaksi;
import service.BarangService;
import service.LoginService;
import service.PenyimpananLokal;
import service.ShiftService;
import service.TransaksiService;

public class JalurDb {

    static int gagal = 0;

    static void cek(String nama, boolean ok, String detail) {
        System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + nama
                + (detail.isEmpty() ? "" : " -> " + detail));
        if (!ok) {
            gagal++;
        }
    }

    static String satu(String sql, Object... args) {
        try (Connection c = Koneksi.getConnection()) {
            if (c == null) {
                return "DB-NULL";
            }
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < args.length; i++) {
                    ps.setObject(i + 1, args[i]);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? String.valueOf(rs.getObject(1)) : "TIDAK-ADA";
                }
            }
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    public static void main(String[] args) {

        PenyimpananLokal lokal = new PenyimpananLokal(Paths.get("build/tmpcek/data"));
        LoginService login = new LoginService(Paths.get("build/tmpcek/data"));
        ShiftService shift = new ShiftService(lokal);
        TransaksiService transaksiService = new TransaksiService(lokal);
        BarangService barangService = new BarangService();

        System.out.println("== 1. LOGIN ==");
        cek("login rina/kasir123 lewat database",
                "kasir".equals(login.login("rina", "kasir123")),
                String.valueOf(login.login("rina", "kasir123")));
        cek("login pemilik/pemilik123",
                "pemilik".equals(login.login("pemilik", "pemilik123")), "");
        cek("login admin/admin123",
                "admin_gudang".equals(login.login("admin", "admin123")), "");
        cek("password salah ditolak",
                login.login("rina", "salah") == null, "");

        System.out.println("== 2. BUKA SHIFT ==");
        int sisa = shift.getShiftAktif(2);
        if (sisa != -1) {
            System.out.println("   shift terbuka sisa id=" + sisa
                    + " ditutup lebih dulu");
            shift.tutupShift(2, 0);
        }
        int stokAwal = Integer.parseInt(satu(
                "SELECT stok FROM barang WHERE kode='B001'"));

        boolean buka = shift.bukaShift(2, 100000);
        int shiftId = shift.getShiftAktif(2);
        cek("buka shift kasir id=2", buka && shiftId > 0, "shiftId=" + shiftId);
        cek("baris shift ada di database",
                "1".equals(satu(
                    "SELECT COUNT(*) FROM shift WHERE id=? AND kasir_id=2 "
                    + "AND waktu_tutup IS NULL AND modal_awal=100000",
                    shiftId)), "");

        System.out.println("== 3. SIMPAN TRANSAKSI ==");
        Barang beras = barangService.cariBarang("B001");
        Barang minyak = barangService.cariBarang("B002");
        cek("barang dibaca dari database",
                beras != null && "Beras 5 kg".equals(beras.getNama()),
                beras == null ? "null" : beras.getNama());

        Transaksi trx = new Transaksi("TRX-UJI-DB-001", "rina");
        trx.tambahBarang(beras, 2);
        trx.tambahBarang(minyak, 1);
        double subtotal = trx.hitungSubtotal();
        double total = trx.hitungTotal();
        trx.lunasi();

        boolean simpan = transaksiService.simpanTransaksi(
                trx, shiftId, "tunai", 150000, trx.getKunciUnik());
        cek("simpan transaksi ke database", simpan,
                "subtotal=" + subtotal + " total=" + total);

        int trxId = Integer.parseInt(satu(
                "SELECT id FROM transaksi WHERE no_transaksi='TRX-UJI-DB-001'"));
        cek("header transaksi tersimpan",
                "1".equals(satu(
                    "SELECT COUNT(*) FROM transaksi WHERE id=? AND shift_id=? "
                    + "AND status='lunas' AND total=?", trxId, shiftId, total)),
                "transaksiId=" + trxId);
        cek("detail transaksi tersimpan (2 baris)",
                "2".equals(satu(
                    "SELECT COUNT(*) FROM detail_transaksi WHERE transaksi_id=?",
                    trxId)), "");
        cek("trigger database mengurangi stok B001",
                Integer.parseInt(satu(
                    "SELECT stok FROM barang WHERE kode='B001'")) == stokAwal - 2,
                "sebelum=" + stokAwal + " sesudah=" + satu(
                    "SELECT stok FROM barang WHERE kode='B001'"));

        boolean ulang = transaksiService.simpanTransaksi(
                trx, shiftId, "tunai", 150000, trx.getKunciUnik());
        cek("kirim ulang kunci sama tidak membuat duplikat",
                ulang && "1".equals(satu(
                    "SELECT COUNT(*) FROM transaksi WHERE kunci_idempoten=?",
                    trx.getKunciUnik())), "");

        System.out.println("== 4. TUTUP SHIFT ==");
        double uangFisik = 100000 + total;
        RekapShift rekap = shift.tutupShift(2, uangFisik);
        cek("tutup shift mengembalikan rekap", rekap != null,
                rekap == null ? "null" : "seharusnya="
                        + rekap.getUangSeharusnya()
                        + " selisih=" + rekap.getSelisih());
        cek("shift terkunci di database",
                "1".equals(satu(
                    "SELECT COUNT(*) FROM shift WHERE id=? "
                    + "AND waktu_tutup IS NOT NULL AND terkunci=1 "
                    + "AND uang_fisik=?", shiftId, uangFisik)), "");
        cek("selisih tersimpan = 0",
                "0.00".equals(satu(
                    "SELECT selisih FROM shift WHERE id=?", shiftId)), "");
        cek("tidak ada shift terbuka tersisa",
                shift.getShiftAktif(2) == -1, "");

        System.out.println();
        System.out.println(gagal == 0
                ? "SEMUA PEMERIKSAAN JALUR DATABASE LULUS"
                : "ADA " + gagal + " PEMERIKSAAN GAGAL");
        System.exit(gagal == 0 ? 0 : 1);
    }
}
