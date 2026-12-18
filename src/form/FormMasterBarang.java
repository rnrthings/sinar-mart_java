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
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;

import service.Akses;
import service.BarangService;
import service.LoginService;

/**
 * Form pendaftaran barang baru untuk Admin Gudang.
 * Field: barcode, nama, kategori, satuan, harga beli, dan stok awal.
 */
public class FormMasterBarang extends JFrame {

    private final BarangService barangService = new BarangService();

    private final JTextField txtKode = new JTextField(18);
    private final JTextField txtNama = new JTextField(18);
    private final JTextField txtKategori = new JTextField(18);
    private final JTextField txtSatuan = new JTextField(18);
    private final JTextField txtHargaBeli = new JTextField(18);
    private final JTextField txtStokAwal = new JTextField(18);

    private final JTable tabelBarang = new JTable();

    private Runnable onKembali =
        () -> new FormDashboardAdminGudang().setVisible(true);

    public FormMasterBarang() {

        if (!Akses.pastikan(this, LoginService.PERAN_ADMIN,
                LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Pendaftaran Barang");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JLabel judul = new JLabel("PENDAFTARAN BARANG BARU");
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

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Data Barang"),
            BorderFactory.createEmptyBorder(6, 8, 6, 8)));

        form.add(new JLabel("Barcode / Kode:"));
        form.add(txtKode);
        form.add(new JLabel("Nama Barang:"));
        form.add(txtNama);
        form.add(new JLabel("Kategori:"));
        form.add(txtKategori);
        form.add(new JLabel("Satuan:"));
        form.add(txtSatuan);
        form.add(new JLabel("Harga Beli:"));
        form.add(txtHargaBeli);
        form.add(new JLabel("Stok Awal:"));
        form.add(txtStokAwal);

        JButton btnSimpan = new JButton("Simpan Barang");
        btnSimpan.addActionListener(e -> simpan());
        JButton btnMuat = new JButton("Muat Ulang");
        btnMuat.addActionListener(e -> muatUlang());

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        tombol.add(btnSimpan);
        tombol.add(btnMuat);

        JPanel kiri = new JPanel(new BorderLayout(0, 8));
        kiri.add(form, BorderLayout.CENTER);
        kiri.add(tombol, BorderLayout.SOUTH);

        tabelBarang.setDefaultEditor(Object.class, null);
        muatUlang();

        JPanel isi = new JPanel(new BorderLayout(8, 8));
        isi.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        isi.add(atas, BorderLayout.NORTH);
        isi.add(kiri, BorderLayout.WEST);
        isi.add(new JScrollPane(tabelBarang), BorderLayout.CENTER);

        setContentPane(isi);
        setSize(980, 560);
        setLocationRelativeTo(null);
    }

    public void setOnKembali(Runnable onKembali) {
        if (onKembali != null) {
            this.onKembali = onKembali;
        }
    }

    private void muatUlang() {
        tabelBarang.setModel(barangService.getTabelBarang());
        tabelBarang.setDefaultEditor(Object.class, null);
    }

    private void simpan() {

        String kode = txtKode.getText().trim();
        String nama = txtNama.getText().trim();
        String kategori = txtKategori.getText().trim();
        String satuan = txtSatuan.getText().trim();

        if (kode.isEmpty() || nama.isEmpty() || kategori.isEmpty()
                || satuan.isEmpty()) {
            peringatan("Barcode, nama, kategori, dan satuan wajib diisi.");
            return;
        }

        double hargaBeli;
        int stokAwal;

        try {
            hargaBeli = parseAngka(txtHargaBeli.getText());
            stokAwal = parseBulat(txtStokAwal.getText());
        } catch (NumberFormatException e) {
            peringatan("Harga beli dan stok awal harus berupa angka.");
            return;
        }

        if (hargaBeli < 0 || stokAwal < 0) {
            peringatan("Harga beli dan stok awal tidak boleh negatif.");
            return;
        }

        boolean berhasil;

        try {
            // Harga jual awal disamakan dengan harga beli; Pemilik dapat
            // mengubah harga jual dan stok minimum lewat form Pemilik.
            berhasil = barangService.tambahBarang(kode, nama, kategori,
                satuan, hargaBeli, hargaBeli, stokAwal, 0, "masih ada");
        } catch (IllegalArgumentException e) {
            peringatan(e.getMessage());
            return;
        }

        if (!berhasil) {
            String pesan = barangService.getPesanTerakhir();
            peringatan(pesan.isEmpty() ? "Gagal menambah barang." : pesan);
            return;
        }

        JOptionPane.showMessageDialog(this,
            "Barang berhasil didaftarkan.\n"
            + "Harga jual awal = harga beli. Atur harga jual dan stok "
            + "minimum di menu Pemilik.");

        txtKode.setText("");
        txtNama.setText("");
        txtKategori.setText("");
        txtSatuan.setText("");
        txtHargaBeli.setText("");
        txtStokAwal.setText("");
        muatUlang();
    }

    private double parseAngka(String teks) {
        String bersih = teks.trim().replace(" ", "");
        if (bersih.matches("\\d{1,3}(\\.\\d{3})+")) {
            bersih = bersih.replace(".", "");
        }
        bersih = bersih.replace(",", ".");
        return Double.parseDouble(bersih);
    }

    private int parseBulat(String teks) {
        return Integer.parseInt(teks.trim().replace(".", ""));
    }

    private void peringatan(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Perhatian",
            JOptionPane.WARNING_MESSAGE);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
            () -> new FormMasterBarang().setVisible(true));
    }
}
