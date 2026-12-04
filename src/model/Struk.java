package model;

import java.io.FileWriter;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import util.Format;

/**
 * Struk dibuat dari objek Transaksi dan Pembayaran.
 * Format mengikuti contoh struk pada soal SAS.
 */
public class Struk {

    private final Transaksi transaksi;
    private final Pembayaran pembayaran;

    public Struk(Transaksi transaksi, Pembayaran pembayaran) {

        if (transaksi == null || pembayaran == null) {
            throw new IllegalArgumentException(
                "Transaksi dan pembayaran tidak boleh kosong!"
            );
        }

        this.transaksi = transaksi;
        this.pembayaran = pembayaran;
    }

    private String baris() {
        return "----------------------------------\n";
    }

    private String baris(String kiri, String kanan) {
        return String.format("%-26s%10s\n", kiri, kanan);
    }

    public String buatStruk() {

        StringBuilder sb = new StringBuilder();

        sb.append("        TOKO SINAR MART\n");
        sb.append("   Jl. Mawar No. 12, Kota Contoh\n");
        sb.append(baris());

        sb.append(String.format("No   : %s\n",
                transaksi.getNoTransaksi()));

        sb.append(String.format("Tgl  : %s\n",
                transaksi.getTanggal().format(
                    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                )));

        sb.append(String.format("Kasir: %s\n",
                transaksi.getNamaKasir()));

        sb.append(baris());

        for (DetailTransaksi detail : transaksi.getDaftarBarang()) {

            String nama = detail.getBarang().getNama();

            if (nama.length() > 16) {
                nama = nama.substring(0, 16);
            }

            sb.append(String.format("%-16s%3d x %8s %9s\n",
                nama,
                detail.getJumlah(),
                Format.angka(detail.getBarang().getHargaJual()),
                Format.angka(detail.getSubtotal())
            ));
        }

        sb.append(baris());

        sb.append(baris("Subtotal",
                Format.angka(transaksi.hitungSubtotal())));

        if (transaksi.hitungDiskon() > 0) {
            sb.append(baris("Diskon 5%",
                    "-" + Format.angka(transaksi.hitungDiskon())));
        } else {
            sb.append(baris("Diskon", "0"));
        }

        sb.append(baris("TOTAL",
                Format.angka(transaksi.hitungTotal())));

        sb.append(baris(pembayaran.getLabelMetode(),
                Format.angka(pembayaran.getNominalDibayar())));

        if (pembayaran instanceof Tunai) {
            sb.append(baris("Kembali",
                    Format.angka(pembayaran.hitungKembalian())));
        } else {
            sb.append(baris("Referensi",
                    pembayaran.getReferensi()));
        }

        sb.append(baris());
        sb.append("  Terima kasih, selamat belanja\n");

        return sb.toString();
    }

    public void simpanStruk(String lokasiFile) throws IOException {

        try (FileWriter writer = new FileWriter(lokasiFile)) {
            writer.write(buatStruk());
        }
    }

    public Transaksi getTransaksi() {
        return transaksi;
    }

    public Pembayaran getPembayaran() {
        return pembayaran;
    }
}
