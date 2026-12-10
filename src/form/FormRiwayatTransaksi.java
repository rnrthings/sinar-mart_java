package form;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import service.LayananServer;
import service.PenyimpananLokal;
import service.TransaksiService;
import sinkronasi.AntreanKirim;
import util.Format;

/**
 * Riwayat transaksi lokal kasir.
 * Menampilkan status pengiriman setiap transaksi
 * (Menunggu kirim / Terkirim) dan tombol kirim ulang antrean.
 */
public class FormRiwayatTransaksi extends JFrame {

    private final TransaksiService transaksiService =
        new TransaksiService();

    private final PenyimpananLokal penyimpanan = new PenyimpananLokal();

    private final JTable tabel = new JTable();

    private final JLabel lblRingkasan = new JLabel();

    private Runnable onKembali =
        () -> new FormDashboardKasir().setVisible(true);

    public FormRiwayatTransaksi() {

        if (!service.Akses.pastikan(this,
                service.LoginService.PERAN_KASIR,
                service.LoginService.PERAN_ADMIN,
                service.LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Riwayat Transaksi Lokal");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JLabel judul = new JLabel("RIWAYAT TRANSAKSI LOKAL");
        judul.setFont(judul.getFont().deriveFont(
                judul.getFont().getStyle() | java.awt.Font.BOLD, 16f));
        judul.setBorder(javax.swing.BorderFactory.createEmptyBorder(
                10, 10, 0, 10));

        add(judul, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(javax.swing.BorderFactory.createEmptyBorder(
                0, 10, 0, 10));

        add(scroll, BorderLayout.CENTER);

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> tampilkanRiwayat());

        JButton btnKirim = new JButton("Kirim Ulang Antrean");
        btnKirim.addActionListener(e -> kirimUlang());

        JButton btnHapus = new JButton("Hapus Transaksi");
        btnHapus.addActionListener(e -> hapusTransaksi());

        JButton btnKembali = new JButton("Kembali");
        btnKembali.addActionListener(e -> {
            onKembali.run();
            dispose();
        });

        JPanel bawah = new JPanel(new BorderLayout());

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tombol.add(btnRefresh);
        tombol.add(btnKirim);
        tombol.add(btnHapus);
        tombol.add(btnKembali);

        lblRingkasan.setBorder(
            javax.swing.BorderFactory.createEmptyBorder(0, 10, 8, 10));

        bawah.add(tombol, BorderLayout.NORTH);
        bawah.add(lblRingkasan, BorderLayout.SOUTH);

        add(bawah, BorderLayout.SOUTH);

        tampilkanRiwayat();

        setSize(860, 460);
        setLocationRelativeTo(null);
    }

    public void setOnKembali(Runnable onKembali) {
        if (onKembali != null) {
            this.onKembali = onKembali;
        }
    }

    private void tampilkanRiwayat() {

        DefaultTableModel model = transaksiService.getRiwayatTransaksi();

        tabel.setModel(model);

        int menunggu = penyimpanan.hitungStatusKirim(
                "MENUNGGU");

        lblRingkasan.setText(
            "Total transaksi tersimpan: " + model.getRowCount()
            + "   |   Menunggu kirim: " + menunggu
            + "   |   Data server: "
            + FormTransaksiKasir.getServer().getJumlahDataServer()
        );

        if (tabel.getColumnCount() >= 9) {
            tabel.getColumnModel().getColumn(8)
                .setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
                    @Override
                    public java.awt.Component getTableCellRendererComponent(
                            JTable table, Object value, boolean isSelected,
                            boolean hasFocus, int row, int column) {

                        java.awt.Component c = super
                            .getTableCellRendererComponent(table, value,
                                isSelected, hasFocus, row, column);

                        if (!isSelected) {
                            c.setForeground("Terkirim".equals(value)
                                ? new java.awt.Color(0, 128, 0)
                                : new java.awt.Color(180, 95, 6));
                        }

                        return c;
                    }
                });

            for (int kolom = 3; kolom <= 5; kolom++) {
                tabel.getColumnModel().getColumn(kolom)
                    .setCellRenderer(
                        new javax.swing.table.DefaultTableCellRenderer() {
                            @Override
                            public java.awt.Component
                                    getTableCellRendererComponent(
                                    JTable table, Object value,
                                    boolean isSelected, boolean hasFocus,
                                    int row, int column) {

                                Object tampil = value instanceof Number
                                    ? Format.rupiah(
                                        ((Number) value).doubleValue())
                                    : value;

                                return super.getTableCellRendererComponent(
                                    table, tampil, isSelected,
                                    hasFocus, row, column);
                            }
                        });
            }
        }
    }

    private void hapusTransaksi() {

        int baris = tabel.getSelectedRow();

        if (baris == -1) {
            JOptionPane.showMessageDialog(this,
                "Pilih transaksi pada tabel yang ingin dihapus!",
                "Belum Ada Pilihan",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        int model = tabel.convertRowIndexToModel(baris);

        String no = String.valueOf(tabel.getModel().getValueAt(model, 0));
        String status = String.valueOf(tabel.getModel().getValueAt(model, 7));

        if (!"Belum lunas".equals(status)) {
            JOptionPane.showMessageDialog(this,
                "Hanya transaksi yang belum lunas yang boleh dihapus.\n"
                + "Transaksi lunas dikoreksi melalui retur.",
                "Tidak Dapat Dihapus",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        int pilihan = JOptionPane.showConfirmDialog(this,
            "Hapus transaksi " + no + "?",
            "Konfirmasi Hapus",
            JOptionPane.YES_NO_OPTION);

        if (pilihan != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boolean terhapus = transaksiService.hapusTransaksi(no);

            if (!terhapus) {
                JOptionPane.showMessageDialog(this,
                    "Transaksi " + no + " tidak ditemukan.",
                    "Gagal Menghapus",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }

            tampilkanRiwayat();

            JOptionPane.showMessageDialog(this,
                "Transaksi " + no + " berhasil dihapus.",
                "Transaksi Dihapus",
                JOptionPane.INFORMATION_MESSAGE);

        } catch (IllegalStateException e) {
            JOptionPane.showMessageDialog(this,
                e.getMessage(),
                "Tidak Dapat Dihapus",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void kirimUlang() {

        LayananServer server = FormTransaksiKasir.getServer();
        server.nyalakanServer();

        AntreanKirim antrean = FormTransaksiKasir.getAntrean();

        int jumlah = antrean.getJumlahAntrean();

        if (jumlah == 0) {
            JOptionPane.showMessageDialog(this,
                "Tidak ada transaksi dalam antrean.");
            return;
        }

        int terkirim = antrean.kirimSemua(server);

        for (java.util.Map<String, Object> entri
                : antrean.getDaftarAntrean()) {
            // entri yang masih tersisa berarti belum terkirim
            System.out.println("Masih menunggu: "
                + PenyimpananLokal.teks(entri, "no"));
        }

        // Perbarui status transaksi yang sudah dikonfirmasi server
        for (java.util.Map<String, Object> trx
                : penyimpanan.semuaTransaksi()) {

            String kunci = PenyimpananLokal.teks(trx, "kunci");

            if (server.isKunciDiterima(kunci)
                    && !"TERKIRIM".equals(
                        PenyimpananLokal.teks(trx, "statusKirim"))) {

                penyimpanan.perbaruiStatusKirim(kunci, "TERKIRIM");
            }
        }

        tampilkanRiwayat();

        JOptionPane.showMessageDialog(this,
            "Sinkronisasi selesai.\n"
            + "Terkirim: " + terkirim
            + "\nSisa antrean: " + antrean.getJumlahAntrean()
            + "\nTotal data di server: "
            + server.getJumlahDataServer());
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
            () -> new FormRiwayatTransaksi().setVisible(true));
    }
}
