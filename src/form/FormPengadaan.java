package form;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

import service.Akses;
import service.LoginService;
import service.PengadaanService;

/**
 * P2. Pengadaan: buat PO dari stok menipis, catat penerimaan barang
 * baik/rusak, dan catat pembayaran tunai/utang dagang.
 */
public class FormPengadaan extends JFrame {

    private static final int ADMIN_ID = 3;

    private final PengadaanService service = new PengadaanService();

    private final JTable tabelStok = new JTable();
    private final JTable tabelPesanan = new JTable();
    private final JTable tabelPenerimaan = new JTable();
    private final JTable tabelPembayaran = new JTable();

    private final JComboBox<String> cmbPemasok = new JComboBox<>();
    private final JSpinner spJumlah = new JSpinner(
        new SpinnerNumberModel(1, 1, 9999, 1));

    private Runnable onKembali =
        () -> new FormDashboardAdminGudang().setVisible(true);

    public FormPengadaan() {

        if (!Akses.pastikan(this, LoginService.PERAN_ADMIN,
                LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Pengadaan Barang");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JLabel judul = new JLabel("PENGADAAN BARANG MASUK");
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

        bangunTampilan(atas);

        setSize(980, 720);
        setLocationRelativeTo(null);

        muatPemasok();
        segarkan();
    }

    private void bangunTampilan(JPanel atas) {

        setLayout(new BorderLayout(8, 8));
        add(atas, BorderLayout.NORTH);

        JPanel stokPanel = new JPanel(new BorderLayout(6, 6));
        stokPanel.add(new JLabel("Barang di bawah stok minimum"),
            BorderLayout.NORTH);
        stokPanel.add(new JScrollPane(tabelStok), BorderLayout.CENTER);

        JPanel kontrol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        kontrol.add(new JLabel("Pemasok:"));
        kontrol.add(cmbPemasok);
        kontrol.add(new JLabel("Jumlah:"));
        kontrol.add(spJumlah);

        JButton btnBuat = new JButton("Buat PO");
        btnBuat.addActionListener(e -> buatPesanan());
        kontrol.add(btnBuat);

        stokPanel.add(kontrol, BorderLayout.SOUTH);

        JPanel pesananPanel = new JPanel(new BorderLayout(6, 6));
        pesananPanel.add(new JScrollPane(tabelPesanan),
            BorderLayout.CENTER);

        JPanel tombolPesanan =
            new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnTerima = new JButton("Terima Barang");
        btnTerima.addActionListener(e -> terimaBarang());
        tombolPesanan.add(btnTerima);
        pesananPanel.add(tombolPesanan, BorderLayout.SOUTH);

        JPanel penerimaanPanel = new JPanel(new BorderLayout(6, 6));
        penerimaanPanel.add(new JScrollPane(tabelPenerimaan),
            BorderLayout.CENTER);

        JPanel tombolBayar =
            new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnBayar = new JButton("Catat Pembayaran");
        btnBayar.addActionListener(e -> catatPembayaran());
        tombolBayar.add(btnBayar);
        penerimaanPanel.add(tombolBayar, BorderLayout.SOUTH);

        JPanel pembayaranPanel = new JPanel(new BorderLayout(6, 6));
        pembayaranPanel.add(new JScrollPane(tabelPembayaran),
            BorderLayout.CENTER);

        JPanel tombolLunas =
            new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnLunas = new JButton("Tandai Lunas");
        btnLunas.addActionListener(e -> lunasi());
        tombolLunas.add(btnLunas);
        pembayaranPanel.add(tombolLunas, BorderLayout.SOUTH);

        JTabbedPane tab = new JTabbedPane();
        tab.addTab("Pesanan (PO)", pesananPanel);
        tab.addTab("Penerimaan", penerimaanPanel);
        tab.addTab("Pembayaran", pembayaranPanel);

        javax.swing.JSplitPane split = new javax.swing.JSplitPane(
            javax.swing.JSplitPane.VERTICAL_SPLIT,
            stokPanel, tab);
        split.setResizeWeight(0.4);

        add(split, BorderLayout.CENTER);
    }

    public void setOnKembali(Runnable onKembali) {
        if (onKembali != null) {
            this.onKembali = onKembali;
        }
    }

    private void muatPemasok() {

        cmbPemasok.removeAllItems();

        DefaultTableModel model = service.getTabelPemasok();

        for (int i = 0; i < model.getRowCount(); i++) {
            cmbPemasok.addItem(model.getValueAt(i, 0) + "|"
                + model.getValueAt(i, 1));
        }
    }

    private void segarkan() {
        tabelStok.setModel(service.getTabelStokMenipis());
        tabelPesanan.setModel(service.getDaftarPesanan());
        tabelPenerimaan.setModel(service.getTabelPenerimaan());
        tabelPembayaran.setModel(service.getTabelPembayaran());
    }

    private void buatPesanan() {

        int baris = tabelStok.getSelectedRow();

        if (baris < 0) {
            peringatan("Pilih barang yang akan dipesan.");
            return;
        }

        if (cmbPemasok.getSelectedItem() == null) {
            peringatan("Pilih pemasok terlebih dahulu.");
            return;
        }

        String kode = String.valueOf(
            tabelStok.getModel().getValueAt(baris, 0));
        int jumlah = (int) spJumlah.getValue();
        int pemasokId = Integer.parseInt(
            cmbPemasok.getSelectedItem().toString().split("\\|")[0]);

        String noPo = service.buatPesanan(pemasokId, kode, jumlah, ADMIN_ID);

        if (noPo == null) {
            peringatan("PO gagal dibuat. Periksa data barang/pemasok.");
            return;
        }

        JOptionPane.showMessageDialog(this,
            "PO diterbitkan: " + noPo + "\nStatus: Menunggu Penerimaan");
        segarkan();
    }

    private void terimaBarang() {

        int baris = tabelPesanan.getSelectedRow();

        if (baris < 0) {
            peringatan("Pilih PO yang akan diterima.");
            return;
        }

        Object status = tabelPesanan.getModel().getValueAt(baris, 5);

        if (!"Menunggu Penerimaan".equals(String.valueOf(status))) {
            peringatan("PO ini sudah diterima.");
            return;
        }

        int pesananId = Integer.parseInt(String.valueOf(
            tabelPesanan.getModel().getValueAt(baris, 0)));
        int dipesan = Integer.parseInt(String.valueOf(
            tabelPesanan.getModel().getValueAt(baris, 4)));

        JTextField txtBaik = new JTextField(String.valueOf(dipesan));
        JTextField txtRusak = new JTextField("0");
        JTextField txtTempo = new JTextField("");

        JComboBox<String> cmbBayar =
            new JComboBox<>(new String[]{"tunai", "utang"});

        cmbBayar.addActionListener(e -> txtTempo.setEnabled(
            "utang".equals(cmbBayar.getSelectedItem())));
        txtTempo.setEnabled(false);

        JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
        panel.add(new JLabel("Jumlah baik:"));
        panel.add(txtBaik);
        panel.add(new JLabel("Jumlah rusak:"));
        panel.add(txtRusak);
        panel.add(new JLabel("Pembayaran:"));
        panel.add(cmbBayar);
        panel.add(new JLabel("Jatuh tempo (yyyy-MM-dd):"));
        panel.add(txtTempo);

        int pilih = JOptionPane.showConfirmDialog(this, panel,
            "Penerimaan Barang", JOptionPane.OK_CANCEL_OPTION);

        if (pilih != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            int baik = Integer.parseInt(txtBaik.getText().trim());
            int rusak = Integer.parseInt(txtRusak.getText().trim());

            boolean berhasil = service.terimaBarang(pesananId, baik, rusak,
                String.valueOf(cmbBayar.getSelectedItem()),
                txtTempo.getText().trim(), ADMIN_ID);

            if (!berhasil) {
                peringatan("Penerimaan gagal. Periksa jumlah dan status PO.");
                return;
            }

            JOptionPane.showMessageDialog(this,
                "Penerimaan dicatat.\nStok bertambah " + baik + ".\n"
                + (rusak > 0
                    ? rusak + " barang rusak menunggu verifikasi pemilik."
                    : "Tidak ada barang rusak."));

            segarkan();

        } catch (NumberFormatException e) {
            peringatan("Jumlah baik/rusak harus berupa angka.");
        }
    }

    private void catatPembayaran() {

        int baris = tabelPenerimaan.getSelectedRow();

        if (baris < 0) {
            peringatan("Pilih penerimaan yang akan dibayar.");
            return;
        }

        int penerimaanId = Integer.parseInt(String.valueOf(
            tabelPenerimaan.getModel().getValueAt(baris, 0)));

        JTextField txtJumlah = new JTextField("0");
        JTextField txtTempo = new JTextField("");
        JComboBox<String> cmbMetode =
            new JComboBox<>(new String[]{"tunai", "utang"});

        cmbMetode.addActionListener(e -> txtTempo.setEnabled(
            "utang".equals(cmbMetode.getSelectedItem())));
        txtTempo.setEnabled(false);

        JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
        panel.add(new JLabel("Metode:"));
        panel.add(cmbMetode);
        panel.add(new JLabel("Jumlah:"));
        panel.add(txtJumlah);
        panel.add(new JLabel("Jatuh tempo (yyyy-MM-dd):"));
        panel.add(txtTempo);

        int pilih = JOptionPane.showConfirmDialog(this, panel,
            "Pembayaran Pengadaan", JOptionPane.OK_CANCEL_OPTION);

        if (pilih != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            double jumlah = Double.parseDouble(
                txtJumlah.getText().trim().replace(".", ""));

            boolean berhasil = service.catatPembayaran(penerimaanId,
                String.valueOf(cmbMetode.getSelectedItem()), jumlah,
                txtTempo.getText().trim(), ADMIN_ID);

            if (!berhasil) {
                peringatan("Pembayaran gagal disimpan. "
                    + "Utang wajib memiliki jatuh tempo.");
                return;
            }

            JOptionPane.showMessageDialog(this, "Pembayaran tersimpan.");
            segarkan();

        } catch (NumberFormatException e) {
            peringatan("Jumlah pembayaran harus berupa angka.");
        }
    }

    private void lunasi() {

        int baris = tabelPembayaran.getSelectedRow();

        if (baris < 0) {
            peringatan("Pilih pembayaran/utang yang akan dilunasi.");
            return;
        }

        int id = Integer.parseInt(String.valueOf(
            tabelPembayaran.getModel().getValueAt(baris, 0)));

        if (!service.lunasiPembayaran(id, ADMIN_ID)) {
            peringatan("Gagal melunasi. Mungkin sudah lunas.");
            return;
        }

        JOptionPane.showMessageDialog(this, "Utang ditandai lunas.");
        segarkan();
    }

    private void peringatan(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Perhatian",
            JOptionPane.WARNING_MESSAGE);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
            () -> new FormPengadaan().setVisible(true));
    }
}
