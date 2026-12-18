package form;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

/**
 * Dashboard pemilik dalam satu jendela: papan menu (Laporan, Shift,
 * Persetujuan Retur, Persetujuan Harga, Verifikasi Penerimaan,
 * Dugaan Duplikat, Riwayat Transaksi) dan halaman ringkasan. Setiap
 * modul punya tab sendiri; tombol modul membuka tabnya.
 */
public class FormDashboardPemilik extends JFrame {

    static final String MODUL_RINGKASAN = "Ringkasan";
    static final String MODUL_BARANG = "Kelola Barang";
    static final String MODUL_LAPORAN = "Laporan";
    static final String MODUL_SHIFT = "Shift Kasir";
    static final String MODUL_RETUR = "Persetujuan Retur";
    static final String MODUL_HARGA = "Persetujuan Harga";
    static final String MODUL_VERIFIKASI = "Verifikasi Penerimaan";
    static final String MODUL_DUPLIKAT = "Dugaan Duplikat";
    static final String MODUL_RIWAYAT = "Riwayat Transaksi";

    private final PanelDashboard panel = new PanelDashboard();

    /** Aksi tiap modul; tombol di halaman ringkasan memanggilnya. */
    private final java.util.Map<String, java.util.List<JButton>>
        aksi = new java.util.LinkedHashMap<>();

    public FormDashboardPemilik() {

        if (!service.Akses.pastikan(this,
                service.LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Dashboard Pemilik");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(880, 560);
        setLocationRelativeTo(null);

        setContentPane(panel);
        panel.setAksiKeluar(this::keluarDashboard);
        initAksi();
        bangunTab();
        panel.pilihModul(MODUL_RINGKASAN);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
                () -> new FormDashboardPemilik().setVisible(true));
    }

    private void initAksi() {
        aksi.put(MODUL_RINGKASAN, java.util.List.of(
            btn("Daftar Barang Baru", () -> this.bukaPendaftaranBarang()),
            btn("Kelola Harga & Stok Barang", () -> this.bukaKelolaBarang()),
            btn("Laporan", () -> this.bukaLaporan()),
            btn("Shift", () -> this.bukaShift()),
            btn("Persetujuan Retur", () -> this.bukaRetur()),
            btn("Persetujuan Harga", () -> this.bukaHarga()),
            btn("Verifikasi Penerimaan", () -> this.bukaVerifikasi()),
            btn("Dugaan Duplikat", () -> this.bukaDuplikat()),
            btn("Riwayat Transaksi", () -> this.bukaRiwayat())));

        aksi.put(MODUL_BARANG, java.util.List.of(
            btn("Daftar Barang Baru", () -> this.bukaPendaftaranBarang()),
            btn("Kelola Harga & Stok Barang", () -> this.bukaKelolaBarang())));

        aksi.put(MODUL_LAPORAN, java.util.List.of(
            btn("Buka Laporan", () -> this.bukaLaporan())));

        aksi.put(MODUL_SHIFT, java.util.List.of(
            btn("Buka / Tutup Shift", () -> this.bukaShift())));

        aksi.put(MODUL_RETUR, java.util.List.of(
            btn("Buka Persetujuan Retur", () -> this.bukaRetur())));

        aksi.put(MODUL_HARGA, java.util.List.of(
            btn("Buka Persetujuan Harga", () -> this.bukaHarga())));

        aksi.put(MODUL_VERIFIKASI, java.util.List.of(
            btn("Buka Verifikasi Penerimaan", () -> this.bukaVerifikasi())));

        aksi.put(MODUL_DUPLIKAT, java.util.List.of(
            btn("Buka Dugaan Duplikat", () -> this.bukaDuplikat())));

        aksi.put(MODUL_RIWAYAT, java.util.List.of(
            btn("Buka Riwayat Transaksi", () -> this.bukaRiwayat())));
    }

    private void bangunTab() {
        panel.tambahModul(MODUL_RINGKASAN, halamanRingkasan());
        panel.tambahModul(MODUL_BARANG, halamanModul(MODUL_BARANG,
            "Kelola Barang",
            "Daftarkan barang baru, atur harga jual dan stok minimum barang, "
            + "serta nonaktifkan barang yang tidak dijual lagi."));
        panel.tambahModul(MODUL_LAPORAN, halamanModul(MODUL_LAPORAN,
            "Laporan Penjualan & Laba Kotor",
            "Rekap omzet per periode, komposisi metode bayar, produk "
            + "terlaris, dan ekspor .txt. Khusus pemilik."));
        panel.tambahModul(MODUL_SHIFT, halamanModul(MODUL_SHIFT,
            "Shift Kasir",
            "Lihat serta tutup shift kasir dan rekapnya. Khusus pemilik."));
        panel.tambahModul(MODUL_RETUR, halamanModul(MODUL_RETUR,
            "Persetujuan Retur",
            "Setujui atau tolak pengajuan retur dari kasir."));
        panel.tambahModul(MODUL_HARGA, halamanModul(MODUL_HARGA,
            "Persetujuan Harga Jual",
            "Setujui atau tolak permintaan harga jual di bawah harga beli."));
        panel.tambahModul(MODUL_VERIFIKASI, halamanModul(MODUL_VERIFIKASI,
            "Verifikasi Penerimaan",
            "Verifikasi barang rusak, daftar klaim pemasok, dan utang "
            + "dagang beserta jatuh tempo."));
        panel.tambahModul(MODUL_DUPLIKAT, halamanModul(MODUL_DUPLIKAT,
            "Dugaan Duplikat",
            "Tandai pasangan transaksi yang diduga duplikat beserta "
            + "alasannya."));
        panel.tambahModul(MODUL_RIWAYAT, halamanModul(MODUL_RIWAYAT,
            "Riwayat Transaksi",
            "Transaksi tersimpan lokal beserta status pengiriman ke server."));
    }

    private JPanel halamanRingkasan() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel judul = new JLabel("Halaman Utama Pemilik");
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 16f));

        JPanel baris = new JPanel(new GridLayout(0, 3, 8, 8));
        baris.add(kartu("Peran", "Pemilik"));
        baris.add(kartu("Status Server", getStatusServer()));
        baris.add(kartu("Jumlah Modul", "9 modul"));

        panel.add(judul, BorderLayout.NORTH);
        panel.add(baris, BorderLayout.CENTER);
        panel.add(panelTombol(aksi.get(MODUL_RINGKASAN)), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel kartu(String label, String nilai) {
        JPanel kartu = new JPanel(new BorderLayout(0, 2));
        kartu.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new java.awt.Color(0xC8CDD4)),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        kartu.setPreferredSize(new Dimension(160, 54));

        JLabel lblLabel = new JLabel(label);
        lblLabel.setForeground(new java.awt.Color(0x555555));
        JLabel lblNilai = new JLabel(nilai);

        kartu.add(lblLabel, BorderLayout.NORTH);
        kartu.add(lblNilai, BorderLayout.CENTER);
        return kartu;
    }

    private JPanel halamanModul(String label, String judul,
            String penjelasan) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        JLabel labelJudul = new JLabel(judul);
        labelJudul.setFont(labelJudul.getFont().deriveFont(Font.BOLD, 15f));
        isi.add(labelJudul, BorderLayout.NORTH);

        JLabel penjelas = new JLabel(penjelasan);
        penjelas.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        isi.add(penjelas, BorderLayout.CENTER);
        isi.add(panelTombol(aksi.get(label)), BorderLayout.SOUTH);

        panel.add(isi, BorderLayout.CENTER);
        return panel;
    }

    private static String getStatusServer() {
        return FormTransaksiKasir.getStatusServer();
    }

    private JPanel panelTombol(java.util.List<JButton> tombol) {
        return panel.panelTombol(tombol);
    }

    private JButton btn(String teks, Runnable aksi) {
        return panel.tombol(teks, () -> aksi.run());
    }

    // ---------------------------------------------------------------
    // Aksi
    // ---------------------------------------------------------------

    private void bukaPendaftaranBarang() {
        new FormMasterBarang().setVisible(true);
    }

    private void bukaKelolaBarang() {
        new FormKelolaBarang().setVisible(true);
    }

    private void bukaLaporan() {
        new FormLaporan().setVisible(true);
    }

    private void bukaShift() {
        new FormShiftKasir().setVisible(true);
    }

    private void bukaRetur() {
        new FormApprovalRetur(1).setVisible(true);
    }

    private void bukaHarga() {
        new FormApprovalHarga(1).setVisible(true);
    }

    private void bukaVerifikasi() {
        new FormVerifikasiPenerimaan().setVisible(true);
    }

    private void bukaDuplikat() {
        new FormPenandaanDuplikat().setVisible(true);
    }

    private void bukaRiwayat() {
        new FormRiwayatTransaksi().setVisible(true);
    }
    /**
     * Keluar dari dashboard: konfirmasi, bersihkan sesi, tutup jendela
     * ini, dan kembali ke halaman login.
     */
    private void keluarDashboard() {
        int pilihan = JOptionPane.showConfirmDialog(
            this,
            "Apakah kamu yakin ingin keluar?",
            "Konfirmasi Keluar",
            JOptionPane.YES_NO_OPTION);

        if (pilihan == JOptionPane.YES_OPTION) {
            service.Sesi.keluar();
            dispose();
            java.awt.EventQueue.invokeLater(
                () -> new FormLogin().setVisible(true));
        }
    }

}
