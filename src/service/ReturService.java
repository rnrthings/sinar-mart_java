
package service;

import koneksi.Koneksi;
import model.Retur;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import javax.swing.table.DefaultTableModel;

public class ReturService {

    public boolean simpanRetur(Retur retur) {

        String cekSQL =
            "SELECT dt.jumlah, " +
            "COALESCE((SELECT SUM(r.jumlah) " +
            "FROM retur r " +
            "WHERE r.transaksi_id = dt.transaksi_id " +
            "AND r.kode_barang = dt.kode_barang " +
            "AND r.status IN ('menunggu','disetujui')), 0) " +
            "AS jumlah_retur " +
            "FROM detail_transaksi dt " +
            "JOIN transaksi t ON t.id = dt.transaksi_id " +
            "WHERE dt.transaksi_id = ? " +
            "AND dt.kode_barang = ? " +
            "AND t.status = 'lunas' " +
            "AND t.waktu >= (NOW() - INTERVAL 2 DAY)";

        String insertSQL =
            "INSERT INTO retur " +
            "(no_retur, transaksi_id, kode_barang, jumlah, " +
            "alasan, tindakan, layak_jual, status) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, 'menunggu')";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            try (PreparedStatement cek =
                    conn.prepareStatement(cekSQL)) {

                cek.setInt(1, retur.getTransaksiId());
                cek.setString(2, retur.getKodeBarang());

                try (ResultSet rs = cek.executeQuery()) {

                    if (!rs.next()) {
                        System.out.println(
                            "Transaksi tidak ditemukan, belum lunas, "
                            + "atau sudah lewat 2 hari (batas retur)."
                        );
                        return false;
                    }

                    int jumlahBeli = rs.getInt("jumlah");
                    int jumlahSudahDiretur =
                        rs.getInt("jumlah_retur");

                    if (retur.getJumlah() <= 0 ||
                        retur.getJumlah() >
                        jumlahBeli - jumlahSudahDiretur) {

                        System.out.println(
                            "Jumlah retur melebihi jumlah pembelian!"
                        );
                        return false;
                    }
                }
            }

            try (PreparedStatement ps =
                    conn.prepareStatement(insertSQL)) {

                String noRetur =
                    "RET-" + UUID.randomUUID()
                    .toString().substring(0, 8).toUpperCase();

                ps.setString(1, noRetur);
                ps.setInt(2, retur.getTransaksiId());
                ps.setString(3, retur.getKodeBarang());
                ps.setInt(4, retur.getJumlah());
                ps.setString(5, retur.getAlasan());
                ps.setString(6, retur.getTindakan());
                ps.setBoolean(7, retur.isLayakJual());

                return ps.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            System.out.println(
                "Gagal menyimpan retur: " + e.getMessage()
            );
            return false;
        }
    }

    /** Daftar retur yang masih menunggu persetujuan. */
    public DefaultTableModel getReturMenunggu() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{
                "ID", "No. Retur", "No. Transaksi", "Kode Barang",
                "Nama Barang", "Jumlah", "Tindakan", "Layak Jual", "Alasan"
            }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT r.id, r.no_retur, t.no_transaksi, r.kode_barang, "
            + "b.nama, r.jumlah, r.tindakan, r.layak_jual, r.alasan "
            + "FROM retur r "
            + "JOIN transaksi t ON t.id = r.transaksi_id "
            + "JOIN barang b ON b.kode = r.kode_barang "
            + "WHERE r.status = 'menunggu' ORDER BY r.id";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return model;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_retur"),
                        rs.getString("no_transaksi"),
                        rs.getString("kode_barang"),
                        rs.getString("nama"),
                        rs.getInt("jumlah"),
                        rs.getString("tindakan"),
                        rs.getBoolean("layak_jual") ? "Ya" : "Tidak",
                        rs.getString("alasan")
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal memuat retur menunggu: " + e.getMessage());
        }

        return model;
    }

    /**
     * Menyetujui retur. Bila barang layak jual, stok dikembalikan.
     * Mengembalikan false bila retur tidak ditemukan atau sudah diproses.
     */
    public boolean setujuiRetur(int returId, int disetujuiOlehId) {

        String select =
            "SELECT kode_barang, jumlah, layak_jual, status "
            + "FROM retur WHERE id = ?";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            String kodeBarang;
            int jumlah;
            boolean layakJual;
            String status;

            try (PreparedStatement ps = conn.prepareStatement(select)) {
                ps.setInt(1, returId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return false;
                    }
                    kodeBarang = rs.getString("kode_barang");
                    jumlah = rs.getInt("jumlah");
                    layakJual = rs.getBoolean("layak_jual");
                    status = rs.getString("status");
                }
            }

            if (!"menunggu".equals(status)) {
                return false;
            }

            conn.setAutoCommit(false);

            try {
                String updateRetur =
                    "UPDATE retur SET status = 'disetujui', "
                    + "disetujui_oleh = ? "
                    + "WHERE id = ? AND status = 'menunggu'";

                try (PreparedStatement ps =
                        conn.prepareStatement(updateRetur)) {

                    ps.setInt(1, disetujuiOlehId);
                    ps.setInt(2, returId);

                    if (ps.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
                }

                if (layakJual) {
                    String updateStok =
                        "UPDATE barang SET stok = stok + ?, "
                        + "aktif = 'masih ada' WHERE kode = ?";

                    try (PreparedStatement ps =
                            conn.prepareStatement(updateStok)) {
                        ps.setInt(1, jumlah);
                        ps.setString(2, kodeBarang);
                        ps.executeUpdate();
                    }
                }

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Gagal menyetujui retur: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Gagal menyetujui retur: " + e.getMessage());
            return false;
        }
    }

    /** Menolak retur. Mengembalikan false bila sudah diproses. */
    public boolean tolakRetur(int returId, int disetujuiOlehId) {

        String sql =
            "UPDATE retur SET status = 'ditolak', "
            + "disetujui_oleh = ? "
            + "WHERE id = ? AND status = 'menunggu'";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, disetujuiOlehId);
                ps.setInt(2, returId);
                return ps.executeUpdate() == 1;
            }

        } catch (SQLException e) {
            System.out.println("Gagal menolak retur: " + e.getMessage());
            return false;
        }
    }
}
