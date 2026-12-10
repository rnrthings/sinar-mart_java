package service;

import koneksi.Koneksi;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

import model.RekapShift;

/**
 * Layanan shift kasir.
 * Memakai database bila tersedia; bila database tidak dapat
 * dihubungi, shift tetap berjalan dengan penyimpanan lokal
 * sehingga kasir tidak terhenti.
 */
public class ShiftService {

    private final PenyimpananLokal penyimpanan;

    public ShiftService() {
        this(new PenyimpananLokal());
    }

    public ShiftService(PenyimpananLokal penyimpanan) {
        this.penyimpanan = penyimpanan;
    }

    /** Membuka shift baru. Mengembalikan false bila masih ada shift aktif. */
    public boolean bukaShift(int kasirId, double modalAwal) {

        if (modalAwal < 0) {
            throw new IllegalArgumentException(
                "Modal awal tidak valid!"
            );
        }

        Connection conn = Koneksi.getConnection();

        if (conn == null) {
            return penyimpanan.bukaShift(kasirId, modalAwal) != -1;
        }

        String cekSql =
            "SELECT id FROM shift "
            + "WHERE kasir_id = ? AND waktu_tutup IS NULL";

        String insertSql =
            "INSERT INTO shift "
            + "(kasir_id, waktu_buka, modal_awal, terkunci, "
            + "catatan_klarifikasi) "
            + "VALUES (?, NOW(), ?, 0, '')";

        try (conn) {

            try (PreparedStatement ps = conn.prepareStatement(cekSql)) {

                ps.setInt(1, kasirId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return false;
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {

                ps.setInt(1, kasirId);
                ps.setDouble(2, modalAwal);
                ps.executeUpdate();

                return true;
            }

        } catch (SQLException e) {

            System.out.println(
                "Database shift tidak tersedia: " + e.getMessage()
            );

            return penyimpanan.bukaShift(kasirId, modalAwal) != -1;
        }
    }

    /** ID shift aktif, atau -1 bila tidak ada. */
    public int getShiftAktif(int kasirId) {

        Connection conn = Koneksi.getConnection();

        if (conn == null) {
            return idShiftLokal(kasirId);
        }

        String sql =
            "SELECT id FROM shift "
            + "WHERE kasir_id = ? AND waktu_tutup IS NULL "
            + "ORDER BY id DESC LIMIT 1";

        try (conn;
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, kasirId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }

        } catch (SQLException e) {
            System.out.println(
                "Gagal mengambil shift: " + e.getMessage()
            );
        }

        return idShiftLokal(kasirId);
    }

    private int idShiftLokal(int kasirId) {

        Map<String, Object> shift = penyimpanan.shiftAktif(kasirId);

        if (shift == null) {
            return -1;
        }

        return (int) PenyimpananLokal.angka(shift, "id");
    }

    /**
     * Menutup shift aktif dan mengembalikan rekap (uang seharusnya
     * dan selisih). Mengembalikan null bila gagal.
     */
    public RekapShift tutupShift(int kasirId, double uangFisik) {
        return tutupShift(kasirId, uangFisik, "");
    }

    public RekapShift tutupShift(int kasirId, double uangFisik,
            String catatan) {

        if (uangFisik < 0) {
            throw new IllegalArgumentException(
                "Uang fisik tidak valid!"
            );
        }

        Connection conn = Koneksi.getConnection();

        if (conn == null) {
            return tutupShiftLokal(kasirId, uangFisik, catatan);
        }

        String cariShift =
            "SELECT id, modal_awal FROM shift "
            + "WHERE kasir_id = ? AND waktu_tutup IS NULL "
            + "ORDER BY id DESC LIMIT 1";

        String hitung =
            "SELECT COALESCE(SUM(CASE WHEN metode_bayar = 'tunai' "
            + "THEN total ELSE 0 END), 0) AS total_tunai, "
            + "COALESCE(SUM(CASE WHEN metode_bayar <> 'tunai' "
            + "THEN total ELSE 0 END), 0) AS total_nontunai, "
            + "COUNT(*) AS jumlah "
            + "FROM transaksi "
            + "WHERE shift_id = ? AND status = 'lunas'";

        String updateShift =
            "UPDATE shift SET waktu_tutup = NOW(), "
            + "uang_fisik = ?, selisih = ?, terkunci = 1, "
            + "catatan_klarifikasi = ? "
            + "WHERE id = ? AND waktu_tutup IS NULL";

        try (conn) {

            conn.setAutoCommit(false);

            try {
                int shiftId;
                double modalAwal;

                try (PreparedStatement ps =
                        conn.prepareStatement(cariShift)) {

                    ps.setInt(1, kasirId);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next()) {
                            conn.rollback();
                            return tutupShiftLokal(kasirId, uangFisik,
                                catatan);
                        }

                        shiftId = rs.getInt("id");
                        modalAwal = rs.getDouble("modal_awal");
                    }
                }

                double totalTunai = 0;
                double totalNonTunai = 0;
                int jumlahTransaksi = 0;

                try (PreparedStatement ps =
                        conn.prepareStatement(hitung)) {

                    ps.setInt(1, shiftId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            totalTunai = rs.getDouble("total_tunai");
                            totalNonTunai =
                                rs.getDouble("total_nontunai");
                            jumlahTransaksi = rs.getInt("jumlah");
                        }
                    }
                }

                double seharusnya = modalAwal + totalTunai;
                double selisih = uangFisik - seharusnya;

                try (PreparedStatement ps =
                        conn.prepareStatement(updateShift)) {

                    ps.setDouble(1, uangFisik);
                    ps.setDouble(2, selisih);
                    ps.setString(3, catatan == null ? "" : catatan);
                    ps.setInt(4, shiftId);

                    if (ps.executeUpdate() == 1) {

                        conn.commit();

                        return new RekapShift(
                            shiftId, modalAwal,
                            totalTunai, totalNonTunai,
                            jumlahTransaksi, uangFisik
                        );
                    }
                }

                conn.rollback();

            } catch (SQLException e) {
                conn.rollback();
                System.out.println(
                    "Gagal menutup shift di database: " + e.getMessage()
                );
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException e) {
                    // diabaikan
                }
            }

        } catch (SQLException e) {
            System.out.println(
                "Gagal menutup shift: " + e.getMessage()
            );
        }

        return tutupShiftLokal(kasirId, uangFisik, catatan);
    }

    private RekapShift tutupShiftLokal(int kasirId, double uangFisik,
            String catatan) {

        Map<String, Object> rekap =
            penyimpanan.tutupShift(kasirId, uangFisik, catatan);

        if (rekap == null) {
            return null;
        }

        return new RekapShift(
            (int) PenyimpananLokal.angka(rekap, "id"),
            PenyimpananLokal.angka(rekap, "modal"),
            PenyimpananLokal.angka(rekap, "penjualanTunai"),
            PenyimpananLokal.angka(rekap, "penjualanNonTunai"),
            (int) PenyimpananLokal.angka(rekap, "jumlahTransaksi"),
            uangFisik
        );
    }

    /** Catatan kas perlu klarifikasi bila waktu/tujuan/persetujuan kurang. */
    public static boolean perluKlarifikasi(String catatan) {

        if (catatan == null || catatan.trim().isEmpty()) {
            return false;
        }

        String teks = catatan.toLowerCase();

        boolean adaWaktu = teks.matches("(?s).*\\d{1,2}[:.]\\d{2}.*");
        boolean adaTujuan = teks.contains("untuk")
                || teks.contains("beli") || teks.contains("setor")
                || teks.contains("kembali");
        boolean adaPersetujuan = teks.contains("setuju")
                || teks.contains("izin") || teks.contains("approv")
                || teks.contains("pemilik");

        return !(adaWaktu && adaTujuan && adaPersetujuan);
    }
}
