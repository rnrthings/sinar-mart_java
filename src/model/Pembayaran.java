package model;

public abstract class Pembayaran {

    protected double totalBayar;

    public Pembayaran(double totalBayar) {

        if (totalBayar < 0) {
            throw new IllegalArgumentException(
                "Total pembayaran tidak valid!"
            );
        }

        this.totalBayar = totalBayar;
    }

    public abstract boolean prosesPembayaran();

    public abstract double hitungKembalian();

    public abstract String getMetode();

    public abstract double getNominalDibayar();

    public String getReferensi() {
        return "";
    }

    public String getLabelMetode() {

        String metode = getMetode();

        if ("tunai".equals(metode)) {
            return "Tunai";
        }

        if ("qris".equals(metode)) {
            return "QRIS";
        }

        return "Transfer";
    }

    public double getTotalBayar() {
        return totalBayar;
    }
}
