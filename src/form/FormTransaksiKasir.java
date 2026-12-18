package form;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

import koneksi.Koneksi;
import model.Barang;
import model.DetailTransaksi;
import model.NonTunai;
import model.Pembayaran;
import model.Transaksi;
import model.Tunai;
import model.Struk;
import service.BarangService;
import service.LayananServer;
import service.NomorTransaksi;
import service.PenyimpananLokal;
import service.ShiftService;
import service.TransaksiService;
import sinkronasi.AntreanKirim;
import util.Format;

/**
 * Layar transaksi kasir.
 * GUI hanya memanggil objek; seluruh logika bisnis berada pada
 * kelas model dan service.
 */
public class FormTransaksiKasir extends JFrame {

    private static final LayananServer SERVER = new LayananServer();
    private static final AntreanKirim ANTREAN = new AntreanKirim();

    private static final int KASIR_ID = 2;
    private static final String NAMA_KASIR = "Rina";

    private final PenyimpananLokal penyimpanan = new PenyimpananLokal();
    private final BarangService barangService = new BarangService();
    private final ShiftService shiftService =
        new ShiftService(penyimpanan);
    private final TransaksiService transaksiService =
        new TransaksiService(penyimpanan);

    private Transaksi transaksi;
    private Barang barangDipilih;

    private final JTextField txtKode = new JTextField(10);
    private final JTextField txtNama = new JTextField(18);
    private final JTextField txtHarga = new JTextField(12);
    private final JLabel lblStok = new JLabel("-");
    private final JSpinner spJumlah = new JSpinner(
            new SpinnerNumberModel(1, 1, 999, 1));

    private final DefaultTableModel modelTabel =
        new DefaultTableModel(
            new Object[]{"Kode", "Nama Barang", "Harga", "Jumlah", "Subtotal"},
            0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

    private final JTable tabel = new JTable(modelTabel);

    private final JLabel lblSubtotal = new JLabel("Subtotal: Rp 0");
    private final JLabel lblDiskon = new JLabel("Diskon: Rp 0");
    private final JLabel lblTotal = new JLabel("Total: Rp 0");
    private final JLabel lblStatusKoneksi = new JLabel();
    private final JLabel lblNomor = new JLabel();

    public FormTransaksiKasir() {

        super("Sinar Mart - Transaksi Kasir");

        if (!service.Akses.pastikan(this,
                service.LoginService.PERAN_KASIR,
                service.LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        bangunTampilan();
        perbaruiStatusKoneksi();
        perbaruiStatusPenggunaDb(SERVER.isOnline());
        transaksi = buatTransaksiBaru();

        setSize(820, 640);
        setLocationRelativeTo(null);
    }

    // ---------------------------------------------------------------
    // Akses objek bersama (dipakai dashboard & riwayat)
    // ---------------------------------------------------------------

    public static LayananServer getServer() {
        return SERVER;
    }

    public static AntreanKirim getAntrean() {
        return ANTREAN;
    }

    public static String getStatusServer() {
        return SERVER.getStatus();
    }

    // ---------------------------------------------------------------
    // Tampilan
    // ---------------------------------------------------------------

    private void bangunTampilan() {

        setLayout(new BorderLayout(8, 8));

        add(buatPanelAtas(), BorderLayout.NORTH);
        add(buatPanelTengah(), BorderLayout.CENTER);
        add(buatPanelBawah(), BorderLayout.SOUTH);
    }

    private JPanel buatPanelAtas() {

        JPanel panel = new JPanel(new BorderLayout());

        JPanel kiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));

        JLabel judul = new JLabel("TRANSAKSI PENJUALAN");
        judul.setFont(judul.getFont().deriveFont(
                judul.getFont().getStyle() | Font.BOLD, 15f));

        kiri.add(judul);
        kiri.add(lblNomor);

        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));

        lblStatusKoneksi.setOpaque(true);
        lblStatusKoneksi.setBorder(
            BorderFactory.createEmptyBorder(4, 10, 4, 10));

        JButton btnSinkron = new JButton("Kirim Antrean");
        btnSinkron.addActionListener(e -> sinkronkanAntrean());

        JButton btnRiwayat = new JButton("Riwayat");
        btnRiwayat.addActionListener(e -> {
            new FormRiwayatTransaksi().setVisible(true);
            dispose();
        });

        JButton btnToggleKoneksi = new JButton("Ubah Koneksi");
        btnToggleKoneksi.addActionListener(e -> ubahStatusKoneksi());

        kanan.add(lblStatusKoneksi);
        kanan.add(btnToggleKoneksi);
        kanan.add(btnSinkron);
        kanan.add(btnRiwayat);

        panel.add(kiri, BorderLayout.WEST);
        panel.add(kanan, BorderLayout.EAST);
        panel.setBorder(
            BorderFactory.createEmptyBorder(8, 10, 0, 10));

        return panel;
    }

    private JPanel buatPanelTengah() {

        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(
            BorderFactory.createEmptyBorder(0, 10, 0, 10));

        panel.add(buatPanelPencarian(), BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(tabel);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buatPanelRingkasan(), BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buatPanelPencarian() {

        JPanel panel = new JPanel(new GridBagLayout());

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        panel.add(new JLabel("Kode Barang:"), c);

        c.gridx = 1;
        txtKode.addActionListener(e -> cariBarang());
        panel.add(txtKode, c);

        c.gridx = 2;
        JButton btnCari = new JButton("Cari");
        btnCari.addActionListener(e -> cariBarang());
        panel.add(btnCari, c);

        c.gridx = 3;
        panel.add(new JLabel("Stok:"), c);

        c.gridx = 4;
        panel.add(lblStok, c);

        c.gridx = 0;
        c.gridy = 1;
        panel.add(new JLabel("Nama Barang:"), c);

        c.gridx = 1;
        txtNama.setEditable(false);
        panel.add(txtNama, c);

        c.gridx = 2;
        panel.add(new JLabel("Harga:"), c);

        c.gridx = 3;
        c.gridwidth = 2;
        txtHarga.setEditable(false);
        panel.add(txtHarga, c);

        c.gridwidth = 1;
        c.gridx = 0;
        c.gridy = 2;
        panel.add(new JLabel("Jumlah:"), c);

        c.gridx = 1;
        panel.add(spJumlah, c);

        c.gridx = 2;
        c.gridwidth = 3;
        JButton btnTambah = new JButton("Tambah ke Keranjang");
        btnTambah.addActionListener(e -> tambahKeKeranjang());
        panel.add(btnTambah, c);

        return panel;
    }

    private JPanel buatPanelRingkasan() {

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 6));

        lblSubtotal.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        lblDiskon.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        lblTotal.setFont(new Font(Font.MONOSPACED, Font.BOLD, 15));

        panel.add(lblSubtotal);
        panel.add(lblDiskon);
        panel.add(lblTotal);

        return panel;
    }

    private JPanel buatPanelBawah() {

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        panel.setBorder(
            BorderFactory.createEmptyBorder(0, 10, 8, 10));

        JButton btnUbah = new JButton("Ubah Jumlah");
        btnUbah.addActionListener(e -> ubahJumlahItem());

        JButton btnHapus = new JButton("Batalkan Item");
        btnHapus.addActionListener(e -> batalkanItem());

        JButton btnBayar = new JButton("Bayar");
        btnBayar.addActionListener(e -> bayar());

        JButton btnKembali = new JButton("Kembali");
        btnKembali.addActionListener(e -> kembaliKeDashboard());

        panel.add(btnUbah);
        panel.add(btnHapus);
        panel.add(btnBayar);
        panel.add(btnKembali);

        return panel;
    }

    // ---------------------------------------------------------------
    // Aksi transaksi
    // ---------------------------------------------------------------

    private Transaksi buatTransaksiBaru() {

        String nomor = NomorTransaksi.berikutnya(
            penyimpanan, LocalDate.now());

        Transaksi baru = new Transaksi(nomor, NAMA_KASIR);

        lblNomor.setText("No: " + nomor);

        return baru;
    }

    private void cariBarang() {

        String kode = txtKode.getText().trim();

        if (kode.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Masukkan kode barang terlebih dahulu!",
                "Kode Kosong",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        Barang barang = barangService.cariBarang(kode);

        if (barang == null) {
            kosongkanPilihan();
            JOptionPane.showMessageDialog(this,
                "Barang dengan kode " + kode + " tidak ditemukan!",
                "Barang Tidak Ditemukan",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        if ("nonaktif".equals(barang.getAktif())) {
            kosongkanPilihan();
            JOptionPane.showMessageDialog(this,
                "Barang " + barang.getNama() + " sudah tidak dijual.",
                "Barang Nonaktif",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (barang.getStok() <= 0) {
            kosongkanPilihan();
            JOptionPane.showMessageDialog(this,
                "Stok " + barang.getNama() + " habis!",
                "Stok Habis",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        barangDipilih = barang;

        txtNama.setText(barang.getNama());
        txtHarga.setText(Format.rupiah(barang.getHargaJual()));
        lblStok.setText(String.valueOf(barang.getStok()));
    }

    private void kosongkanPilihan() {

        barangDipilih = null;
        txtNama.setText("");
        txtHarga.setText("");
        lblStok.setText("-");
    }

    private void tambahKeKeranjang() {

        if (barangDipilih == null) {
            JOptionPane.showMessageDialog(this,
                "Cari dan pilih barang terlebih dahulu!",
                "Belum Ada Barang",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        int jumlah = (int) spJumlah.getValue();

        try {
            transaksi.tambahBarang(barangDipilih, jumlah);
            segarkanKeranjang();

        } catch (IllegalArgumentException
                | IllegalStateException e) {

            JOptionPane.showMessageDialog(this,
                e.getMessage(),
                "Barang Ditolak",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        kosongkanPilihan();
        txtKode.setText("");
        spJumlah.setValue(1);
        txtKode.requestFocusInWindow();
    }

    private void ubahJumlahItem() {

        int baris = tabel.getSelectedRow();

        if (baris == -1) {
            JOptionPane.showMessageDialog(this,
                "Pilih barang pada keranjang yang ingin diubah jumlahnya!",
                "Belum Ada Pilihan",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        String kode = modelTabel.getValueAt(baris, 0).toString();
        int jumlahLama = ((Number) modelTabel.getValueAt(baris, 3)).intValue();

        int stok = jumlahLama;

        for (DetailTransaksi detail : transaksi.getDaftarBarang()) {
            if (detail.getBarang().getKode().equals(kode)) {
                stok = detail.getBarang().getStok();
                break;
            }
        }

        int maksimum = Math.max(stok, jumlahLama);

        JSpinner spinner = new JSpinner(
            new SpinnerNumberModel(jumlahLama, 1, maksimum, 1));

        Object[] pesan = {"Jumlah baru untuk " + kode + ":", spinner};

        int pilihan = JOptionPane.showConfirmDialog(this, pesan,
            "Ubah Jumlah",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.QUESTION_MESSAGE);

        if (pilihan != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            transaksi.ubahJumlah(kode, (int) spinner.getValue());
            segarkanKeranjang();

            if (baris < tabel.getRowCount()) {
                tabel.setRowSelectionInterval(baris, baris);
            }

        } catch (IllegalArgumentException
                | IllegalStateException e) {

            JOptionPane.showMessageDialog(this,
                e.getMessage(),
                "Gagal Mengubah Jumlah",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void batalkanItem() {

        int baris = tabel.getSelectedRow();

        if (baris == -1) {
            JOptionPane.showMessageDialog(this,
                "Pilih barang pada keranjang yang ingin dibatalkan!",
                "Belum Ada Pilihan",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        String kode = modelTabel.getValueAt(baris, 0).toString();

        int pilihan = JOptionPane.showConfirmDialog(this,
            "Apakah anda yakin ingin membatalkan item?",
            "Konfirmasi Batal Item",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE);

        if (pilihan != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            transaksi.hapusBarang(kode);
            segarkanKeranjang();

        } catch (IllegalArgumentException
                | IllegalStateException e) {

            JOptionPane.showMessageDialog(this,
                e.getMessage(),
                "Gagal Membatalkan",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void segarkanKeranjang() {

        modelTabel.setRowCount(0);

        for (DetailTransaksi detail : transaksi.getDaftarBarang()) {
            modelTabel.addRow(new Object[]{
                detail.getBarang().getKode(),
                detail.getBarang().getNama(),
                Format.angka(detail.getBarang().getHargaJual()),
                detail.getJumlah(),
                Format.angka(detail.getSubtotal())
            });
        }

        lblSubtotal.setText("Subtotal: "
                + Format.rupiah(transaksi.hitungSubtotal()));
        lblDiskon.setText("Diskon: "
                + Format.rupiah(transaksi.hitungDiskon()));
        lblTotal.setText("Total: "
                + Format.rupiah(transaksi.hitungTotal()));
    }

    private void bayar() {

        if (transaksi.getDaftarBarang().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Keranjang masih kosong!",
                "Tidak Dapat Membayar",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        int shiftId = shiftService.getShiftAktif(KASIR_ID);

        if (shiftId == -1) {
            JOptionPane.showMessageDialog(this,
                "Tidak ada shift aktif!\n"
                + "Silakan buka shift terlebih dahulu.",
                "Shift Belum Dibuka",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        FormPembayaran form =
            new FormPembayaran(this, transaksi.hitungTotal());

        form.setVisible(true);

        if (!form.isPembayaranBerhasil()) {
            return;
        }

        Pembayaran pembayaran;

        if ("tunai".equals(form.getMetodeBayar())) {
            pembayaran = new Tunai(
                transaksi.hitungTotal(), form.getNominalBayar());
        } else {
            pembayaran = new NonTunai(
                transaksi.hitungTotal(),
                form.getMetodeBayar(),
                form.getReferensi());
        }

        if (!pembayaran.prosesPembayaran()) {
            JOptionPane.showMessageDialog(this,
                "Pembayaran tidak valid!",
                "Pembayaran Ditolak",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            transaksi.lunasi();

        } catch (IllegalArgumentException
                | IllegalStateException e) {

            JOptionPane.showMessageDialog(this,
                e.getMessage(),
                "Transaksi Ditolak",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Kirim ke server; bila gagal masuk antrean
        String statusKirim = kirimKeServer(transaksi);

        try {
            penyimpanan.simpanTransaksi(
                transaksi, pembayaran, shiftId, statusKirim);

        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal menyimpan transaksi lokal: " + e.getMessage(),
                "Kesalahan Penyimpanan",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Database bersifat best effort; transaksi sudah aman di lokal
        transaksiService.simpanTransaksi(
            transaksi,
            shiftId,
            pembayaran.getMetode(),
            pembayaran.getNominalDibayar(),
            transaksi.getKunciUnik(),
            pembayaran.getReferensi()
        );

        JOptionPane.showMessageDialog(this,
            "PEMBAYARAN BERHASIL\n\n"
            + "Nomor    : " + transaksi.getNoTransaksi() + "\n"
            + "Metode   : " + pembayaran.getLabelMetode() + "\n"
            + "Total    : "
            + Format.rupiah(transaksi.hitungTotal()) + "\n"
            + "Dibayar  : "
            + Format.rupiah(pembayaran.getNominalDibayar()) + "\n"
            + "Kembali  : "
            + Format.rupiah(pembayaran.hitungKembalian()) + "\n"
            + "Status   : " + ("TERKIRIM".equals(statusKirim)
                ? "Terkirim ke server"
                : "Menunggu kirim (masuk antrean)"),
            "Transaksi Lunas",
            JOptionPane.INFORMATION_MESSAGE);

        tampilkanStruk(transaksi, pembayaran);

        transaksi = buatTransaksiBaru();
        segarkanKeranjang();
    }

    private String kirimKeServer(Transaksi trx) {

        LayananServer.HasilKirim hasil = SERVER.kirimTransaksi(
            trx.getKunciUnik(), trx.getNoTransaksi());

        switch (hasil) {

            case DITERIMA:
                trx.tandaiTerkirim();
                return Transaksi.KIRIM_TERKIRIM;

            case DUPLIKAT:
                // server sudah punya kunci ini, aman dianggap terkirim
                trx.tandaiTerkirim();
                return Transaksi.KIRIM_TERKIRIM;

            default:
                trx.tandaiMenungguKirim();
                ANTREAN.tambahAntrean(
                    trx.getKunciUnik(), trx.getNoTransaksi());
                return Transaksi.KIRIM_MENUNGGU;
        }
    }

    private void tampilkanStruk(Transaksi trx, Pembayaran pembayaran) {

        Struk struk = new Struk(trx, pembayaran);
        String isi = struk.buatStruk();

        File folder = new File("struk");

        if (!folder.exists()) {
            folder.mkdirs();
        }

        File berkas = new File(folder, trx.getNoTransaksi() + ".txt");

        try {
            struk.simpanStruk(berkas.getPath());
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                "Struk gagal disimpan: " + e.getMessage(),
                "Kesalahan Struk",
                JOptionPane.ERROR_MESSAGE);
        }

        JTextArea area = new JTextArea(isi);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JDialog dialog = new JDialog(this,
            "Pratinjau Struk " + trx.getNoTransaksi(), true);

        dialog.setLayout(new BorderLayout(6, 6));
        dialog.add(new JScrollPane(area), BorderLayout.CENTER);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JLabel info = new JLabel("Tersimpan: " + berkas.getPath());
        info.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));

        JButton btnSimpan = new JButton("Simpan .txt");
        btnSimpan.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(folder);
            chooser.setSelectedFile(berkas);

            if (chooser.showSaveDialog(dialog)
                    == JFileChooser.APPROVE_OPTION) {
                try {
                    struk.simpanStruk(
                        chooser.getSelectedFile().getPath());

                    JOptionPane.showMessageDialog(dialog,
                        "Struk disimpan di:\n"
                        + chooser.getSelectedFile().getPath());

                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(dialog,
                        "Gagal menyimpan: " + ex.getMessage());
                }
            }
        });

        JButton btnTutup = new JButton("Tutup");
        btnTutup.addActionListener(e -> dialog.dispose());

        tombol.add(info);
        tombol.add(btnSimpan);
        tombol.add(btnTutup);

        dialog.add(tombol, BorderLayout.SOUTH);

        dialog.setSize(430, 540);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ---------------------------------------------------------------
    // Koneksi & antrean
    // ---------------------------------------------------------------

    private void ubahStatusKoneksi() {

        boolean onlineBaru = !SERVER.isOnline();

        if (onlineBaru) {
            SERVER.nyalakanServer();
        } else {
            SERVER.matikanServer();
        }

        perbaruiStatusPenggunaDb(onlineBaru);

        if (onlineBaru && ANTREAN.getJumlahAntrean() > 0) {
            sinkronkanAntrean();
        }

        perbaruiStatusKoneksi();
    }

    private void perbaruiStatusPenggunaDb(boolean online) {

        String sql = "UPDATE pengguna SET aktif = ? WHERE id = ?";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, online ? "online" : "offline");
                ps.setInt(2, KASIR_ID);
                ps.executeUpdate();
            }

        } catch (SQLException e) {
            System.out.println(
                "Gagal memperbarui status pengguna: " + e.getMessage()
            );
        }
    }

    private void perbaruiStatusKoneksi() {

        if (SERVER.isOnline()) {
            lblStatusKoneksi.setText("ONLINE");
            lblStatusKoneksi.setBackground(new Color(0x2E7D32));
            lblStatusKoneksi.setForeground(Color.WHITE);
        } else {
            lblStatusKoneksi.setText("OFFLINE");
            lblStatusKoneksi.setBackground(new Color(0xC62828));
            lblStatusKoneksi.setForeground(Color.WHITE);
        }
    }

    private void sinkronkanAntrean() {

        if (!SERVER.isOnline()) {
            JOptionPane.showMessageDialog(this,
                "Server masih OFFLINE.\n"
                + "Sambungkan koneksi terlebih dahulu.",
                "Tidak Dapat Sinkronisasi",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        int jumlah = ANTREAN.getJumlahAntrean();

        if (jumlah == 0) {
            JOptionPane.showMessageDialog(this,
                "Tidak ada transaksi dalam antrean.");
            return;
        }

        int terkirim = ANTREAN.kirimSemua(SERVER);

        for (Map<String, Object> trx
                : penyimpanan.semuaTransaksi()) {

            String kunci = PenyimpananLokal.teks(trx, "kunci");

            if (SERVER.isKunciDiterima(kunci)
                    && !"TERKIRIM".equals(
                        PenyimpananLokal.teks(trx, "statusKirim"))) {

                penyimpanan.perbaruiStatusKirim(kunci, "TERKIRIM");
            }
        }

        JOptionPane.showMessageDialog(this,
            "Sinkronisasi selesai.\n"
            + "Terkirim: " + terkirim + " transaksi\n"
            + "Sisa antrean: " + ANTREAN.getJumlahAntrean() + "\n"
            + "Total data di server: "
            + SERVER.getJumlahDataServer()
            + "\n\nKirim ulang tidak membuat transaksi ganda "
            + "karena kunci unik diabaikan server.");
    }

    private void kembaliKeDashboard() {

        int pilihan = JOptionPane.showConfirmDialog(
            this,
            "Yakin ingin kembali ke dashboard?\n"
            + "Keranjang yang belum dibayar akan hilang.",
            "Konfirmasi",
            JOptionPane.YES_NO_OPTION
        );

        if (pilihan == JOptionPane.YES_OPTION) {
            new FormDashboardKasir().setVisible(true);
            dispose();
        }
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
            () -> new FormTransaksiKasir().setVisible(true));
    }
}
