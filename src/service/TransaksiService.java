package service;

import koneksi.Koneksi;
import model.Transaksi;
import model.DetailTransaksi;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import javax.swing.table.DefaultTableModel;

public class TransaksiService {

    private final PenyimpananLokal penyimpanan;

    public TransaksiService() {
        this(new PenyimpananLokal());
    }

    public TransaksiService(PenyimpananLokal penyimpanan) {
        this.penyimpanan = penyimpanan;
    }

    /**
     * Riwayat transaksi lokal kasir beserta status pengiriman
     * (Menunggu kirim / Terkirim).
     */
    public DefaultTableModel getRiwayatTransaksi() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{
                "No. Transaksi",
                "Waktu",
                "Kasir",
                "Subtotal",
                "Diskon",
                "Total",
                "Metode",
                "Status",
                "Status Kirim"
            }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        List<Map<String, Object>> daftar =
            penyimpanan.semuaTransaksi();

        for (int i = daftar.size() - 1; i >= 0; i--) {

            Map<String, Object> baris = daftar.get(i);

            model.addRow(new Object[]{
                PenyimpananLokal.teks(baris, "no"),
                PenyimpananLokal.teks(baris, "waktu"),
                PenyimpananLokal.teks(baris, "kasir"),
                PenyimpananLokal.angka(baris, "subtotal"),
                PenyimpananLokal.angka(baris, "diskon"),
                PenyimpananLokal.angka(baris, "total"),
                PenyimpananLokal.teks(baris, "metode"),
                statusTampil(baris),
                "TERKIRIM".equals(
                    PenyimpananLokal.teks(baris, "statusKirim"))
                    ? "Terkirim"
                    : "Menunggu kirim"
            });
        }

        return model;
    }

    /** Status transaksi; data lama tanpa status dianggap lunas. */
    private static String statusTampil(Map<String, Object> baris) {

        String status = PenyimpananLokal.teks(baris, "status");

        if (status.isEmpty() || Transaksi.STATUS_LUNAS.equals(status)) {
            return "Lunas";
        }

        return "Belum lunas";
    }

    /**
     * Menghapus transaksi lokal berdasarkan nomor transaksinya.
     * Hanya transaksi yang belum lunas yang boleh dihapus.
     *
     * @return false bila transaksi tidak ditemukan.
     * @throws IllegalStateException bila transaksi sudah lunas.
     */
    public boolean hapusTransaksi(String noTransaksi) {

        for (Map<String, Object> baris
                : penyimpanan.semuaTransaksi()) {

            if (!noTransaksi.equals(
                    PenyimpananLokal.teks(baris, "no"))) {
                continue;
            }

            String status = PenyimpananLokal.teks(baris, "status");

            if (status.isEmpty()
                    || Transaksi.STATUS_LUNAS.equals(status)) {
                throw new IllegalStateException(
                    "Transaksi yang sudah lunas tidak boleh dihapus. "
                    + "Koreksi hanya melalui retur."
                );
            }

            return penyimpanan.hapusTransaksi(
                PenyimpananLokal.teks(baris, "kunci"));
        }

        return false;
    }

    /**
     * Menyimpan transaksi ke database (best effort).
     * Transaksi sudah lebih dulu tersimpan di penyimpanan lokal,
     * sehingga kegagalan database tidak membatalkan penjualan.
     */
    public boolean simpanTransaksi(
            Transaksi transaksi,
            int shiftId,
            String metodeBayar,
            double nominalBayar,
            String kunciIdempoten) {

        return simpanTransaksi(transaksi, shiftId, metodeBayar,
                nominalBayar, kunciIdempoten, "");
    }

    /**
     * Menyimpan transaksi ke database beserta nomor referensi QRIS/transfer.
     */
    public boolean simpanTransaksi(
            Transaksi transaksi,
            int shiftId,
            String metodeBayar,
            double nominalBayar,
            String kunciIdempoten,
            String nomorReferensi) {

        if (transaksi == null) {
            return false;
        }

        if (transaksi.getDaftarBarang() == null
                || transaksi.getDaftarBarang().isEmpty()) {
            return false;
        }

        if (kunciIdempoten == null
                || kunciIdempoten.trim().isEmpty()) {
            return false;
        }

        if (transaksi.getNoTransaksi() == null
                || transaksi.getNoTransaksi().trim().isEmpty()) {
            return false;
        }

        if (metodeBayar == null
                || (!metodeBayar.equals("tunai")
                && !metodeBayar.equals("qris")
                && !metodeBayar.equals("transfer"))) {
            return false;
        }

        if (nominalBayar < 0) {
            return false;
        }

        double subtotal = transaksi.hitungSubtotal();
        double diskon = transaksi.hitungDiskon();
        double total = transaksi.hitungTotal();

        if (nominalBayar < total) {
            return false;
        }

        double kembalian = metodeBayar.equals("tunai")
                ? nominalBayar - total : 0;

        String sqlCekIdempoten =
            "SELECT id FROM transaksi WHERE kunci_idempoten = ?";

        String sqlShift =
            "SELECT id FROM shift "
            + "WHERE id = ? "
            + "AND waktu_tutup IS NULL "
            + "AND terkunci = 0 FOR UPDATE";

        String sqlTransaksi =
            "INSERT INTO transaksi "
            + "(no_transaksi, kunci_idempoten, shift_id, waktu, "
            + "subtotal, diskon, total, metode_bayar, "
            + "referensi, nomor_referensi, "
            + "nominal_bayar, kembalian, status) "
            + "VALUES (?, ?, ?, NOW(), ?, ?, ?, ?, ?, ?, ?, ?, 'lunas')";

        String sqlDetail =
            "INSERT INTO detail_transaksi "
            + "(transaksi_id, kode_barang, jumlah, "
            + "harga_satuan, harga_beli) "
            + "VALUES (?, ?, ?, ?, ?)";

        // Stok dikurangi di sini karena tidak ada trigger pengurang stok.
        String sqlStok =
            "UPDATE barang SET stok = stok - ? "
            + "WHERE kode = ? AND stok >= ? AND aktif = 1";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return false;
            }

            conn.setAutoCommit(false);

            try {

                try (PreparedStatement ps =
                        conn.prepareStatement(sqlCekIdempoten)) {

                    ps.setString(1, kunciIdempoten);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            conn.rollback();
                            return true;
                        }
                    }
                }

                try (PreparedStatement ps =
                        conn.prepareStatement(sqlShift)) {

                    ps.setInt(1, shiftId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }
                    }
                }

                int transaksiId;

                try (PreparedStatement ps =
                        conn.prepareStatement(
                            sqlTransaksi,
                            PreparedStatement.RETURN_GENERATED_KEYS
                        )) {

                    ps.setString(1, transaksi.getNoTransaksi());
                    ps.setString(2, kunciIdempoten);
                    ps.setInt(3, shiftId);
                    ps.setDouble(4, subtotal);
                    ps.setDouble(5, diskon);
                    ps.setDouble(6, total);
                    ps.setString(7, metodeBayar);

                    String referensi = nomorReferensi == null
                        ? "" : nomorReferensi.trim();
                    if (referensi.isEmpty()) {
                        ps.setNull(8, java.sql.Types.VARCHAR);
                        ps.setNull(9, java.sql.Types.VARCHAR);
                    } else {
                        ps.setString(8, referensi);
                        ps.setString(9, referensi);
                    }

                    ps.setDouble(10, nominalBayar);
                    ps.setDouble(11, kembalian);

                    ps.executeUpdate();

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }

                        transaksiId = rs.getInt(1);
                    }
                }

                List<DetailTransaksi> daftar =
                        transaksi.getDaftarBarang();

                try (PreparedStatement detailPS =
                        conn.prepareStatement(sqlDetail)) {

                    for (DetailTransaksi detail : daftar) {

                        int jumlah = detail.getJumlah();

                        if (jumlah <= 0) {
                            conn.rollback();
                            return false;
                        }

                        detailPS.setInt(1, transaksiId);
                        detailPS.setString(2,
                                detail.getBarang().getKode());
                        detailPS.setInt(3, jumlah);
                        detailPS.setDouble(4,
                                detail.getBarang().getHargaJual());
                        detailPS.setDouble(5,
                                detail.getBarang().getHargaBeli());

                        detailPS.executeUpdate();
                    }
                }

                try (PreparedStatement stokPS =
                        conn.prepareStatement(sqlStok)) {

                    for (DetailTransaksi detail : daftar) {

                        int jumlah = detail.getJumlah();
                        String kode = detail.getBarang().getKode();

                        stokPS.setInt(1, jumlah);
                        stokPS.setString(2, kode);
                        stokPS.setInt(3, jumlah);

                        if (stokPS.executeUpdate() != 1) {
                            conn.rollback();
                            System.out.println(
                                "Transaksi tetap tersimpan lokal. "
                                + "Stok " + kode + " tidak mencukupi."
                            );
                            return false;
                        }
                    }
                }

                conn.commit();

                return true;

            } catch (SQLException e) {

                conn.rollback();

                // kunci idempoten sudah ada -> perlakukan sebagai sukses
                if (e.getMessage() != null
                        && e.getMessage().toLowerCase()
                            .contains("duplicate")) {
                    return true;
                }

                System.out.println(
                    "Transaksi tetap tersimpan lokal. "
                    + "Database: " + e.getMessage()
                );

                return false;

            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {

            System.out.println(
                "Kesalahan database: " + e.getMessage()
            );

            return false;
        }
    }
}
