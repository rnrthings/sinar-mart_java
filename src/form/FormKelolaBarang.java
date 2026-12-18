package form;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;

import model.Barang;
import service.Akses;
import service.BarangService;
import service.LoginService;
import util.Format;

/**
 * Form Pemilik untuk mengatur harga jual dan stok minimum barang,
 * serta menonaktifkan barang. Harga jual di bawah harga beli ditolak
 * kecuali pemilik memberi otorisasi khusus.
 */
public class FormKelolaBarang extends JFrame {

    private static final int PEMILIK_ID = 1;

    private final BarangService barangService = new BarangService();

    private final JTable tabelBarang = new JTable();
    private final JTextField txtHargaJual = new JTextField(12);
    private final JTextField txtStokMinimum = new JTextField(8);
    private final JTextField txtAlasan = new JTextField(24);
    private final JCheckBox chkOtorisasi = new JCheckBox(
        "Otorisasi khusus (harga jual < harga beli)");
    private final JLabel lblInfo = new JLabel("Pilih barang di tabel.");

    private Runnable onKembali =
        () -> new FormDashboardPemilik().setVisible(true);

    public FormKelolaBarang() {

        if (!Akses.pastikan(this, LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Kelola Harga & Stok Barang");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JLabel judul = new JLabel("KELOLA HARGA JUAL, STOK MINIMUM & STATUS BARANG");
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

        tabelBarang.setDefaultEditor(Object.class, null);
        tabelBarang.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiForm();
            }
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Harga & Stok"),
            BorderFactory.createEmptyBorder(6, 8, 6, 8)));

        form.add(new JLabel("Harga Jual:"));
        form.add(txtHargaJual);
        form.add(new JLabel("Stok Minimum:"));
        form.add(txtStokMinimum);
        form.add(new JLabel("Otorisasi:"));
        form.add(chkOtorisasi);
        form.add(new JLabel("Alasan otorisasi:"));
        form.add(txtAlasan);

        txtAlasan.setEnabled(false);
        chkOtorisasi.addActionListener(e ->
            txtAlasan.setEnabled(chkOtorisasi.isSelected()));

        JButton btnUbahHarga = new JButton("Ubah Harga");
        btnUbahHarga.addActionListener(e -> ubahHarga());
        JButton btnNonaktifkan = new JButton("Nonaktifkan");
        btnNonaktifkan.addActionListener(e -> nonaktifkan());
        JButton btnMuat = new JButton("Muat Ulang");
        btnMuat.addActionListener(e -> muatUlang());

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        tombol.add(btnUbahHarga);
        tombol.add(btnNonaktifkan);
        tombol.add(btnMuat);

        JPanel bawah = new JPanel(new BorderLayout(0, 6));
        bawah.add(lblInfo, BorderLayout.NORTH);
        bawah.add(form, BorderLayout.CENTER);
        bawah.add(tombol, BorderLayout.SOUTH);

        JPanel isi = new JPanel(new BorderLayout(8, 8));
        isi.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        isi.add(atas, BorderLayout.NORTH);
        isi.add(new JScrollPane(tabelBarang), BorderLayout.CENTER);
        isi.add(bawah, BorderLayout.SOUTH);

        setContentPane(isi);
        setSize(1000, 620);
        setLocationRelativeTo(null);

        muatUlang();
    }

    public void setOnKembali(Runnable onKembali) {
        if (onKembali != null) {
            this.onKembali = onKembali;
        }
    }

    private void muatUlang() {
        tabelBarang.setModel(barangService.getTabelBarang());
        tabelBarang.setDefaultEditor(Object.class, null);
        tabelBarang.clearSelection();
        lblInfo.setText("Pilih barang di tabel.");
        txtHargaJual.setText("");
        txtStokMinimum.setText("");
        txtAlasan.setText("");
        chkOtorisasi.setSelected(false);
        txtAlasan.setEnabled(false);
    }

    private void isiForm() {

        int baris = tabelBarang.getSelectedRow();

        if (baris < 0) {
            return;
        }

        String kode = String.valueOf(
            tabelBarang.getModel().getValueAt(baris, 0));
        Barang barang = barangService.cariBarang(kode);

        if (barang == null) {
            return;
        }

        lblInfo.setText("Kode: " + barang.getKode()
            + " | Nama: " + barang.getNama()
            + " | Harga beli: " + Format.rupiah(barang.getHargaBeli())
            + " | Stok: " + barang.getStok()
            + " | Status: " + barang.getAktif());

        txtHargaJual.setText(Format.angka(barang.getHargaJual()));
        txtStokMinimum.setText(String.valueOf(barang.getStokMinimum()));
        txtAlasan.setText("");
        chkOtorisasi.setSelected(false);
        txtAlasan.setEnabled(false);
    }

    private void ubahHarga() {

        int baris = tabelBarang.getSelectedRow();

        if (baris < 0) {
            peringatan("Pilih barang terlebih dahulu.");
            return;
        }

        String kode = String.valueOf(
            tabelBarang.getModel().getValueAt(baris, 0));
        Barang barang = barangService.cariBarang(kode);

        if (barang == null) {
            peringatan("Barang tidak ditemukan.");
            return;
        }

        double hargaJual;
        int stokMinimum;

        try {
            hargaJual = parseAngka(txtHargaJual.getText());
            stokMinimum = parseBulat(txtStokMinimum.getText());
        } catch (NumberFormatException e) {
            peringatan("Harga jual dan stok minimum harus berupa angka.");
            return;
        }

        if (hargaJual < 0 || stokMinimum < 0) {
            peringatan("Harga jual dan stok minimum tidak boleh negatif.");
            return;
        }

        boolean diBawahBeli = hargaJual < barang.getHargaBeli();
        String alasan = txtAlasan.getText().trim();

        if (diBawahBeli && !chkOtorisasi.isSelected()) {
            JOptionPane.showMessageDialog(this,
                "Harga jual tidak boleh lebih rendah dari harga beli "
                + "tanpa otorisasi khusus.",
                "Harga Jual Ditolak", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (diBawahBeli && alasan.isEmpty()) {
            peringatan("Alasan otorisasi khusus wajib diisi.");
            return;
        }

        boolean berhasil;

        if (diBawahBeli) {
            if (!barangService.ajukanPerubahanHarga(
                    kode, hargaJual, PEMILIK_ID, alasan)) {
                String pesan = barangService.getPesanTerakhir();
                peringatan(pesan.isEmpty()
                    ? "Gagal mengajukan perubahan harga." : pesan);
                return;
            }

            int idPermintaan = barangService
                .getIdPermintaanHargaMenunggu(kode, hargaJual);

            if (idPermintaan < 0 || !barangService
                    .setujuiPerubahanHarga(idPermintaan, PEMILIK_ID)) {
                peringatan("Gagal menyetujui perubahan harga.");
                return;
            }

            berhasil = barangService.updateBarang(kode, barang.getNama(),
                barang.getKategori(), barang.getSatuan(),
                barang.getHargaBeli(), hargaJual, barang.getStok(),
                stokMinimum, barang.getAktif(), PEMILIK_ID, true);
        } else {
            berhasil = barangService.updateBarang(kode, barang.getNama(),
                barang.getKategori(), barang.getSatuan(),
                barang.getHargaBeli(), hargaJual, barang.getStok(),
                stokMinimum, barang.getAktif(), PEMILIK_ID);
        }

        if (!berhasil) {
            String pesan = barangService.getPesanTerakhir();
            peringatan(pesan.isEmpty()
                ? "Gagal menyimpan perubahan harga." : pesan);
            return;
        }

        JOptionPane.showMessageDialog(this,
            "Harga jual dan stok minimum tersimpan.");
        muatUlang();
        pilihBaris(kode);
    }

    private void nonaktifkan() {

        int baris = tabelBarang.getSelectedRow();

        if (baris < 0) {
            peringatan("Pilih barang terlebih dahulu.");
            return;
        }

        String kode = String.valueOf(
            tabelBarang.getModel().getValueAt(baris, 0));
        Barang barang = barangService.cariBarang(kode);

        if (barang == null) {
            peringatan("Barang tidak ditemukan.");
            return;
        }

        if ("nonaktif".equals(barang.getAktif())) {
            JOptionPane.showMessageDialog(this, "Barang sudah nonaktif.");
            return;
        }

        int pilih = JOptionPane.showConfirmDialog(this,
            "Yakin menonaktifkan barang " + kode + " - "
            + barang.getNama() + "?\n"
            + "Barang nonaktif tidak dapat dijual di kasir.",
            "Konfirmasi Nonaktifkan", JOptionPane.YES_NO_OPTION);

        if (pilih != JOptionPane.YES_OPTION) {
            return;
        }

        boolean berhasil = barangService.updateBarang(kode, barang.getNama(),
            barang.getKategori(), barang.getSatuan(), barang.getHargaBeli(),
            barang.getHargaJual(), barang.getStok(),
            barang.getStokMinimum(), "nonaktif", PEMILIK_ID, true);

        if (!berhasil) {
            String pesan = barangService.getPesanTerakhir();
            peringatan(pesan.isEmpty()
                ? "Gagal menonaktifkan barang." : pesan);
            return;
        }

        JOptionPane.showMessageDialog(this, "Barang dinonaktifkan.");
        muatUlang();
        pilihBaris(kode);
    }

    private void pilihBaris(String kode) {
        for (int i = 0; i < tabelBarang.getRowCount(); i++) {
            if (kode.equals(String.valueOf(
                    tabelBarang.getModel().getValueAt(i, 0)))) {
                tabelBarang.setRowSelectionInterval(i, i);
                return;
            }
        }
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
            () -> new FormKelolaBarang().setVisible(true));
    }
}
