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
import javax.swing.JTextField;

import service.Akses;
import service.DuplikatService;
import service.LoginService;

/**
 * P4. Penandaan transaksi "diduga duplikat" beserta alasan.
 * Transaksi lunas tidak diubah isinya dan tidak dihapus.
 */
public class FormPenandaanDuplikat extends JFrame {

    private static final int PEMILIK_ID = 1;

    private final DuplikatService service = new DuplikatService();

    private final JTable tabel = new JTable();
    private final JTextField txtAlasan = new JTextField(30);

    private Runnable onKembali =
        () -> new FormDashboardPemilik().setVisible(true);

    public FormPenandaanDuplikat() {

        if (!Akses.pastikan(this, LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Dugaan Duplikat");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JLabel judul = new JLabel("TRANSAKSI DIDUGA DUPLIKAT");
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

        add(new JScrollPane(tabel), BorderLayout.CENTER);

        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        bawah.add(new JLabel("Alasan:"));
        bawah.add(txtAlasan);

        JButton btnTandai = new JButton("Tandai Diduga Duplikat");
        btnTandai.addActionListener(e -> tandai());
        bawah.add(btnTandai);

        JButton btnMuat = new JButton("Muat Ulang");
        btnMuat.addActionListener(e -> segarkan());
        bawah.add(btnMuat);

        add(bawah, BorderLayout.SOUTH);

        setSize(820, 420);
        setLocationRelativeTo(null);

        segarkan();
    }

    public void setOnKembali(Runnable onKembali) {
        if (onKembali != null) {
            this.onKembali = onKembali;
        }
    }

    private void segarkan() {
        tabel.setModel(service.getPasanganDuplikat());
    }

    private void tandai() {

        int baris = tabel.getSelectedRow();

        if (baris < 0) {
            JOptionPane.showMessageDialog(this,
                "Pilih pasangan transaksi terlebih dahulu.",
                "Belum Ada Pilihan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String alasan = txtAlasan.getText().trim();

        if (alasan.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Alasan penandaan wajib diisi.",
                "Alasan Kosong", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int idA = Integer.parseInt(String.valueOf(
            tabel.getModel().getValueAt(baris, 0)));
        int idB = Integer.parseInt(String.valueOf(
            tabel.getModel().getValueAt(baris, 2)));

        int p = JOptionPane.showConfirmDialog(this,
            "Tandai kedua transaksi sebagai diduga duplikat?\n"
            + "Isi transaksi tidak diubah dan tidak dihapus.",
            "Konfirmasi", JOptionPane.YES_NO_OPTION);

        if (p != JOptionPane.YES_OPTION) {
            return;
        }

        if (!service.tandai(idA, idB, PEMILIK_ID, alasan)) {
            JOptionPane.showMessageDialog(this,
                "Gagal menandai. Transaksi mungkin sudah ditandai.",
                "Gagal", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JOptionPane.showMessageDialog(this,
            "Kedua transaksi ditandai diduga duplikat.\n"
            + "Alasan tercatat pada jejak perubahan.");

        txtAlasan.setText("");
        segarkan();
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
            () -> new FormPenandaanDuplikat().setVisible(true));
    }
}
