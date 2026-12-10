package form;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

/**
 * Dashboard kasir dalam satu jendela: daftar modul (Transaksi,
 * Riwayat, Shift, Retur) dan halaman ringkasan. Setiap modul punya tab
 * sendiri; tombol modul di halaman ringkasan membuka tabnya.
 */
public class FormDashboardKasir extends JFrame {

    static final String MODUL_RINGKASAN = "Ringkasan";
    static final String MODUL_TRANSAKSI = "Transaksi Kasir";
    static final String MODUL_RIWAYAT = "Riwayat Transaksi";
    static final String MODUL_SHIFT = "Shift Kasir";
    static final String MODUL_RETUR = "Retur Barang";

    private final PanelDashboard panel = new PanelDashboard();

    /** Aksi tiap modul; tombol di halaman ringkasan memanggilnya. */
    private final java.util.Map<String, java.util.List<JButton>>
        aksi = new java.util.LinkedHashMap<>();

    public FormDashboardKasir() {

        if (!service.Akses.pastikan(this,
                service.LoginService.PERAN_KASIR,
                service.LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Dashboard Kasir");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(780, 520);
        setLocationRelativeTo(null);

        setContentPane(panel);
        panel.setAksiKeluar(this::keluarDashboard);
        initAksi();
        bangunTab();
        panel.pilihModul(MODUL_RINGKASAN);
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

    public static String getStatusServer() {
        return FormTransaksiKasir.getStatusServer();
    }

    // ---------------------------------------------------------------
    // Isi tab
    // ---------------------------------------------------------------

    private void initAksi() {
        aksi.put(MODUL_RINGKASAN, java.util.List.of(
            btn("Transaksi Baru", () -> this.bukaTransaksi()),
            btn("Riwayat Transaksi", () -> this.bukaRiwayat()),
            btn("Buka / Tutup Shift", () -> this.bukaShift()),
            btn("Buat Retur", () -> this.bukaRetur())));

        aksi.put(MODUL_TRANSAKSI, java.util.List.of(
            btn("Buka Transaksi Baru", () -> this.bukaTransaksi()),
            btn("Status Server & Kirim Antrean", () -> this.cekServer())));

        aksi.put(MODUL_RIWAYAT, java.util.List.of(
            btn("Buka Riwayat Transaksi", () -> this.bukaRiwayat())));

        aksi.put(MODUL_SHIFT, java.util.List.of(
            btn("Buka / Tutup Shift", () -> this.bukaShift())));

        aksi.put(MODUL_RETUR, java.util.List.of(
            btn("Buat Retur Barang", () -> this.bukaRetur())));
    }

    private void bangunTab() {
        panel.tambahModul(MODUL_RINGKASAN, halamanRingkasan());
        panel.tambahModul(MODUL_TRANSAKSI, halamanModul(MODUL_TRANSAKSI,
            "Transaksi Kasir", "Keranjang dan struk transaksi penjualan."));
        panel.tambahModul(MODUL_RIWAYAT, halamanModul(MODUL_RIWAYAT,
            "Riwayat Transaksi",
            "Transaksi tersimpan di data lokal, status kirim, dan tombol "
            + "mengirim ulang antrean."));
        panel.tambahModul(MODUL_SHIFT, halamanModul(MODUL_SHIFT,
            "Shift Kasir",
            "Buka shift dengan modal awal, tutup shift dengan uang fisik, "
            + "dan lihat rekap serta selisih kas."));
        panel.tambahModul(MODUL_RETUR, halamanModul(MODUL_RETUR,
            "Retur Barang",
            "Ajukan retur barang dari transaksi yang sudah lunas."));
    }

    private JPanel halamanRingkasan() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel judul = new JLabel("Halaman Utama Kasir");
        judul.setFont(judul.getFont().deriveFont(
            java.awt.Font.BOLD, 16f));

        JPanel baris = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        baris.add(kartu("Server", getStatusServer()));
        baris.add(kartu("Modal Laci", "Belum ada data shift aktif"));
        baris.add(kartu("Peran", "Kasir"));

        JPanel tombol = panelTombol(aksi.get(MODUL_RINGKASAN));

        panel.add(judul, BorderLayout.NORTH);
        panel.add(baris, BorderLayout.CENTER);
        panel.add(tombol, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel halamanModul(String label, String judul,
            String penjelasan) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        JLabel labelJudul = new JLabel(judul);
        labelJudul.setFont(labelJudul.getFont().deriveFont(
            java.awt.Font.BOLD, 15f));
        isi.add(labelJudul, BorderLayout.NORTH);

        JLabel penjelas = new JLabel(penjelasan);
        penjelas.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        JPanel tombol = panelTombol(aksi.get(label));
        isi.add(penjelas, BorderLayout.CENTER);
        isi.add(tombol, BorderLayout.SOUTH);

        panel.add(isi, BorderLayout.CENTER);
        return panel;
    }

    private JPanel kartu(String label, String nilai) {
        JPanel kartu = new JPanel(new BorderLayout(0, 2));
        kartu.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new java.awt.Color(0xC8CDD4)),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        kartu.setPreferredSize(new java.awt.Dimension(150, 54));

        JLabel lblLabel = new JLabel(label);
        lblLabel.setForeground(new java.awt.Color(0x555555));
        JLabel lblNilai = new JLabel(nilai);

        kartu.add(lblLabel, BorderLayout.NORTH);
        kartu.add(lblNilai, BorderLayout.CENTER);
        return kartu;
    }

    private JPanel panelTombol(java.util.List<JButton> tombol) {
        return panel.panelTombol(tombol);
    }

    private JButton btn(String teks, Runnable aksi) {
        return panel.tombol(teks, aksi);
    }

    // ---------------------------------------------------------------
    // Aksi
    // ---------------------------------------------------------------

    private void bukaTransaksi() {
        new FormTransaksiKasir().setVisible(true);
        dispose();
    }

    private void bukaRiwayat() {
        new FormRiwayatTransaksi().setVisible(true);
    }

    private void bukaShift() {
        new FormShiftKasir().setVisible(true);
    }

    private void bukaRetur() {
        new FormReturBarang().setVisible(true);
    }

    private void cekServer() {
        JOptionPane.showMessageDialog(this,
            "Status server: " + getStatusServer() + "\n"
            + "Transaksi yang belum terkirim masuk antrean dan "
            + "dikirim ulang saat server online.",
            "Status Server", JOptionPane.INFORMATION_MESSAGE);
    }
}