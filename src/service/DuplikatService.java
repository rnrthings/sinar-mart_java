package service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.swing.table.DefaultTableModel;

import koneksi.Koneksi;

/**
 * P4. Deteksi transaksi yang rinciannya sama, selisih waktu <= 1 menit,
 * dan kasir/shift sama, lalu penandaan 'diduga_duplikat' beserta alasannya.
 */
public class DuplikatService {

    /** Pasangan transaksi lunas dengan shift, rincian, dan total sama. */
    private static final String SQL_PASANGAN =
        "SELECT a.id AS id_a, a.no_transaksi AS no_a, "
        + "b.id AS id_b, b.no_transaksi AS no_b, "
        + "ABS(TIMESTAMPDIFF(SECOND, a.waktu, b.waktu)) AS beda, "
        + "a.total "
        + "FROM transaksi a "
        + "JOIN transaksi b ON b.id > a.id "
        + "AND a.shift_id = b.shift_id "
        + "AND ABS(TIMESTAMPDIFF(SECOND, a.waktu, b.waktu)) <= 60 "
        + "AND a.total = b.total AND a.subtotal = b.subtotal "
        + "WHERE a.status = 'lunas' AND b.status = 'lunas' "
        + "AND (SELECT GROUP_CONCAT(CONCAT(kode_barang, ':', jumlah) "
        + "ORDER BY kode_barang) FROM detail_transaksi "
        + "WHERE transaksi_id = a.id) = "
        + "(SELECT GROUP_CONCAT(CONCAT(kode_barang, ':', jumlah) "
        + "ORDER BY kode_barang) FROM detail_transaksi "
        + "WHERE transaksi_id = b.id) "
        + "ORDER BY a.id DESC";

    public DefaultTableModel getPasanganDuplikat() {

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return modelKosong();
            }

            return getPasanganDuplikat(conn);

        } catch (SQLException e) {
            System.out.println("Gagal mendeteksi duplikat: "
                + e.getMessage());
            return modelKosong();
        }
    }

    /**
     * Varian yang memakai koneksi pemanggil, sehingga pengujian dapat
     * menyiapkan data dalam satu transaksi lalu me-rollback-nya.
     */
    public DefaultTableModel getPasanganDuplikat(Connection conn)
            throws SQLException {

        DefaultTableModel model = modelKosong();

        try (PreparedStatement ps = conn.prepareStatement(SQL_PASANGAN);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id_a"),
                    rs.getString("no_a"),
                    rs.getInt("id_b"),
                    rs.getString("no_b"),
                    rs.getInt("beda"),
                    rs.getDouble("total")
                });
            }
        }

        return model;
    }

    private static DefaultTableModel modelKosong() {

        return new DefaultTableModel(
            new Object[]{"ID A", "No. A", "ID B", "No. B",
                "Selisih (detik)", "Total"},
            0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** Menandai kedua transaksi dan mencatat alasan pada jejak perubahan. */
    public boolean tandai(int idA, int idB, int penggunaId, String alasan) {

        if (alasan == null || alasan.trim().isEmpty()) {
            return false;
        }

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            conn.setAutoCommit(false);

            try {
                if (!tandai(conn, idA, idB, penggunaId, alasan)) {
                    conn.rollback();
                    return false;
                }

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Gagal menandai duplikat: "
                    + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Gagal menandai duplikat: "
                + e.getMessage());
            return false;
        }
    }

    /**
     * Inti penandaan tanpa commit, agar dapat dipakai dalam transaksi
     * pemanggil (termasuk pengujian yang di-rollback).
     */
    public boolean tandai(Connection conn, int idA, int idB,
            int penggunaId, String alasan) throws SQLException {

        if (alasan == null || alasan.trim().isEmpty() || idA == idB) {
            return false;
        }

        int[] ids = {idA, idB};

        for (int id : ids) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE transaksi SET status = 'diduga_duplikat' "
                    + "WHERE id = ? AND status = 'lunas'")) {
                ps.setInt(1, id);

                if (ps.executeUpdate() != 1) {
                    return false;
                }
            }
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO jejak_perubahan (pengguna_id, tabel, aksi, "
                + "nilai_lama, nilai_baru, alasan) "
                + "VALUES (?, 'transaksi', 'DUGAAN_DUPLIKAT', "
                + "'lunas', 'diduga_duplikat', ?)")) {
            ps.setInt(1, penggunaId);
            ps.setString(2, alasan.trim());
            ps.executeUpdate();
        }

        return true;
    }
}
