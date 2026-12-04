
package model;

public class DetailTransaksi {

    private Barang barang;
    private int jumlah;

    public DetailTransaksi(Barang barang, int jumlah) {

        if (barang == null) {
            throw new IllegalArgumentException(
                "Barang tidak boleh kosong!"
            );
        }

        if (jumlah <= 0) {
            throw new IllegalArgumentException(
                "Jumlah harus lebih dari 0!"
            );
        }

        this.barang = barang;
        this.jumlah = jumlah;
    }

    // Menghitung subtotal
    public double getSubtotal() {
        return barang.getHargaJual() * jumlah;
    }

    public Barang getBarang() {
        return barang;
    }

    public int getJumlah() {
        return jumlah;
    }

    public void setJumlah(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException(
                "Jumlah harus lebih dari 0!"
            );
        }

        this.jumlah = jumlah;
    }
}
