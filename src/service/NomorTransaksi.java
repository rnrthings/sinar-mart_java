package service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.format.DateTimeFormatter;
import koneksi.Koneksi;

/**
 * Nomor transaksi otomatis berurutan: TRX-yyyymmdd-nnnn.
 * Urutan diambil dari nomor terakhir di database dan di penyimpanan
 * lokal, lalu dipakai yang terbesar. Dengan begitu nomor tidak
 * bertabrakan dengan data yang sudah ada di database walau berkas
 * lokal terhapus, dan penomoran tetap berjalan saat offline.
 */
public final class NomorTransaksi {

    private static final DateTimeFormatter FORMAT_TANGGAL =
        DateTimeFormatter.ofPattern("yyyyMMdd");

    private NomorTransaksi() {
    }

    public static String berikutnya(PenyimpananLokal penyimpanan,
            java.time.LocalDate tanggal) {

        int urut = Math.max(
                penyimpanan.nomorTerakhir(tanggal),
                nomorTerakhirDatabase(tanggal)
        ) + 1;

        return format(tanggal, urut);
    }

    /**
     * Nomor urut terakhir untuk tanggal tersebut di database.
     * Mengembalikan 0 bila database tidak dapat dihubungi, sehingga
     * penomoran tetap memakai penyimpanan lokal saat offline.
     */
    static int nomorTerakhirDatabase(java.time.LocalDate tanggal) {

        String awalan = "TRX-" + tanggal.format(FORMAT_TANGGAL) + "-";

        String sql = "SELECT MAX(no_transaksi) FROM transaksi "
                + "WHERE no_transaksi LIKE ?";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return 0;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setString(1, awalan + "%");

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String no = rs.getString(1);
                        if (no != null && no.startsWith(awalan)) {
                            return bacaUrut(no);
                        }
                    }
                }
            }

        } catch (Exception e) {

            System.out.println(
                "Nomor terakhir database tidak terbaca, "
                + "memakai data lokal: " + e.getMessage()
            );

            return 0;
        }

        return 0;
    }

    public static String format(java.time.LocalDate tanggal, int urut) {

        if (urut <= 0) {
            throw new IllegalArgumentException(
                "Nomor urut transaksi harus lebih dari 0!"
            );
        }

        return "TRX-"
                + tanggal.format(FORMAT_TANGGAL)
                + "-"
                + String.format("%04d", urut);
    }

    /** Membaca jumlah urut dari sebuah nomor transaksi. */
    public static int bacaUrut(String noTransaksi) {

        if (noTransaksi == null) {
            return 0;
        }

        String[] bagian = noTransaksi.split("-");

        if (bagian.length != 3) {
            return 0;
        }

        try {
            return Integer.parseInt(bagian[2]);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

}
