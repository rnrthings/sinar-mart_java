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
 * Dashboard admin gudang dalam satu jendela: papan menu (Pengadaan,
 * Stok Menipis, Riwayat Transaksi) dan halaman ringkasan. Setiap
 * modul punya tab sendiri; tombol modul membuka tabnya.
 */
public class FormDashboardAdminGudang extends JFrame {

    static final String MODUL_RINGKASAN = "Ringkasan";
    static final String MODUL_BARANG = "Pendaftaran Barang";
    static final String MODUL_PENGADAAN = "Pengadaan Barang";
    static final String MODUL_STOK = "Stok Menipis";
    static final String MODUL_RIWAYAT = "Riwayat Transaksi";

    private final PanelDashboard panel = new PanelDashboard();

    /** Aksi tiap modul; tombol di halaman ringkasan memanggilnya. */
    private final java.util.Map<String, java.util.List<JButton>>
        aksi = new java.util.LinkedHashMap<>();

    public FormDashboardAdminGudang() {

        if (!service.Akses.pastikan(this,
                service.LoginService.PERAN_ADMIN,
                service.LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Dashboard Admin Gudang");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(800, 520);
        setLocationRelativeTo(null);

        setContentPane(panel);
        panel.setAksiKeluar(this::keluarDashboard);
        initAksi();
        bangunTab();
        panel.pilihModul(MODUL_RINGKASAN);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
                () -> new FormDashboardAdminGudang().setVisible(true));
    }

    private void initAksi() {
        aksi.put(MODUL_RINGKASAN, java.util.List.of(
            btn("Daftar Barang Baru", () -> this.bukaPendaftaranBarang()),
            btn("Pengadaan Barang", () -> this.bukaPengadaan()),
            btn("Lihat Stok Menipis", () -> this.lihatStokMenipis()),
            btn("Riwayat Transaksi", () -> this.bukaRiwayat())));

        aksi.put(MODUL_BARANG, java.util.List.of(
            btn("Daftar Barang Baru", () -> this.bukaPendaftaranBarang())));

        aksi.put(MODUL_PENGADAAN, java.util.List.of(
            btn("Buka Pengadaan Barang", () -> this.bukaPengadaan())));

        aksi.put(MODUL_STOK, java.util.List.of(
            btn("Lihat Stok Menipis", () -> this.lihatStokMenipis())));

        aksi.put(MODUL_RIWAYAT, java.util.List.of(
            btn("Buka Riwayat Transaksi", () -> this.bukaRiwayat())));
    }

    private void bangunTab() {
        panel.tambahModul(MODUL_RINGKASAN, halamanRingkasan());
        panel.tambahModul(MODUL_BARANG, halamanModul(MODUL_BARANG,
            "Pendaftaran Barang",
            "Daftarkan barang baru dengan barcode, nama, kategori, "
            + "satuan, harga beli, dan stok awal."));
        panel.tambahModul(MODUL_PENGADAAN, halamanModul(MODUL_PENGADAAN,
            "Pengadaan Barang",
            "Buat PO dari stok menipis, catat penerimaan baik/rusak, "
            + "dan catat pembayaran tunai/utang dagang."));
        panel.tambahModul(MODUL_STOK, halamanModul(MODUL_STOK,
            "Stok Menipis",
            "Daftar barang dengan stok di bawah stok minimum."));
        panel.tambahModul(MODUL_RIWAYAT, halamanModul(MODUL_RIWAYAT,
            "Riwayat Transaksi",
            "Riwayat transaksi yang tersimpan lokal beserta status "
            + "pengirimannya ke server."));
    }

    private JPanel halamanRingkasan() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel judul = new JLabel("Halaman Utama Admin Gudang");
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 16f));

        JPanel baris = new JPanel(new GridLayout(0, 3, 8, 8));
        baris.add(kartu("Peran", "Admin Gudang"));
        baris.add(kartu("Stok Menipis",
            jumlahStokMenipis() + " barang"));
        baris.add(kartu("Status Server", getStatusServer()));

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

    private int jumlahStokMenipis() {
        int jumlah = 0;
        for (model.Barang barang : new service.BarangService().getSemuaBarang()) {
            if (barang.stokMenipis()) {
                jumlah++;
            }
        }
        return jumlah;
    }

    private void bukaPendaftaranBarang() {
        new FormMasterBarang().setVisible(true);
    }

    private void bukaPengadaan() {
        new FormPengadaan().setVisible(true);
    }

    private void lihatStokMenipis() {
        StringBuilder sb = new StringBuilder();
        for (model.Barang barang
                : new service.BarangService().getSemuaBarang()) {
            if (barang.stokMenipis()) {
                sb.append(barang.getKode()).append(" - ")
                        .append(barang.getNama())
                        .append(" (stok: ").append(barang.getStok())
                        .append(", min: ").append(barang.getStokMinimum())
                        .append(")\n");
            }
        }
        if (sb.length() == 0) {
            sb.append("Tidak ada barang dengan stok menipis.");
        }
        JOptionPane.showMessageDialog(this, sb.toString(),
                "Stok Menipis", JOptionPane.WARNING_MESSAGE);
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
