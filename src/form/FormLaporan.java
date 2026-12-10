package form;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;

import service.Akses;
import service.LaporanService;
import service.LoginService;
import util.Format;

/**
 * P6. Laporan penjualan berkala, komposisi metode bayar, produk
 * terlaris, laba kotor per barang, dan stok menipis. Khusus pemilik.
 */
public class FormLaporan extends JFrame {

    private final LaporanService service = new LaporanService();

    private final JComboBox<String> cmbPeriode =
        new JComboBox<>(new String[]{"Harian", "Mingguan", "Bulanan"});
    private final JTextField txtTanggal =
        new JTextField(LocalDate.now().toString(), 10);

    private final JLabel lblPeriode = new JLabel("-");
    private final JLabel lblOmzet = new JLabel("Omzet: Rp 0");
    private final JLabel lblJumlah = new JLabel("Transaksi: 0");
    private final JLabel lblMetode = new JLabel(
        "Tunai: Rp 0 | QRIS: Rp 0 | Transfer: Rp 0");

    private final JTable tabelProduk = new JTable();
    private final JTable tabelStok = new JTable();

    private Runnable onKembali =
        () -> new FormDashboardPemilik().setVisible(true);

    public FormLaporan() {

        if (!Akses.pastikan(this, LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Laporan");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JLabel judul = new JLabel("LAPORAN PENJUALAN & LABA KOTOR");
        judul.setFont(judul.getFont().deriveFont(
                judul.getFont().getStyle() | java.awt.Font.BOLD, 16f));

        JButton btnKembali = new JButton("Kembali");
        btnKembali.addActionListener(e -> {
            onKembali.run();
            dispose();
        });

        JPanel atas = new JPanel(new BorderLayout());
        atas.add(judul, BorderLayout.WEST);
        atas.add(btnKembali, BorderLayout.EAST);

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filter.add(new JLabel("Periode:"));
        filter.add(cmbPeriode);
        filter.add(new JLabel("Acuan (yyyy-MM-dd):"));
        filter.add(txtTanggal);

        JButton btnTampil = new JButton("Tampilkan");
        btnTampil.addActionListener(e -> tampilkan());
        filter.add(btnTampil);

        JButton btnEkspor = new JButton("Ekspor .txt");
        btnEkspor.addActionListener(e -> ekspor());
        filter.add(btnEkspor);

        filter.add(lblPeriode);

        JPanel kepala = new JPanel(new BorderLayout());
        kepala.add(atas, BorderLayout.NORTH);
        kepala.add(filter, BorderLayout.SOUTH);
        add(kepala, BorderLayout.NORTH);

        JPanel ringkas = new JPanel(new GridLayout(0, 1, 2, 2));
        ringkas.add(lblOmzet);
        ringkas.add(lblJumlah);
        ringkas.add(lblMetode);

        JTabbedPane tab = new JTabbedPane();
        tab.addTab("Produk & Laba Kotor", new JScrollPane(tabelProduk));
        tab.addTab("Stok Menipis", new JScrollPane(tabelStok));

        JPanel tengah = new JPanel(new BorderLayout(6, 6));
        tengah.add(ringkas, BorderLayout.NORTH);
        tengah.add(tab, BorderLayout.CENTER);
        add(tengah, BorderLayout.CENTER);

        setSize(920, 560);
        setLocationRelativeTo(null);

        tampilkan();
    }

    public void setOnKembali(Runnable onKembali) {
        if (onKembali != null) {
            this.onKembali = onKembali;
        }
    }

    private LocalDate[] rentang() {

        LocalDate acuan;

        try {
            acuan = LocalDate.parse(txtTanggal.getText().trim());
        } catch (RuntimeException e) {
            acuan = LocalDate.now();
        }

        return service.rentang(
            String.valueOf(cmbPeriode.getSelectedItem()), acuan);
    }

    private void tampilkan() {

        LocalDate[] rentang = rentang();
        LocalDate dari = rentang[0];
        LocalDate sampai = rentang[1];

        Map<String, Object> rekap = service.ringkasan(dari, sampai);

        lblPeriode.setText("Periode: " + dari + " s.d. " + sampai);
        lblOmzet.setText("Omzet: "
            + Format.rupiah(((Number) rekap.get("omzet")).doubleValue()));
        lblJumlah.setText("Transaksi lunas: " + rekap.get("jumlah"));
        lblMetode.setText("Tunai: "
            + Format.rupiah(((Number) rekap.get("tunai")).doubleValue())
            + " | QRIS: "
            + Format.rupiah(((Number) rekap.get("qris")).doubleValue())
            + " | Transfer: "
            + Format.rupiah(((Number) rekap.get("transfer")).doubleValue()));

        tabelProduk.setModel(service.getProdukTerjual(dari, sampai));
        tabelStok.setModel(service.getStokMenipis());
    }

    private void ekspor() {

        LocalDate[] rentang = rentang();

        JFileChooser chooser = new JFileChooser(new File("."));
        chooser.setSelectedFile(new File("laporan-"
            + rentang[0] + "-" + rentang[1] + ".txt"));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            Files.writeString(chooser.getSelectedFile().toPath(),
                service.buatTeks(rentang[0], rentang[1]),
                StandardCharsets.UTF_8);

            JOptionPane.showMessageDialog(this,
                "Laporan disimpan di:\n"
                + chooser.getSelectedFile().getPath());

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal menyimpan laporan: " + e.getMessage(),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
            () -> new FormLaporan().setVisible(true));
    }
}
