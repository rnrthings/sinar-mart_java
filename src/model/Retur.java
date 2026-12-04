package model;

public class Retur {

    private String noRetur;
    private int transaksiId;
    private String kodeBarang;
    private int jumlah;
    private String alasan;
    private String tindakan;
    private boolean layakJual;
    private String status;

    public Retur(String noRetur, int transaksiId,
            String kodeBarang, int jumlah,
            String alasan, String tindakan,
            boolean layakJual) {

        this.noRetur = noRetur;
        this.transaksiId = transaksiId;
        this.kodeBarang = kodeBarang;
        this.jumlah = jumlah;
        this.alasan = alasan;
        this.tindakan = tindakan;
        this.layakJual = layakJual;
        this.status = "menunggu";
    }

    public String getNoRetur() {
        return noRetur;
    }

    public int getTransaksiId() {
        return transaksiId;
    }

    public String getKodeBarang() {
        return kodeBarang;
    }

    public int getJumlah() {
        return jumlah;
    }

    public String getAlasan() {
        return alasan;
    }

    public String getTindakan() {
        return tindakan;
    }

    public boolean isLayakJual() {
        return layakJual;
    }

    public String getStatus() {
        return status;
    }
}
