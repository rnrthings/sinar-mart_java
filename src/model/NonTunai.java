package model;

public class NonTunai extends Pembayaran {

    private String metode;
    private String nomorReferensi;

    public NonTunai(double totalBayar, String metode,
                    String nomorReferensi) {
        super(totalBayar);
        this.metode = metode;
        this.nomorReferensi = nomorReferensi;
    }

    @Override
    public boolean prosesPembayaran() {

        return ("qris".equals(metode) || "transfer".equals(metode))
                && nomorReferensi != null
                && !nomorReferensi.trim().isEmpty();
    }

    @Override
    public double hitungKembalian() {
        return 0;
    }

    @Override
    public String getMetode() {
        return metode;
    }

    @Override
    public double getNominalDibayar() {
        return totalBayar;
    }

    @Override
    public String getReferensi() {
        return nomorReferensi == null ? "" : nomorReferensi;
    }

    public String getNomorReferensi() {
        return nomorReferensi;
    }
}
