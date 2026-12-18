package service;

import koneksi.Koneksi;
import model.Barang;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.DefaultTableModel;

/**
 * Layanan data barang. Database (MariaDB) menjadi satu-satunya sumber
 * data; katalog lokal sudah dihapus.
 */
public class BarangService {

    private String pesanTerakhir = "";

    public BarangService() {
    }

    /** Pesan kegagalan terakhir untuk ditampilkan di form. */
    public String getPesanTerakhir() {
        return pesanTerakhir;
    }

    public DefaultTableModel getTabelBarang() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{
                "Kode", "Nama", "Kategori", "Satuan",
                "Harga Beli", "Harga Jual",
                "Stok", "Stok Minimum", "Aktif"
            }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column != 0;
            }
        };

        for (Barang barang : getSemuaBarang()) {

            model.addRow(new Object[]{
                barang.getKode(),
                barang.getNama(),
                barang.getKategori(),
                barang.getSatuan(),
                barang.getHargaBeli(),
                barang.getHargaJual(),
                barang.getStok(),
                barang.getStokMinimum(),
                barang.getAktif()
            });
        }

        return model;
    }

    public boolean updateBarang(
            String kode,
            String nama,
            String kategori,
            String satuan,
            double hargaBeli,
            double hargaJual,
            int stok,
            int stokMinimum,
            String aktif) {

        return updateBarang(kode, nama, kategori, satuan, hargaBeli,
                hargaJual, stok, stokMinimum, aktif, 1);
    }

    /**
     * Memperbarui barang dan mencatat pelakunya pada jejak perubahan.
     * Trigger tg_barang_au memakai @pengguna_id, sehingga variabel sesi
     * itu harus diisi sebelum UPDATE.
     */
    public boolean updateBarang(
            String kode,
            String nama,
            String kategori,
            String satuan,
            double hargaBeli,
            double hargaJual,
            int stok,
            int stokMinimum,
            String aktif,
            int penggunaId) {

        return updateBarang(kode, nama, kategori, satuan, hargaBeli,
                hargaJual, stok, stokMinimum, aktif, penggunaId, false);
    }

    /**
     * Memperbarui barang dengan pilihan otorisasi khusus pemilik.
     * Harga jual di bawah harga beli hanya boleh disimpan bila
     * otorisasiKhusus bernilai true.
     */
    public boolean updateBarang(
            String kode,
            String nama,
            String kategori,
            String satuan,
            double hargaBeli,
            double hargaJual,
            int stok,
            int stokMinimum,
            String aktif,
            int penggunaId,
            boolean otorisasiKhusus) {

        pesanTerakhir = "";

        if (!otorisasiKhusus && hargaJual < hargaBeli) {
            throw new IllegalArgumentException(
                "Harga jual tidak boleh lebih rendah dari harga beli "
                + "tanpa persetujuan pemilik!"
            );
        }

        String sql = "UPDATE barang SET nama=?, kategori=?, satuan=?, "
                + "harga_beli=?, harga_jual=?, stok=?, "
                + "stok_minimum=?, aktif=? WHERE kode=?";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            try (PreparedStatement aktor = conn.prepareStatement(
                    "SET @pengguna_id = ?, @alasan_ubah = ?")) {
                aktor.setInt(1, penggunaId);
                aktor.setString(2, "Perubahan data barang");
                aktor.execute();
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setString(1, nama);
                ps.setString(2, kategori);
                ps.setString(3, satuan);
                ps.setDouble(4, hargaBeli);
                ps.setDouble(5, hargaJual);
                ps.setInt(6, stok);
                ps.setInt(7, stokMinimum);
                ps.setInt(8, aktifAngka(aktif));
                ps.setString(9, kode);

                return ps.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            pesanTerakhir = "Gagal update barang: " + e.getMessage();
            System.out.println(pesanTerakhir);
            return false;
        }
    }

    public boolean tambahBarang(
            String kode,
            String nama,
            String kategori,
            String satuan,
            double hargaBeli,
            double hargaJual,
            int stok,
            int stokMinimum,
            String aktif) {

        pesanTerakhir = "";

        if (kode == null || kode.trim().isEmpty()) {
            pesanTerakhir = "Kode barcode wajib diisi.";
            return false;
        }

        if (nama == null || nama.trim().isEmpty()) {
            pesanTerakhir = "Nama barang wajib diisi.";
            return false;
        }

        if (hargaBeli < 0 || hargaJual < 0 || stok < 0 || stokMinimum < 0) {
            pesanTerakhir = "Harga dan stok tidak boleh negatif.";
            return false;
        }

        if (hargaJual < hargaBeli) {
            throw new IllegalArgumentException(
                "Harga jual tidak boleh lebih rendah dari harga beli "
                + "tanpa persetujuan pemilik!"
            );
        }

        String kodeBersih = kode.trim();

        if (cariBarang(kodeBersih) != null) {
            pesanTerakhir = "Kode barcode sudah digunakan";
            return false;
        }

        String sql = "INSERT INTO barang "
                + "(kode, nama, kategori, satuan, harga_beli, "
                + "harga_jual, stok, stok_minimum, aktif) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                pesanTerakhir = "Koneksi database gagal.";
                return false;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setString(1, kodeBersih);
                ps.setString(2, nama.trim());
                ps.setString(3, kategori == null ? "" : kategori.trim());
                ps.setString(4, satuan == null ? "" : satuan.trim());
                ps.setDouble(5, hargaBeli);
                ps.setDouble(6, hargaJual);
                ps.setInt(7, stok);
                ps.setInt(8, stokMinimum);
                ps.setInt(9, aktifAngka(aktif));

                return ps.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            String pesan = e.getMessage() == null ? "" : e.getMessage();
            if (pesan.toLowerCase().contains("duplicate")
                    || pesan.toLowerCase().contains("primary")) {
                pesanTerakhir = "Kode barcode sudah digunakan";
            } else {
                pesanTerakhir = "Gagal tambah barang: " + pesan;
            }
            System.out.println(pesanTerakhir);
            return false;
        }
    }

    public List<Barang> getSemuaBarang() {

        List<Barang> daftarBarang = new ArrayList<>();

        String sql = "SELECT * FROM barang ORDER BY nama ASC";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return daftarBarang;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    daftarBarang.add(keBarang(rs));
                }
            }

        } catch (Exception e) {
            System.out.println(
                "Gagal mengambil data barang: " + e.getMessage()
            );
        }

        return daftarBarang;
    }

    public Barang cariBarang(String kode) {

        if (kode == null || kode.trim().isEmpty()) {
            return null;
        }

        String sql = "SELECT * FROM barang WHERE kode = ?";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn != null) {

                try (PreparedStatement ps =
                        conn.prepareStatement(sql)) {

                    ps.setString(1, kode.trim());

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return keBarang(rs);
                        }
                    }
                }
            }

        } catch (Exception e) {
            System.out.println(
                "Gagal mencari barang: " + e.getMessage()
            );
        }

        return null;
    }

    private Barang keBarang(ResultSet rs) throws SQLException {

        Barang barang = new Barang(
            rs.getString("kode"),
            rs.getString("nama"),
            rs.getString("kategori"),
            rs.getString("satuan"),
            rs.getDouble("harga_beli"),
            rs.getDouble("harga_jual"),
            rs.getInt("stok"),
            rs.getInt("stok_minimum")
        );

        // Kolom aktif di database bertipe tinyint (1 = dijual, 0 = nonaktif).
        String aktifDb = rs.getString("aktif");

        if ("0".equals(aktifDb) || "nonaktif".equals(aktifDb)) {
            barang.setAktif("nonaktif");
        } else if (barang.getStok() <= 0) {
            barang.setAktif("habis");
        }

        return barang;
    }

    /** Mengubah status teks model menjadi angka kolom tinyint. */
    private int aktifAngka(String aktif) {
        return "0".equals(aktif) || "nonaktif".equals(aktif) ? 0 : 1;
    }

    /**
     * Mengajukan perubahan harga jual di bawah harga beli.
     * Hanya diajukan bila harga jual baru lebih rendah dari harga beli.
     * Mengembalikan true bila permintaan tersimpan.
     */
    public boolean ajukanPerubahanHarga(
            String kode,
            double hargaJualBaru,
            int diajukanOlehId,
            String alasan) {

        pesanTerakhir = "";

        if (kode == null || kode.trim().isEmpty()) {
            pesanTerakhir = "Kode barang wajib diisi.";
            return false;
        }

        Barang barang = cariBarang(kode.trim());

        if (barang == null) {
            pesanTerakhir = "Barang tidak ditemukan.";
            return false;
        }

        if (hargaJualBaru < 0) {
            pesanTerakhir = "Harga jual tidak boleh negatif.";
            return false;
        }

        String sql =
            "INSERT INTO permintaan_harga "
            + "(kode_barang, harga_beli, harga_jual_lama, "
            + "harga_jual_baru, diajukan_oleh, alasan) "
            + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, kode.trim());
                ps.setDouble(2, barang.getHargaBeli());
                ps.setDouble(3, barang.getHargaJual());
                ps.setDouble(4, hargaJualBaru);
                ps.setInt(5, diajukanOlehId);
                ps.setString(6, alasan);

                return ps.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            pesanTerakhir = "Gagal mengajukan perubahan harga: "
                + e.getMessage();
            System.out.println(pesanTerakhir);
            return false;
        }
    }

    /** ID permintaan harga menunggu yang cocok dengan kode dan harga baru. */
    public int getIdPermintaanHargaMenunggu(String kode,
            double hargaJualBaru) {

        DefaultTableModel model = getPermintaanHargaMenunggu();
        int id = -1;

        for (int i = 0; i < model.getRowCount(); i++) {
            String kodeBaris = String.valueOf(model.getValueAt(i, 1));
            double hargaBaris = ((Number) model.getValueAt(i, 5))
                .doubleValue();

            if (kode.equals(kodeBaris)
                    && Math.abs(hargaBaris - hargaJualBaru) < 0.01) {
                id = ((Number) model.getValueAt(i, 0)).intValue();
            }
        }

        return id;
    }

    /** Daftar permintaan harga yang masih menunggu persetujuan. */
    public DefaultTableModel getPermintaanHargaMenunggu() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{
                "ID", "Kode Barang", "Nama Barang", "Harga Beli",
                "Harga Jual Lama", "Harga Jual Baru", "Alasan"
            }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT p.id, p.kode_barang, b.nama, p.harga_beli, "
            + "p.harga_jual_lama, p.harga_jual_baru, p.alasan "
            + "FROM permintaan_harga p "
            + "JOIN barang b ON b.kode = p.kode_barang "
            + "WHERE p.status = 'menunggu' ORDER BY p.id";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return model;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("kode_barang"),
                        rs.getString("nama"),
                        rs.getDouble("harga_beli"),
                        rs.getDouble("harga_jual_lama"),
                        rs.getDouble("harga_jual_baru"),
                        rs.getString("alasan")
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println(
                "Gagal memuat permintaan harga: " + e.getMessage());
        }

        return model;
    }

    /** Menyetujui permintaan harga: menerapkan harga jual baru. */
    public boolean setujuiPerubahanHarga(
            int permintaanId, int disetujuiOlehId) {

        String select =
            "SELECT kode_barang, harga_jual_baru, status "
            + "FROM permintaan_harga WHERE id = ?";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            String kodeBarang;
            double hargaJualBaru;
            String status;

            try (PreparedStatement ps = conn.prepareStatement(select)) {
                ps.setInt(1, permintaanId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return false;
                    }
                    kodeBarang = rs.getString("kode_barang");
                    hargaJualBaru = rs.getDouble("harga_jual_baru");
                    status = rs.getString("status");
                }
            }

            if (!"menunggu".equals(status)) {
                return false;
            }

            conn.setAutoCommit(false);

            try {
                String updateBarang =
                    "UPDATE barang SET harga_jual = ? WHERE kode = ?";

                try (PreparedStatement ps =
                        conn.prepareStatement(updateBarang)) {
                    ps.setDouble(1, hargaJualBaru);
                    ps.setString(2, kodeBarang);

                    if (ps.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
                }

                String updatePermintaan =
                    "UPDATE permintaan_harga "
                    + "SET status = 'disetujui', "
                    + "disetujui_oleh = ? "
                    + "WHERE id = ? AND status = 'menunggu'";

                try (PreparedStatement ps =
                        conn.prepareStatement(updatePermintaan)) {
                    ps.setInt(1, disetujuiOlehId);
                    ps.setInt(2, permintaanId);

                    if (ps.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
                }

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.out.println(
                    "Gagal menyetujui perubahan harga: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println(
                "Gagal menyetujui perubahan harga: " + e.getMessage());
            return false;
        }
    }

    /** Menolak permintaan perubahan harga. */
    public boolean tolakPerubahanHarga(
            int permintaanId, int disetujuiOlehId) {

        String sql =
            "UPDATE permintaan_harga "
            + "SET status = 'ditolak', disetujui_oleh = ? "
            + "WHERE id = ? AND status = 'menunggu'";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, disetujuiOlehId);
                ps.setInt(2, permintaanId);
                return ps.executeUpdate() == 1;
            }

        } catch (SQLException e) {
            System.out.println(
                "Gagal menolak perubahan harga: " + e.getMessage());
            return false;
        }
    }
}
