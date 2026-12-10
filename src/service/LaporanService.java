package service;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.table.DefaultTableModel;

import koneksi.Koneksi;
import model.Barang;

/**
 * P6. Laporan penjualan berkala, laba kotor per barang, komposisi
 * metode bayar, dan daftar stok menipis. Hanya untuk pemilik.
 */
public class LaporanService {

    private static final DateTimeFormatter TANGGAL =
        DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public LocalDate hariIni() {
        return LocalDate.now();
    }

    public Map<String, Object> ringkasan(LocalDate dari, LocalDate sampai) {

        Map<String, Object> hasil = new LinkedHashMap<>();
        hasil.put("omzet", 0.0);
        hasil.put("jumlah", 0);
        hasil.put("tunai", 0.0);
        hasil.put("qris", 0.0);
        hasil.put("transfer", 0.0);

        String sql =
            "SELECT COUNT(*) AS jumlah, "
            + "COALESCE(SUM(total), 0) AS omzet, "
            + "COALESCE(SUM(CASE WHEN metode_bayar = 'tunai' "
            + "THEN total ELSE 0 END), 0) AS tunai, "
            + "COALESCE(SUM(CASE WHEN metode_bayar = 'qris' "
            + "THEN total ELSE 0 END), 0) AS qris, "
            + "COALESCE(SUM(CASE WHEN metode_bayar = 'transfer' "
            + "THEN total ELSE 0 END), 0) AS transfer "
            + "FROM transaksi WHERE status = 'lunas' "
            + "AND DATE(waktu) BETWEEN ? AND ?";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return hasil;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(dari));
                ps.setDate(2, Date.valueOf(sampai));

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        hasil.put("jumlah", rs.getInt("jumlah"));
                        hasil.put("omzet", rs.getDouble("omzet"));
                        hasil.put("tunai", rs.getDouble("tunai"));
                        hasil.put("qris", rs.getDouble("qris"));
                        hasil.put("transfer", rs.getDouble("transfer"));
                    }
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal memuat ringkasan: "
                + e.getMessage());
        }

        return hasil;
    }

    /** Produk terjual beserta omzet dan laba kotor. */
    public DefaultTableModel getProdukTerjual(LocalDate dari,
            LocalDate sampai) {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Kode", "Nama Barang", "Qty", "Omzet",
                "Laba Kotor"},
            0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String sql =
            "SELECT dt.kode_barang, b.nama, SUM(dt.jumlah) AS qty, "
            + "SUM(dt.jumlah * dt.harga_satuan) AS omzet, "
            + "SUM(dt.jumlah * (dt.harga_satuan - dt.harga_beli)) AS laba "
            + "FROM detail_transaksi dt "
            + "JOIN transaksi t ON t.id = dt.transaksi_id "
            + "JOIN barang b ON b.kode = dt.kode_barang "
            + "WHERE t.status = 'lunas' AND DATE(t.waktu) BETWEEN ? AND ? "
            + "GROUP BY dt.kode_barang, b.nama "
            + "ORDER BY qty DESC, omzet DESC";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return model;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(dari));
                ps.setDate(2, Date.valueOf(sampai));

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        model.addRow(new Object[]{
                            rs.getString("kode_barang"),
                            rs.getString("nama"),
                            rs.getInt("qty"),
                            rs.getDouble("omzet"),
                            rs.getDouble("laba")
                        });
                    }
                }
            }

        } catch (SQLException e) {
            System.out.println("Gagal memuat produk terjual: "
                + e.getMessage());
        }

        return model;
    }

    public DefaultTableModel getStokMenipis() {

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Kode", "Nama", "Stok", "Minimum"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Barang barang : new BarangService().getSemuaBarang()) {
            if (barang.stokMenipis()) {
                model.addRow(new Object[]{
                    barang.getKode(), barang.getNama(),
                    barang.getStok(), barang.getStokMinimum()
                });
            }
        }

        return model;
    }

    /** Teks laporan siap cetak/simpan. */
    public String buatTeks(LocalDate dari, LocalDate sampai) {

        Map<String, Object> rekap = ringkasan(dari, sampai);
        DefaultTableModel produk = getProdukTerjual(dari, sampai);
        DefaultTableModel menipis = getStokMenipis();

        StringBuilder sb = new StringBuilder();

        sb.append("LAPORAN PENJUALAN SINAR MART\n");
        sb.append("Periode: ").append(dari.format(TANGGAL))
          .append(" s.d. ").append(sampai.format(TANGGAL)).append("\n\n");

        sb.append("Omzet          : ").append(rekap.get("omzet")).append('\n');
        sb.append("Jumlah transaksi: ").append(rekap.get("jumlah"))
          .append('\n');
        sb.append("Tunai          : ").append(rekap.get("tunai")).append('\n');
        sb.append("QRIS           : ").append(rekap.get("qris")).append('\n');
        sb.append("Transfer       : ").append(rekap.get("transfer"))
          .append("\n\n");

        sb.append("PRODUK TERJUAL & LABA KOTOR\n");

        double totalLaba = 0;

        for (int i = 0; i < produk.getRowCount(); i++) {
            double laba = ((Number) produk.getValueAt(i, 4)).doubleValue();
            totalLaba += laba;

            sb.append(produk.getValueAt(i, 0)).append(" | ")
              .append(produk.getValueAt(i, 1)).append(" | qty ")
              .append(produk.getValueAt(i, 2)).append(" | omzet ")
              .append(produk.getValueAt(i, 3)).append(" | laba ")
              .append(produk.getValueAt(i, 4)).append('\n');
        }

        sb.append("\nTotal laba kotor: ").append(totalLaba).append('\n');

        sb.append("\nSTOK MENIPIS\n");

        if (menipis.getRowCount() == 0) {
            sb.append("Tidak ada barang di bawah stok minimum.\n");
        }

        for (int i = 0; i < menipis.getRowCount(); i++) {
            sb.append(menipis.getValueAt(i, 0)).append(" | ")
              .append(menipis.getValueAt(i, 1)).append(" | stok ")
              .append(menipis.getValueAt(i, 2)).append(" | min ")
              .append(menipis.getValueAt(i, 3)).append('\n');
        }

        return sb.toString();
    }

    /** Rentang periode: harian, mingguan (Senin-hari ini), bulanan. */
    public LocalDate[] rentang(String periode, LocalDate acuan) {

        LocalDate dari;
        LocalDate sampai = acuan;

        switch (periode == null ? "" : periode.toLowerCase()) {
            case "mingguan":
                dari = acuan.minusDays(acuan.getDayOfWeek().getValue() - 1);
                break;
            case "bulanan":
                dari = acuan.withDayOfMonth(1);
                break;
            default:
                dari = acuan;
                break;
        }

        return new LocalDate[]{dari, sampai};
    }
}
