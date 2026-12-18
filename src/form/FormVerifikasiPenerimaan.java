package form;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;

import service.Akses;
import service.LoginService;
import service.PengadaanService;

/**
 * P2. Halaman pemilik: verifikasi barang rusak, daftar klaim ke
 * pemasok, dan utang dagang beserta jatuh tempo.
 */
public class FormVerifikasiPenerimaan extends JFrame {

    private static final int PEMILIK_ID = 1;

    private final PengadaanService service = new PengadaanService();

    private final JTable tabelMenunggu = new JTable();
    private final JTable tabelKlaim = new JTable();
    private final JTable tabelUtang = new JTable();

    private Runnable onKembali =
        () -> new FormDashboardPemilik().setVisible(true);

    public FormVerifikasiPenerimaan() {

        if (!Akses.pastikan(this, LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Verifikasi Penerimaan");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JLabel judul = new JLabel("VERIFIKASI PENERIMAAN & UTANG");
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
        add(atas, BorderLayout.NORTH);

        JPanel menungguPanel = new JPanel(new BorderLayout(6, 6));
        menungguPanel.add(new JScrollPane(tabelMenunggu),
            BorderLayout.CENTER);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnSetujui = new JButton("Setujui Penerimaan");
        btnSetujui.addActionListener(e -> verifikasi(true));
        JButton btnTolak = new JButton("Tolak");
        btnTolak.addActionListener(e -> verifikasi(false));
        JButton btnMuat = new JButton("Muat Ulang");
        btnMuat.addActionListener(e -> segarkan());

        tombol.add(btnSetujui);
        tombol.add(btnTolak);
        tombol.add(btnMuat);
        menungguPanel.add(tombol, BorderLayout.SOUTH);

        JTabbedPane tab = new JTabbedPane();
        tab.addTab("Menunggu Verifikasi", menungguPanel);
        tab.addTab("Klaim ke Pemasok", new JScrollPane(tabelKlaim));

        JPanel utangPanel = new JPanel(new BorderLayout(6, 6));
        utangPanel.add(new JScrollPane(tabelUtang), BorderLayout.CENTER);

        JPanel tombolUtang =
            new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnLunas = new JButton("Tandai Lunas");
        btnLunas.addActionListener(e -> lunasi());
        tombolUtang.add(btnLunas);
        utangPanel.add(tombolUtang, BorderLayout.SOUTH);

        tab.addTab("Utang Dagang", utangPanel);

        add(tab, BorderLayout.CENTER);

        setSize(900, 480);
        setLocationRelativeTo(null);

        segarkan();
    }

    public void setOnKembali(Runnable onKembali) {
        if (onKembali != null) {
            this.onKembali = onKembali;
        }
    }

    private void segarkan() {
        tabelMenunggu.setModel(service.getPenerimaanMenunggu());
        tabelKlaim.setModel(service.getKlaimPemasok());
        tabelUtang.setModel(service.getUtangDagang());
    }

    private void verifikasi(boolean setujui) {

        int baris = tabelMenunggu.getSelectedRow();

        if (baris < 0) {
            JOptionPane.showMessageDialog(this,
                "Pilih penerimaan yang akan diverifikasi.",
                "Belum Ada Pilihan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = Integer.parseInt(String.valueOf(
            tabelMenunggu.getModel().getValueAt(baris, 0)));

        if (!service.verifikasiPenerimaan(id, PEMILIK_ID, setujui)) {
            JOptionPane.showMessageDialog(this,
                "Gagal memverifikasi. Mungkin sudah diproses.",
                "Verifikasi Gagal", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JOptionPane.showMessageDialog(this, setujui
            ? "Penerimaan disetujui. Stok barang baik ditambahkan."
            : "Penerimaan ditolak. Stok tidak ditambahkan.");

        segarkan();
    }

    private void lunasi() {

        int baris = tabelUtang.getSelectedRow();

        if (baris < 0) {
            JOptionPane.showMessageDialog(this,
                "Pilih utang yang akan dilunasi.",
                "Belum Ada Pilihan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = Integer.parseInt(String.valueOf(
            tabelUtang.getModel().getValueAt(baris, 0)));

        if (!service.lunasiPembayaran(id, PEMILIK_ID)) {
            JOptionPane.showMessageDialog(this,
                "Gagal melunasi utang.",
                "Pelunasan Gagal", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JOptionPane.showMessageDialog(this, "Utang ditandai lunas.");
        segarkan();
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
            () -> new FormVerifikasiPenerimaan().setVisible(true));
    }
}
