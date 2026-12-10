package form;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class FormApprovalHarga extends JFrame {

    private final int approverId;
    private final service.BarangService barangService =
            new service.BarangService();

    private Runnable onKembali = () -> new FormDashboardPemilik().setVisible(true);

    private JTable tabel;
    private DefaultTableModel model;

    public FormApprovalHarga(int approverId) {
        this.approverId = approverId;

        if (!service.Akses.pastikan(this,
                service.LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Persetujuan Harga Jual");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(850, 380);
        setLocationRelativeTo(null);

        JLabel judul = new JLabel("PERSETUJUAN HARGA JUAL DI BAWAH HARGA BELI");
        judul.setFont(judul.getFont().deriveFont(
                judul.getFont().getStyle() | java.awt.Font.BOLD, 16f));

        model = barangService.getPermintaanHargaMenunggu();
        tabel = new JTable(model);

        JButton btnSetujui = new JButton("Setujui");
        JButton btnTolak = new JButton("Tolak");
        JButton btnMuatUlang = new JButton("Muat Ulang");
        JButton btnKembali = new JButton("Kembali");

        btnSetujui.addActionListener(e -> proses(true));
        btnTolak.addActionListener(e -> proses(false));
        btnMuatUlang.addActionListener(e -> muatUlang());
        btnKembali.addActionListener(e -> {
            onKembali.run();
            dispose();
        });

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        panelTombol.add(btnSetujui);
        panelTombol.add(btnTolak);
        panelTombol.add(btnMuatUlang);
        panelTombol.add(btnKembali);

        setLayout(new BorderLayout(10, 10));
        add(judul, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);
        add(panelTombol, BorderLayout.SOUTH);
    }

    public void setOnKembali(Runnable onKembali) {
        if (onKembali != null) {
            this.onKembali = onKembali;
        }
    }

    private int idTerpilih() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            return -1;
        }
        Object nilai = model.getValueAt(baris, 0);
        if (nilai instanceof Number) {
            return ((Number) nilai).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(nilai));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void proses(boolean setujui) {
        int id = idTerpilih();
        if (id < 0) {
            JOptionPane.showMessageDialog(this,
                    "Pilih permintaan yang akan diproses.");
            return;
        }

        String konfirmasi = setujui ? "menyetujui" : "menolak";
        int p = JOptionPane.showConfirmDialog(this,
                "Yakin " + konfirmasi + " permintaan harga ini?",
                "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (p != JOptionPane.YES_OPTION) {
            return;
        }

        boolean berhasil = setujui
                ? barangService.setujuiPerubahanHarga(id, approverId)
                : barangService.tolakPerubahanHarga(id, approverId);

        if (berhasil) {
            JOptionPane.showMessageDialog(this,
                    "Permintaan harga berhasil "
                            + (setujui ? "disetujui" : "ditolak") + ".");
            muatUlang();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Gagal memproses permintaan. Mungkin sudah diproses.");
        }
    }

    private void muatUlang() {
        model = barangService.getPermintaanHargaMenunggu();
        tabel.setModel(model);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
                () -> new FormApprovalHarga(1).setVisible(true));
    }
}