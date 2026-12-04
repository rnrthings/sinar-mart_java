package model;

/**
 * Rekap tutup kasir: modal awal, penjualan per metode, uang yang
 * seharusnya ada, uang fisik, dan selisih kas.
 */
public class RekapShift {

    private final int shiftId;
    private final double modalAwal;
    private final double penjualanTunai;
    private final double penjualanNonTunai;
    private final int jumlahTransaksi;
    private final double uangFisik;

    public RekapShift(int shiftId, double modalAwal,
            double penjualanTunai, double penjualanNonTunai,
            int jumlahTransaksi, double uangFisik) {

        this.shiftId = shiftId;
        this.modalAwal = modalAwal;
        this.penjualanTunai = penjualanTunai;
        this.penjualanNonTunai = penjualanNonTunai;
        this.jumlahTransaksi = jumlahTransaksi;
        this.uangFisik = uangFisik;
    }

    public double getUangSeharusnya() {
        return modalAwal + penjualanTunai;
    }

    public double getSelisih() {
        return uangFisik - getUangSeharusnya();
    }

    public int getShiftId() {
        return shiftId;
    }

    public double getModalAwal() {
        return modalAwal;
    }

    public double getPenjualanTunai() {
        return penjualanTunai;
    }

    public double getPenjualanNonTunai() {
        return penjualanNonTunai;
    }

    public int getJumlahTransaksi() {
        return jumlahTransaksi;
    }

    public double getUangFisik() {
        return uangFisik;
    }
}
