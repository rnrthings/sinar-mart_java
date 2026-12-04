package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Transaksi {

    public static final String STATUS_BELUM_DIBAYAR = "belum dibayar";
    public static final String STATUS_LUNAS = "lunas";

    public static final String KIRIM_MENUNGGU = "MENUNGGU";
    public static final String KIRIM_TERKIRIM = "TERKIRIM";

    private final String kunciUnik;
    private final String noTransaksi;
    private final String namaKasir;
    private final LocalDateTime tanggal;
    private final List<DetailTransaksi> daftarBarang;

    private String status;
    private String statusKirim;

    public Transaksi(String noTransaksi, String namaKasir) {

        if (noTransaksi == null || noTransaksi.trim().isEmpty()) {
            throw new IllegalArgumentException(
                "Nomor transaksi wajib diisi!"
            );
        }

        this.kunciUnik = UUID.randomUUID().toString();
        this.noTransaksi = noTransaksi;
        this.namaKasir = namaKasir;
        this.tanggal = LocalDateTime.now();
        this.daftarBarang = new ArrayList<>();
        this.status = STATUS_BELUM_DIBAYAR;
        this.statusKirim = KIRIM_MENUNGGU;
    }

    /**
     * Kunci unik dibuat SATU KALI saat transaksi dibuat dan tidak
     * pernah berubah, sehingga pengiriman ulang aman dari duplikasi.
     */
    public String getKunciUnik() {
        return kunciUnik;
    }

    private void pastikanBelumLunas() {

        if (STATUS_LUNAS.equals(status)) {
            throw new IllegalStateException(
                "Transaksi yang sudah lunas tidak boleh diubah "
                + "atau dihapus. Koreksi hanya melalui retur."
            );
        }
    }

    public void tambahBarang(Barang barang, int jumlah) {

        pastikanBelumLunas();

        if (barang == null) {
            throw new IllegalArgumentException(
                "Barang tidak ditemukan!"
            );
        }

        if ("nonaktif".equals(barang.getAktif())) {
            throw new IllegalArgumentException(
                "Barang sudah tidak dijual!"
            );
        }

        if (!barang.cekStok(jumlah)) {
            throw new IllegalArgumentException(
                "Stok " + barang.getNama() + " tidak mencukupi! "
                + "Tersedia: " + barang.getStok()
            );
        }

        for (DetailTransaksi detail : daftarBarang) {

            if (detail.getBarang().getKode().equals(barang.getKode())) {

                int jumlahBaru = detail.getJumlah() + jumlah;

                if (!barang.cekStok(jumlahBaru)) {
                    throw new IllegalArgumentException(
                        "Stok " + barang.getNama()
                        + " tidak mencukupi! Tersedia: "
                        + barang.getStok()
                    );
                }

                detail.setJumlah(jumlahBaru);
                return;
            }
        }

        daftarBarang.add(new DetailTransaksi(barang, jumlah));
    }

    public void hapusBarang(String kodeBarang) {

        pastikanBelumLunas();

        boolean terhapus = daftarBarang.removeIf(detail ->
            detail.getBarang().getKode().equals(kodeBarang)
        );

        if (!terhapus) {
            throw new IllegalArgumentException(
                "Barang tidak ada di keranjang!"
            );
        }
    }

    public void ubahJumlah(String kodeBarang, int jumlah) {

        pastikanBelumLunas();

        if (jumlah <= 0) {
            throw new IllegalArgumentException(
                "Jumlah harus lebih dari 0!"
            );
        }

        for (DetailTransaksi detail : daftarBarang) {

            if (detail.getBarang().getKode().equals(kodeBarang)) {

                if (!detail.getBarang().cekStok(jumlah)) {
                    throw new IllegalArgumentException(
                        "Stok tidak mencukupi!"
                    );
                }

                detail.setJumlah(jumlah);
                return;
            }
        }

        throw new IllegalArgumentException(
            "Barang tidak ada di keranjang!"
        );
    }

    public double hitungSubtotal() {

        double subtotal = 0;

        for (DetailTransaksi detail : daftarBarang) {
            subtotal += detail.getSubtotal();
        }

        return subtotal;
    }

    /**
     * Diskon 5% hanya bila subtotal LEBIH DARI Rp100.000.
     * Tepat Rp100.000 tidak mendapat diskon (aturan bisnis 3).
     */
    public double hitungDiskon() {

        double subtotal = hitungSubtotal();

        if (subtotal > 100000) {
            return subtotal * 0.05;
        }

        return 0;
    }

    public double hitungTotal() {
        return hitungSubtotal() - hitungDiskon();
    }

    /**
     * Interaksi antar objek: Transaksi memeriksa stok lalu meminta
     * setiap Barang mengurangi stoknya sendiri.
     */
    public void lunasi() {

        pastikanBelumLunas();

        if (daftarBarang.isEmpty()) {
            throw new IllegalStateException("Keranjang masih kosong!");
        }

        for (DetailTransaksi detail : daftarBarang) {

            Barang barang = detail.getBarang();

            if (!barang.cekStok(detail.getJumlah())) {
                throw new IllegalArgumentException(
                    "Stok " + barang.getNama() + " tidak mencukupi! "
                    + "Tersedia: " + barang.getStok()
                );
            }
        }

        for (DetailTransaksi detail : daftarBarang) {
            detail.getBarang().kurangiStok(detail.getJumlah());
        }

        this.status = STATUS_LUNAS;
    }

    public boolean isLunas() {
        return STATUS_LUNAS.equals(status);
    }

    public List<DetailTransaksi> getDaftarBarang() {
        return Collections.unmodifiableList(daftarBarang);
    }

    public String getNoTransaksi() {
        return noTransaksi;
    }

    public String getNamaKasir() {
        return namaKasir;
    }

    public LocalDateTime getTanggal() {
        return tanggal;
    }

    public String getStatus() {
        return status;
    }

    public String getStatusKirim() {
        return statusKirim;
    }

    public void tandaiTerkirim() {
        this.statusKirim = KIRIM_TERKIRIM;
    }

    public void tandaiMenungguKirim() {
        this.statusKirim = KIRIM_MENUNGGU;
    }
}
