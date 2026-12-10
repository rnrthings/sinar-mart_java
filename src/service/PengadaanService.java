package service;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.table.DefaultTableModel;

import koneksi.Koneksi;
import model.Barang;

/**
 * P2. Pengadaan barang masuk: pesanan pembelian (PO), penerimaan
 * barang baik/rusak, verifikasi pemilik, dan pembayaran/utang dagang.
 */
public class PengadaanService {

    private static final DateTimeFormatter TANGGAL =
        DateTimeFormatter.ofPattern("yyyyMMdd");

    // ---------------------------------------------------------------
    // Stok menipis & pesanan pembelian
    // ---------------------------------------------------------------

    public List<Barang> getStokMenipis() {

        List<Barang> hasil = new ArrayList<>();

        for (Barang barang : new BarangService().getSemuaBarang()) {
            if (barang.stokMenipis()) {
                hasil.add(barang);
            }
        }

        return hasil;
    }

    public DefaultTableModel getTabelStokMenipis() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Kode", "Nama", "Stok", "Minimum", "Saran Pesan"},
            0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Barang barang : getStokMenipis()) {
            int saran = Math.max(1,
                barang.getStokMinimum() * 2 - barang.getStok());
            model.addRow(new Object[]{
                barang.getKode(), barang.getNama(), barang.getStok(),
                barang.getStokMinimum(), saran
            });
        }

        return model;
    }

    public DefaultTableModel getTabelPemasok() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Pemasok"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return model;
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, nama FROM pemasok ORDER BY nama");
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id"), rs.getString("nama")
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal memuat pemasok: " + e.getMessage());
        }

        return model;
    }

    /**
     * Menerbitkan PO untuk satu barang di bawah stok minimum.
     * Mengembalikan nomor PO, atau null bila gagal.
     */
    public String buatPesanan(int pemasokId, String kodeBarang,
            int jumlah, int dibuatOleh) {

        if (kodeBarang == null || kodeBarang.trim().isEmpty()
                || jumlah <= 0) {
            return null;
        }

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return null;
            }

            conn.setAutoCommit(false);

            try {
                if (!adaPemasok(conn, pemasokId)) {
                    conn.rollback();
                    return null;
                }

                String noPo = nomorBerikutnya(conn,
                    LocalDate.now());

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO pesanan_pembelian "
                        + "(no_po, pemasok_id, status, dibuat_oleh) "
                        + "VALUES (?, ?, 'menunggu_penerimaan', ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, noPo);
                    ps.setInt(2, pemasokId);
                    ps.setInt(3, dibuatOleh);
                    ps.executeUpdate();

                    int pesananId;

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return null;
                        }
                        pesananId = rs.getInt(1);
                    }

                    try (PreparedStatement detail = conn.prepareStatement(
                            "INSERT INTO detail_pesanan "
                            + "(pesanan_id, kode_barang, jumlah) "
                            + "VALUES (?, ?, ?)")) {
                        detail.setInt(1, pesananId);
                        detail.setString(2, kodeBarang.trim());
                        detail.setInt(3, jumlah);
                        detail.executeUpdate();
                    }
                }

                conn.commit();
                return noPo;

            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Gagal membuat PO: " + e.getMessage());
                return null;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Gagal membuat PO: " + e.getMessage());
            return null;
        }
    }

    private boolean adaPemasok(Connection conn, int pemasokId)
            throws SQLException {

        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM pemasok WHERE id = ?")) {
            ps.setInt(1, pemasokId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private String nomorBerikutnya(Connection conn, LocalDate hari)
            throws SQLException {

        String awalan = "PO-" + hari.format(TANGGAL) + "-";

        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT no_po FROM pesanan_pembelian "
                + "WHERE no_po LIKE ? ORDER BY no_po DESC LIMIT 1")) {
            ps.setString(1, awalan + "%");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String no = rs.getString(1);
                    try {
                        int urut = Integer.parseInt(
                            no.substring(awalan.length()));
                        return awalan + String.format("%04d", urut + 1);
                    } catch (NumberFormatException e) {
                        // lanjut ke nomor 1
                    }
                }
            }
        }

        return awalan + "0001";
    }

    public DefaultTableModel getDaftarPesanan() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "No. PO", "Pemasok", "Barang",
                "Jumlah", "Status", "Dibuat"},
            0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT p.id, p.no_po, m.nama AS pemasok, d.kode_barang, "
            + "b.nama AS barang, d.jumlah, p.status, p.dibuat_pada "
            + "FROM pesanan_pembelian p "
            + "JOIN pemasok m ON m.id = p.pemasok_id "
            + "JOIN detail_pesanan d ON d.pesanan_id = p.id "
            + "JOIN barang b ON b.kode = d.kode_barang "
            + "ORDER BY p.id DESC";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return model;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_po"),
                        rs.getString("pemasok"),
                        rs.getString("barang"),
                        rs.getInt("jumlah"),
                        "menunggu_penerimaan".equals(rs.getString("status"))
                            ? "Menunggu Penerimaan" : "Diterima",
                        rs.getString("dibuat_pada")
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal memuat PO: " + e.getMessage());
        }

        return model;
    }

    // ---------------------------------------------------------------
    // Penerimaan barang
    // ---------------------------------------------------------------

    /**
     * Mencatat penerimaan fisik untuk sebuah PO. Hanya jumlah baik yang
     * menambah stok jual; barang rusak menunggu verifikasi pemilik.
     */
    public boolean terimaBarang(int pesananId, int jumlahBaik,
            int jumlahRusak, String statusBayar, String jatuhTempo,
            int diterimaOleh) {

        if (jumlahBaik < 0 || jumlahRusak < 0
                || jumlahBaik + jumlahRusak <= 0) {
            return false;
        }

        if (!"tunai".equals(statusBayar) && !"utang".equals(statusBayar)) {
            return false;
        }

        if ("utang".equals(statusBayar) && (jatuhTempo == null
                || jatuhTempo.trim().isEmpty())) {
            return false;
        }

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            conn.setAutoCommit(false);

            try {
                int pemasokId;
                String noPo;
                String kode;
                int dipesan;

                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT p.pemasok_id, p.no_po, d.kode_barang, "
                        + "d.jumlah FROM pesanan_pembelian p "
                        + "JOIN detail_pesanan d ON d.pesanan_id = p.id "
                        + "WHERE p.id = ? AND p.status = "
                        + "'menunggu_penerimaan' FOR UPDATE")) {

                    ps.setInt(1, pesananId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }
                        pemasokId = rs.getInt("pemasok_id");
                        noPo = rs.getString("no_po");
                        kode = rs.getString("kode_barang");
                        dipesan = rs.getInt("jumlah");
                    }
                }

                if (jumlahBaik + jumlahRusak > dipesan) {
                    conn.rollback();
                    return false;
                }

                int penerimaanId;
                String statusVerifikasi =
                    jumlahRusak > 0 ? "menunggu" : "disetujui";

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO penerimaan (no_faktur, pemasok_id, "
                        + "tanggal, status_verifikasi, status_bayar, "
                        + "jatuh_tempo, dibuat_oleh, pesanan_id) "
                        + "VALUES (?, ?, NOW(), ?, ?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, "FKT-" + noPo);
                    ps.setInt(2, pemasokId);
                    ps.setString(3, statusVerifikasi);
                    ps.setString(4, statusBayar);

                    if (jatuhTempo == null || jatuhTempo.trim().isEmpty()) {
                        ps.setNull(5, java.sql.Types.DATE);
                    } else {
                        ps.setDate(5, Date.valueOf(jatuhTempo.trim()));
                    }

                    ps.setInt(6, diterimaOleh);
                    ps.setInt(7, pesananId);
                    ps.executeUpdate();

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }
                        penerimaanId = rs.getInt(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO detail_penerimaan (penerimaan_id, "
                        + "kode_barang, jumlah_faktur, jumlah_baik, "
                        + "jumlah_rusak, catatan) "
                        + "VALUES (?, ?, ?, ?, ?, ?)")) {
                    ps.setInt(1, penerimaanId);
                    ps.setString(2, kode);
                    ps.setInt(3, jumlahBaik + jumlahRusak);
                    ps.setInt(4, jumlahBaik);
                    ps.setInt(5, jumlahRusak);
                    ps.setString(6, jumlahRusak > 0
                        ? "Barang rusak menunggu verifikasi pemilik"
                        : "Barang diterima lengkap");
                    ps.executeUpdate();
                }

                if (jumlahBaik > 0) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE barang SET stok = stok + ? "
                            + "WHERE kode = ?")) {
                        ps.setInt(1, jumlahBaik);
                        ps.setString(2, kode);

                        if (ps.executeUpdate() != 1) {
                            conn.rollback();
                            return false;
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE pesanan_pembelian SET status = 'diterima' "
                        + "WHERE id = ?")) {
                    ps.setInt(1, pesananId);
                    ps.executeUpdate();
                }

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Gagal menerima barang: "
                    + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Gagal menerima barang: " + e.getMessage());
            return false;
        }
    }

    public DefaultTableModel getTabelPenerimaan() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "No. Faktur", "Pemasok", "Barang",
                "Faktur", "Baik", "Rusak", "Verifikasi", "Bayar",
                "Jatuh Tempo"},
            0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT r.id, r.no_faktur, m.nama AS pemasok, dp.kode_barang, "
            + "b.nama AS barang, dp.jumlah_faktur, dp.jumlah_baik, "
            + "dp.jumlah_rusak, r.status_verifikasi, r.status_bayar, "
            + "r.jatuh_tempo FROM penerimaan r "
            + "JOIN pemasok m ON m.id = r.pemasok_id "
            + "JOIN detail_penerimaan dp ON dp.penerimaan_id = r.id "
            + "JOIN barang b ON b.kode = dp.kode_barang "
            + "ORDER BY r.id DESC";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return model;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_faktur"),
                        rs.getString("pemasok"),
                        rs.getString("barang"),
                        rs.getInt("jumlah_faktur"),
                        rs.getInt("jumlah_baik"),
                        rs.getInt("jumlah_rusak"),
                        rs.getString("status_verifikasi"),
                        rs.getString("status_bayar"),
                        rs.getObject("jatuh_tempo") == null
                            ? "-" : rs.getDate("jatuh_tempo").toString()
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal memuat penerimaan: "
                + e.getMessage());
        }

        return model;
    }

    /** Barang rusak yang masih menunggu keputusan pemilik. */
    public DefaultTableModel getPenerimaanMenunggu() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "No. Faktur", "Pemasok", "Barang",
                "Baik", "Rusak", "Status"},
            0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT r.id, r.no_faktur, m.nama AS pemasok, b.nama AS barang, "
            + "dp.jumlah_baik, dp.jumlah_rusak, r.status_verifikasi "
            + "FROM penerimaan r "
            + "JOIN pemasok m ON m.id = r.pemasok_id "
            + "JOIN detail_penerimaan dp ON dp.penerimaan_id = r.id "
            + "WHERE r.status_verifikasi = 'menunggu' "
            + "AND dp.jumlah_rusak > 0 ORDER BY r.id";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return model;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_faktur"),
                        rs.getString("pemasok"),
                        rs.getString("barang"),
                        rs.getInt("jumlah_baik"),
                        rs.getInt("jumlah_rusak"),
                        rs.getString("status_verifikasi")
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal memuat penerimaan menunggu: "
                + e.getMessage());
        }

        return model;
    }

    /**
     * Keputusan pemilik atas barang rusak. Bila disetujui, barang rusak
     * masuk daftar klaim/retur pemasok dan tidak menambah stok jual.
     */
    public boolean verifikasiPenerimaan(int penerimaanId, int pemilikId,
            boolean setujui) {

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            conn.setAutoCommit(false);

            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE penerimaan SET status_verifikasi = ?, "
                        + "diverifikasi_oleh = ? "
                        + "WHERE id = ? AND status_verifikasi = 'menunggu'")) {
                    ps.setString(1, setujui ? "disetujui" : "ditolak");
                    ps.setInt(2, pemilikId);
                    ps.setInt(3, penerimaanId);

                    if (ps.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
                }

                if (setujui) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE detail_penerimaan SET klaim_pemasok = 1 "
                            + "WHERE penerimaan_id = ? "
                            + "AND jumlah_rusak > 0")) {
                        ps.setInt(1, penerimaanId);
                        ps.executeUpdate();
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO jejak_perubahan (pengguna_id, tabel, "
                        + "aksi, nilai_lama, nilai_baru, alasan) "
                        + "VALUES (?, 'penerimaan', 'VERIFIKASI', "
                        + "'menunggu', ?, ?)")) {
                    ps.setInt(1, pemilikId);
                    ps.setString(2, setujui ? "disetujui" : "ditolak");
                    ps.setString(3, setujui
                        ? "Barang rusak diklaim ke pemasok"
                        : "Barang rusak tidak diklaim");
                    ps.executeUpdate();
                }

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Gagal verifikasi penerimaan: "
                    + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Gagal verifikasi penerimaan: "
                + e.getMessage());
            return false;
        }
    }

    /** Daftar retur/klaim ke pemasok dari barang rusak yang disetujui. */
    public DefaultTableModel getKlaimPemasok() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"No. Faktur", "Pemasok", "Barang",
                "Jumlah Rusak", "Status"},
            0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT r.no_faktur, m.nama AS pemasok, b.nama AS barang, "
            + "dp.jumlah_rusak, r.status_verifikasi "
            + "FROM detail_penerimaan dp "
            + "JOIN penerimaan r ON r.id = dp.penerimaan_id "
            + "JOIN pemasok m ON m.id = r.pemasok_id "
            + "JOIN barang b ON b.kode = dp.kode_barang "
            + "WHERE dp.klaim_pemasok = 1 ORDER BY r.id";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return model;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getString("no_faktur"),
                        rs.getString("pemasok"),
                        rs.getString("barang"),
                        rs.getInt("jumlah_rusak"),
                        rs.getString("status_verifikasi")
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal memuat klaim pemasok: "
                + e.getMessage());
        }

        return model;
    }

    // ---------------------------------------------------------------
    // Pembayaran pengadaan (tunai / utang dagang)
    // ---------------------------------------------------------------

    public boolean catatPembayaran(int penerimaanId, String metode,
            double jumlah, String jatuhTempo, int dicatatOleh) {

        if (!"tunai".equals(metode) && !"utang".equals(metode)) {
            return false;
        }

        if (jumlah <= 0) {
            return false;
        }

        if ("utang".equals(metode) && (jatuhTempo == null
                || jatuhTempo.trim().isEmpty())) {
            return false;
        }

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            conn.setAutoCommit(false);

            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO pembayaran_pengadaan (penerimaan_id, "
                        + "metode, jumlah, jatuh_tempo, status, "
                        + "dibayar_pada, dicatat_oleh) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {

                    ps.setInt(1, penerimaanId);
                    ps.setString(2, metode);
                    ps.setDouble(3, jumlah);

                    if (jatuhTempo == null || jatuhTempo.trim().isEmpty()) {
                        ps.setNull(4, java.sql.Types.DATE);
                    } else {
                        ps.setDate(4, Date.valueOf(jatuhTempo.trim()));
                    }

                    ps.setString(5, "tunai".equals(metode)
                        ? "lunas" : "belum_lunas");

                    if ("tunai".equals(metode)) {
                        ps.setTimestamp(6,
                            new java.sql.Timestamp(System.currentTimeMillis()));
                    } else {
                        ps.setNull(6, java.sql.Types.TIMESTAMP);
                    }

                    ps.setInt(7, dicatatOleh);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE penerimaan SET status_bayar = ?, "
                        + "jatuh_tempo = ? WHERE id = ?")) {
                    ps.setString(1, metode);

                    if (jatuhTempo == null || jatuhTempo.trim().isEmpty()) {
                        ps.setNull(2, java.sql.Types.DATE);
                    } else {
                        ps.setDate(2, Date.valueOf(jatuhTempo.trim()));
                    }

                    ps.setInt(3, penerimaanId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO jejak_perubahan (pengguna_id, tabel, "
                        + "aksi, nilai_lama, nilai_baru, alasan) "
                        + "VALUES (?, 'penerimaan', 'BAYAR_PENGADAAN', "
                        + "'belum dibayar', ?, ?)")) {
                    ps.setInt(1, dicatatOleh);
                    ps.setString(2, metode + " " + jumlah);
                    ps.setString(3, "utang".equals(metode)
                        ? "Utang dagang jatuh tempo " + jatuhTempo
                        : "Pembayaran tunai");
                    ps.executeUpdate();
                }

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Gagal mencatat pembayaran: "
                    + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Gagal mencatat pembayaran: "
                + e.getMessage());
            return false;
        }
    }

    public DefaultTableModel getTabelPembayaran() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "No. Faktur", "Metode", "Jumlah",
                "Jatuh Tempo", "Status"},
            0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT p.id, r.no_faktur, p.metode, p.jumlah, p.jatuh_tempo, "
            + "p.status FROM pembayaran_pengadaan p "
            + "JOIN penerimaan r ON r.id = p.penerimaan_id "
            + "ORDER BY p.id DESC";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return model;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_faktur"),
                        rs.getString("metode"),
                        rs.getDouble("jumlah"),
                        rs.getObject("jatuh_tempo") == null
                            ? "-" : rs.getDate("jatuh_tempo").toString(),
                        "lunas".equals(rs.getString("status"))
                            ? "Lunas" : "Belum lunas"
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal memuat pembayaran: "
                + e.getMessage());
        }

        return model;
    }

    /** Melunasi utang dagang dan mencatat jejak perubahannya. */
    public boolean lunasiPembayaran(int pembayaranId, int penggunaId) {

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            conn.setAutoCommit(false);

            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE pembayaran_pengadaan SET status = 'lunas', "
                        + "dibayar_pada = NOW() "
                        + "WHERE id = ? AND status = 'belum_lunas'")) {
                    ps.setInt(1, pembayaranId);

                    if (ps.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO jejak_perubahan (pengguna_id, tabel, "
                        + "aksi, nilai_lama, nilai_baru, alasan) "
                        + "VALUES (?, 'pembayaran_pengadaan', "
                        + "'PELUNASAN', 'belum_lunas', 'lunas', ?)")) {
                    ps.setInt(1, penggunaId);
                    ps.setString(2, "Utang dagang dilunasi");
                    ps.executeUpdate();
                }

                conn.commit();
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Gagal melunasi pembayaran: "
                    + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Gagal melunasi pembayaran: "
                + e.getMessage());
            return false;
        }
    }

    /** Daftar utang dagang beserta jatuh tempo untuk halaman pemilik. */
    public DefaultTableModel getUtangDagang() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "No. Faktur", "Pemasok", "Jumlah",
                "Jatuh Tempo", "Hari Tersisa"},
            0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT p.id, r.no_faktur, m.nama AS pemasok, p.jumlah, "
            + "p.jatuh_tempo, DATEDIFF(p.jatuh_tempo, CURDATE()) AS sisa "
            + "FROM pembayaran_pengadaan p "
            + "JOIN penerimaan r ON r.id = p.penerimaan_id "
            + "JOIN pemasok m ON m.id = r.pemasok_id "
            + "WHERE p.status = 'belum_lunas' "
            + "ORDER BY p.jatuh_tempo";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return model;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_faktur"),
                        rs.getString("pemasok"),
                        rs.getDouble("jumlah"),
                        rs.getObject("jatuh_tempo") == null
                            ? "-" : rs.getDate("jatuh_tempo").toString(),
                        rs.getObject("sisa") == null
                            ? "-" : rs.getInt("sisa") + " hari"
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal memuat utang dagang: "
                + e.getMessage());
        }

        return model;
    }
}
