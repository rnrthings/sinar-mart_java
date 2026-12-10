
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

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            return simpanRetur(conn, retur);

        } catch (SQLException e) {
            System.out.println(
                "Gagal menyimpan retur: " + e.getMessage()
            );
            return false;
        }
    }

    /**
     * Varian yang memakai koneksi pemanggil, sehingga data uji dan retur
     * dapat disimpan dalam satu transaksi lalu di-rollback oleh pengujian.
     */
    public boolean simpanRetur(Connection conn, Retur retur)
            throws SQLException {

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
            "alasan, tindakan, layak_jual, status, diajukan_pada) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, 'menunggu', NOW())";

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
     * Menyetujui retur tanpa menentukan barang pengganti. Untuk retur
     * tukar barang, pengganti default adalah barang yang sama dengan
     * jumlah yang sama.
     */
    public boolean setujuiRetur(int returId, int disetujuiOlehId) {
        return setujuiRetur(returId, disetujuiOlehId, null, 0);
    }

    /**
     * Menyetujui retur dan memproses dampaknya secara transaksional:
     * - stok bertambah hanya jika barang layak jual;
     * - barang tidak layak jual dicatat sebagai kerugian;
     * - uang kembali dihitung dari harga jual dikurangi proporsi diskon;
     * - tukar barang mengurangi stok barang pengganti.
     */
    public boolean setujuiRetur(int returId, int disetujuiOlehId,
            String kodePengganti, int jumlahPengganti) {

        String select =
            "SELECT r.kode_barang, r.jumlah, r.tindakan, r.layak_jual, "
            + "r.status, r.alasan, dt.harga_satuan, dt.harga_beli, "
            + "t.subtotal, t.diskon "
            + "FROM retur r "
            + "JOIN transaksi t ON t.id = r.transaksi_id "
            + "JOIN detail_transaksi dt "
            + "ON dt.transaksi_id = r.transaksi_id "
            + "AND dt.kode_barang = r.kode_barang "
            + "WHERE r.id = ? FOR UPDATE";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            conn.setAutoCommit(false);

            try {
                String kodeBarang;
                String tindakan;
                String alasan;
                int jumlah;
                boolean layakJual;
                double hargaSatuan;
                double hargaBeli;
                double subtotal;
                double diskon;

                try (PreparedStatement ps = conn.prepareStatement(select)) {
                    ps.setInt(1, returId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }

                        if (!"menunggu".equals(rs.getString("status"))) {
                            conn.rollback();
                            return false;
                        }

                        kodeBarang = rs.getString("kode_barang");
                        jumlah = rs.getInt("jumlah");
                        tindakan = rs.getString("tindakan");
                        layakJual = rs.getBoolean("layak_jual");
                        alasan = rs.getString("alasan");
                        hargaSatuan = rs.getDouble("harga_satuan");
                        hargaBeli = rs.getDouble("harga_beli");
                        subtotal = rs.getDouble("subtotal");
                        diskon = rs.getDouble("diskon");
                    }
                }

                boolean tukarBarang = "tukar_barang".equals(tindakan);
                String kodeGanti = kodeBarang;
                int jumlahGanti = jumlah;

                if (tukarBarang) {
                    if (kodePengganti != null
                            && !kodePengganti.trim().isEmpty()) {
                        kodeGanti = kodePengganti.trim();
                    }
                    if (jumlahPengganti > 0) {
                        jumlahGanti = jumlahPengganti;
                    }
                }

                double nominalKembali = 0;

                if (!tukarBarang) {
                    double nilaiJual = hargaSatuan * jumlah;
                    double proporsi = subtotal > 0
                            ? nilaiJual / subtotal : 0;
                    double potonganDiskon = diskon * proporsi;
                    nominalKembali = Math.max(0,
                            Math.round((nilaiJual - potonganDiskon)
                                    * 100.0) / 100.0);
                }

                if (layakJual) {
                    String updateStok =
                        "UPDATE barang SET stok = stok + ? "
                        + "WHERE kode = ?";

                    try (PreparedStatement ps =
                            conn.prepareStatement(updateStok)) {
                        ps.setInt(1, jumlah);
                        ps.setString(2, kodeBarang);

                        if (ps.executeUpdate() != 1) {
                            conn.rollback();
                            return false;
                        }
                    }
                }

                if (tukarBarang) {
                    String cekStok =
                        "SELECT stok FROM barang WHERE kode = ? FOR UPDATE";

                    try (PreparedStatement ps =
                            conn.prepareStatement(cekStok)) {
                        ps.setString(1, kodeGanti);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()
                                    || rs.getInt("stok") < jumlahGanti) {
                                conn.rollback();
                                return false;
                            }
                        }
                    }

                    String kurangiStok =
                        "UPDATE barang SET stok = stok - ? "
                        + "WHERE kode = ?";

                    try (PreparedStatement ps =
                            conn.prepareStatement(kurangiStok)) {
                        ps.setInt(1, jumlahGanti);
                        ps.setString(2, kodeGanti);

                        if (ps.executeUpdate() != 1) {
                            conn.rollback();
                            return false;
                        }
                    }
                }

                if (!layakJual) {
                    String insertKerugian =
                        "INSERT INTO kerugian "
                        + "(retur_id, kode_barang, jumlah, nilai, keterangan) "
                        + "VALUES (?, ?, ?, ?, ?)";

                    try (PreparedStatement ps =
                            conn.prepareStatement(insertKerugian)) {
                        ps.setInt(1, returId);
                        ps.setString(2, kodeBarang);
                        ps.setInt(3, jumlah);
                        ps.setDouble(4, hargaBeli * jumlah);
                        ps.setString(5, "Retur tidak layak jual: " + alasan);
                        ps.executeUpdate();
                    }
                }

                String updateRetur =
                    "UPDATE retur SET status = 'disetujui', "
                    + "disetujui_oleh = ?, nominal_kembali = ?, "
                    + "kode_pengganti = ?, jumlah_pengganti = ?, "
                    + "diproses_pada = NOW() "
                    + "WHERE id = ? AND status = 'menunggu'";

                try (PreparedStatement ps =
                        conn.prepareStatement(updateRetur)) {

                    ps.setInt(1, disetujuiOlehId);
                    ps.setDouble(2, nominalKembali);

                    if (tukarBarang) {
                        ps.setString(3, kodeGanti);
                        ps.setInt(4, jumlahGanti);
                    } else {
                        ps.setNull(3, java.sql.Types.VARCHAR);
                        ps.setNull(4, java.sql.Types.INTEGER);
                    }

                    ps.setInt(5, returId);

                    if (ps.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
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
