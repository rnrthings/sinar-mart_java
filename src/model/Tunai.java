package model;

public class Tunai extends Pembayaran {

    private double uangDiterima;

    public Tunai(double totalBayar, double uangDiterima) {
        super(totalBayar);

        if (uangDiterima < 0) {
            throw new IllegalArgumentException(
                "Nominal uang diterima tidak valid!"
            );
        }

        this.uangDiterima = uangDiterima;
    }

    @Override
    public boolean prosesPembayaran() {
        return uangDiterima >= totalBayar;
    }

    @Override
    public double hitungKembalian() {

        if (!prosesPembayaran()) {
            return 0;
        }

        return uangDiterima - totalBayar;
    }

    @Override
    public String getMetode() {
        return "tunai";
    }

    @Override
    public double getNominalDibayar() {
        return uangDiterima;
    }

    public double getUangDiterima() {
        return uangDiterima;
    }
}
