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

public class FormApprovalRetur extends JFrame {

    private final int approverId;
    private final service.ReturService returService =
            new service.ReturService();

    private Runnable onKembali = () -> new FormDashboardPemilik().setVisible(true);

    private JTable tabel;
    private DefaultTableModel model;

    public FormApprovalRetur(int approverId) {
        this.approverId = approverId;

        if (!service.Akses.pastikan(this,
                service.LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        setTitle("Sinar Mart - Persetujuan Retur");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(900, 400);
        setLocationRelativeTo(null);

        JLabel judul = new JLabel("PERSETUJUAN RETUR BARANG");
        judul.setFont(judul.getFont().deriveFont(
                judul.getFont().getStyle() | java.awt.Font.BOLD, 16f));

        model = returService.getReturMenunggu();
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

    private String nilaiTerpilih(int kolom) {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            return "";
        }
        return String.valueOf(model.getValueAt(baris, kolom));
    }

    private void proses(boolean setujui) {
        int id = idTerpilih();
        if (id < 0) {
            JOptionPane.showMessageDialog(this,
                    "Pilih retur yang akan diproses.");
            return;
        }

        String konfirmasi = setujui ? "menyetujui" : "menolak";
        int p = JOptionPane.showConfirmDialog(this,
                "Yakin " + konfirmasi + " retur ini?",
                "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (p != JOptionPane.YES_OPTION) {
            return;
        }

        String kodePengganti = null;
        int jumlahPengganti = 0;

        if (setujui && "tukar_barang".equals(nilaiTerpilih(6))) {

            String kode = JOptionPane.showInputDialog(this,
                    "Kode barang pengganti:",
                    nilaiTerpilih(3));

            if (kode == null) {
                return;
            }

            if (kode.trim().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Kode barang pengganti wajib diisi!");
                return;
            }

            String jumlah = JOptionPane.showInputDialog(this,
                    "Jumlah barang pengganti:",
                    nilaiTerpilih(5));

            if (jumlah == null) {
                return;
            }

            try {
                jumlahPengganti = Integer.parseInt(jumlah.trim());
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this,
                        "Jumlah pengganti harus berupa angka!");
                return;
            }

            if (jumlahPengganti <= 0) {
                JOptionPane.showMessageDialog(this,
                        "Jumlah pengganti harus lebih dari 0!");
                return;
            }

            kodePengganti = kode.trim();
        }

        boolean berhasil = setujui
                ? returService.setujuiRetur(
                        id, approverId, kodePengganti, jumlahPengganti)
                : returService.tolakRetur(id, approverId);

        if (berhasil) {
            JOptionPane.showMessageDialog(this,
                    "Retur berhasil " + (setujui ? "disetujui" : "ditolak") + ".");
            muatUlang();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Gagal memproses retur. Retur mungkin sudah diproses.");
        }
    }

    private void muatUlang() {
        model = returService.getReturMenunggu();
        tabel.setModel(model);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
                () -> new FormApprovalRetur(1).setVisible(true));
    }
}