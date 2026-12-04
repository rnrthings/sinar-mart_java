
package model;

public class Barang {

    private String kode;
    private String nama;
    private String kategori;
    private String satuan;
    private double hargaBeli;
    private double hargaJual;
    private int stok;
    private int stokMinimum;
    private String aktif;

    public Barang(String kode, String nama,
            String kategori, String satuan,
            double hargaBeli, double hargaJual,
            int stok, int stokMinimum) {

        this.kode = kode;
        this.nama = nama;
        this.kategori = kategori;
        this.satuan = satuan;
        this.hargaBeli = hargaBeli;
        this.hargaJual = hargaJual;
        this.stok = stok;
        this.stokMinimum = stokMinimum;
        this.aktif = "masih ada";
    }

    public boolean cekStok(int jumlah) {
        return jumlah > 0 && stok >= jumlah;
    }

    public void kurangiStok(int jumlah) {
        if (!cekStok(jumlah)) {
            throw new IllegalArgumentException(
                "Stok barang tidak mencukupi!"
            );
        }

        stok -= jumlah;

        if (stok == 0) {
            aktif = "habis";
        }
    }

    public void tambahStok(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException(
                "Jumlah harus lebih dari 0!"
            );
        }

        stok += jumlah;
        aktif = "masih ada";
    }

    public boolean stokMenipis() {
        return stok <= stokMinimum;
    }

    public String getKode() {
        return kode;
    }

    public String getNama() {
        return nama;
    }

    public String getKategori() {
        return kategori;
    }

    public String getSatuan() {
        return satuan;
    }

    public double getHargaBeli() {
        return hargaBeli;
    }

    public double getHargaJual() {
        return hargaJual;
    }

    public int getStok() {
        return stok;
    }

    public int getStokMinimum() {
        return stokMinimum;
    }

    public String getAktif() {
        return aktif;
    }

    public void setHargaJual(double hargaJual) {
        if (hargaJual < 0) {
            throw new IllegalArgumentException(
                "Harga jual tidak valid!"
            );
        }

        this.hargaJual = hargaJual;
    }

    public void setAktif(String aktif) {
        if (!aktif.equals("masih ada")
                && !aktif.equals("habis")
                && !aktif.equals("nonaktif")) {
            throw new IllegalArgumentException(
                "Status barang tidak valid!"
            );
        }

        this.aktif = aktif;
    }
}
