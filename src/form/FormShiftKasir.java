package form;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import model.RekapShift;
import service.ShiftService;
import util.Format;

/**
 * Layar buka shift dan tutup shift kasir.
 * Menampilkan uang fisik, uang seharusnya, dan selisih kas;
 * shift yang sudah ditutup terkunci dan tidak dapat diubah.
 */
public class FormShiftKasir extends JFrame {

    private final ShiftService shiftService = new ShiftService();
    private final int kasirId = 2;

    private final JLabel lblStatus = new JLabel();
    private final JLabel lblInfo = new JLabel(" ");
    private final JTextField txtModalAwal = new JTextField(14);

    private final JButton btnBukaShift = new JButton("Buka Shift");
    private final JButton btnTutupShift = new JButton("Tutup Shift");

    private Runnable onKembali =
        () -> new FormDashboardKasir().setVisible(true);

    public FormShiftKasir() {

        if (!service.Akses.pastikan(this,
                service.LoginService.PERAN_KASIR,
                service.LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Shift Kasir");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        bangunTampilan();
        tampilkanStatusShift();

        setSize(480, 340);
        setLocationRelativeTo(null);
    }

    private void bangunTampilan() {

        setLayout(new BorderLayout(10, 10));

        JLabel judul = new JLabel("SINARMART - SHIFT KASIR");
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 15f));
        judul.setBorder(
            BorderFactory.createEmptyBorder(12, 14, 0, 14));

        add(judul, BorderLayout.NORTH);

        JPanel tengah = new JPanel(new GridBagLayout());

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 10, 6, 10);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        tengah.add(lblStatus, c);

        c.gridwidth = 1;
        c.gridy = 1;
        tengah.add(new JLabel("Modal Awal:"), c);

        c.gridx = 1;
        tengah.add(txtModalAwal, c);

        c.gridx = 0;
        c.gridwidth = 2;
        c.gridy = 2;
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tombol.add(btnBukaShift);
        tombol.add(btnTutupShift);
        tengah.add(tombol, c);

        c.gridy = 3;
        tengah.add(lblInfo, c);

        add(tengah, BorderLayout.CENTER);

        btnBukaShift.addActionListener(e -> bukaShift());
        btnTutupShift.addActionListener(e -> tutupShift());

        JButton btnKembali = new JButton("Kembali");
        btnKembali.addActionListener(e -> {
            onKembali.run();
            dispose();
        });

        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bawah.add(btnKembali);
        add(bawah, BorderLayout.SOUTH);
    }

    public void setOnKembali(Runnable onKembali) {
        if (onKembali != null) {
            this.onKembali = onKembali;
        }
    }

    private void tampilkanStatusShift() {

        int shiftId = shiftService.getShiftAktif(kasirId);

        if (shiftId != -1) {

            lblStatus.setText(
                "STATUS: SHIFT AKTIF (ID: " + shiftId + ")");

            btnBukaShift.setEnabled(false);
            btnTutupShift.setEnabled(true);

        } else {

            lblStatus.setText("STATUS: BELUM ADA SHIFT AKTIF");

            btnBukaShift.setEnabled(true);
            btnTutupShift.setEnabled(false);

            lblInfo.setText(
                "Shift yang sudah ditutup terkunci dan tidak dapat diubah.");
        }
    }

    private void bukaShift() {

        String input = txtModalAwal.getText().trim();

        if (input.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Masukkan modal awal laci kasir!",
                "Modal Kosong",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        double modalAwal;

        try {
            modalAwal = Double.parseDouble(input.replace(".", ""));

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                "Modal awal harus berupa angka!",
                "Input Tidak Valid",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (modalAwal < 0) {
            JOptionPane.showMessageDialog(this,
                "Modal awal tidak boleh negatif!",
                "Input Tidak Valid",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        boolean berhasil = shiftService.bukaShift(kasirId, modalAwal);

        if (!berhasil) {
            JOptionPane.showMessageDialog(this,
                "Gagal membuka shift!\n"
                + "Kasir masih memiliki satu shift terbuka.\n"
                + "Satu kasir hanya boleh memiliki satu shift aktif.",
                "Shift Ditolak",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        JOptionPane.showMessageDialog(this,
            "Shift berhasil dibuka.\n"
            + "Modal awal: " + Format.rupiah(modalAwal));

        txtModalAwal.setText("");
        tampilkanStatusShift();
    }

    private void tutupShift() {

        String input = JOptionPane.showInputDialog(
            this,
            "Masukkan jumlah uang fisik di laci kasir:",
            "Tutup Shift",
            JOptionPane.QUESTION_MESSAGE
        );

        if (input == null) {
            return;
        }

        double uangFisik;

        try {
            uangFisik = Double.parseDouble(input.trim().replace(".", ""));

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                "Masukkan nominal berupa angka!",
                "Input Tidak Valid",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (uangFisik < 0) {
            JOptionPane.showMessageDialog(this,
                "Uang fisik tidak boleh negatif!",
                "Input Tidak Valid",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        String catatan = JOptionPane.showInputDialog(this,
            "Catatan kas (opsional).\n"
            + "Sertakan waktu, tujuan, dan persetujuan bila ada pengambilan.",
            "Catatan Kas", JOptionPane.QUESTION_MESSAGE);

        if (catatan == null) {
            catatan = "";
        }

        RekapShift rekap = shiftService.tutupShift(
            kasirId, uangFisik, catatan);

        if (rekap == null) {
            JOptionPane.showMessageDialog(this,
                "Gagal menutup shift!\n"
                + "Tidak ada shift aktif.",
                "Tutup Shift Gagal",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        String selisih = rekap.getSelisih() == 0
                ? "SESUAI (Rp 0)"
                : (rekap.getSelisih() > 0
                    ? "LEBIH " + Format.rupiah(rekap.getSelisih())
                    : "KURANG "
                        + Format.rupiah(-rekap.getSelisih()));

        JOptionPane.showMessageDialog(this,
            "SHIFT DITUTUP DAN TERKUNCI\n\n"
            + "Modal awal        : "
            + Format.rupiah(rekap.getModalAwal()) + "\n"
            + "Penjualan tunai   : "
            + Format.rupiah(rekap.getPenjualanTunai()) + "\n"
            + "Penjualan non-tunai: "
            + Format.rupiah(rekap.getPenjualanNonTunai()) + "\n"
            + "Jumlah transaksi  : "
            + rekap.getJumlahTransaksi() + "\n"
            + "Uang seharusnya   : "
            + Format.rupiah(rekap.getUangSeharusnya()) + "\n"
            + "Uang fisik        : "
            + Format.rupiah(rekap.getUangFisik()) + "\n"
            + "Selisih           : " + selisih + "\n"
            + "Catatan kas       : "
            + (catatan.trim().isEmpty() ? "-" : catatan) + "\n"
            + (ShiftService.perluKlarifikasi(catatan)
                ? "STATUS CATATAN    : PERLU KLARIFIKASI"
                : "STATUS CATATAN    : lengkap"),
            "Rekap Tutup Shift",
            JOptionPane.INFORMATION_MESSAGE
        );

        lblInfo.setText("Terakhir: selisih " + selisih
            + (ShiftService.perluKlarifikasi(catatan)
                ? " | catatan perlu klarifikasi" : ""));
        tampilkanStatusShift();
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
            () -> new FormShiftKasir().setVisible(true));
    }
}
