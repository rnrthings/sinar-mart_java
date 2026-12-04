package model;

import java.time.LocalDateTime;

public class Shift {

    private String namaKasir;
    private double modalAwal;
    private double totalPenjualanTunai;
    private double totalPenjualanNonTunai;
    private int jumlahTransaksi;

    private LocalDateTime waktuBuka;
    private LocalDateTime waktuTutup;

    private boolean terbuka;

    public Shift(String namaKasir, double modalAwal) {

        if (namaKasir == null || namaKasir.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama kasir harus diisi!");
        }

        if (modalAwal < 0) {
            throw new IllegalArgumentException("Modal awal tidak valid!");
        }

        this.namaKasir = namaKasir;
        this.modalAwal = modalAwal;

        this.totalPenjualanTunai = 0;
        this.totalPenjualanNonTunai = 0;
        this.jumlahTransaksi = 0;

        this.waktuBuka = LocalDateTime.now();
        this.terbuka = true;
    }

    // Mencatat transaksi tunai
    public void catatTunai(double jumlah) {

        if (!terbuka) {
            throw new IllegalStateException("Shift sudah ditutup!");
        }

        if (jumlah < 0) {
            throw new IllegalArgumentException("Jumlah tidak valid!");
        }

        totalPenjualanTunai += jumlah;
        jumlahTransaksi++;
    }

    // Mencatat transaksi non-tunai
    public void catatNonTunai(double jumlah) {

        if (!terbuka) {
            throw new IllegalStateException("Shift sudah ditutup!");
        }

        if (jumlah < 0) {
            throw new IllegalArgumentException("Jumlah tidak valid!");
        }

        totalPenjualanNonTunai += jumlah;
        jumlahTransaksi++;
    }

    // Menghitung uang yang seharusnya ada di laci
    public double hitungKasSeharusnya() {
        return modalAwal + totalPenjualanTunai;
    }

    // Menghitung selisih uang fisik
    public double hitungSelisih(double uangFisik) {
        return uangFisik - hitungKasSeharusnya();
    }

    // Menutup shift kasir
    public double tutupShift(double uangFisik) {

        if (!terbuka) {
            throw new IllegalStateException("Shift sudah ditutup!");
        }

        if (uangFisik < 0) {
            throw new IllegalArgumentException("Uang fisik tidak valid!");
        }

        double selisih = hitungSelisih(uangFisik);

        this.waktuTutup = LocalDateTime.now();
        this.terbuka = false;

        return selisih;
    }

    public String getNamaKasir() {
        return namaKasir;
    }

    public double getModalAwal() {
        return modalAwal;
    }

    public double getTotalPenjualanTunai() {
        return totalPenjualanTunai;
    }

    public double getTotalPenjualanNonTunai() {
        return totalPenjualanNonTunai;
    }

    public int getJumlahTransaksi() {
        return jumlahTransaksi;
    }

    public LocalDateTime getWaktuBuka() {
        return waktuBuka;
    }

    public LocalDateTime getWaktuTutup() {
        return waktuTutup;
    }

    public boolean isTerbuka() {
        return terbuka;
    }
}
