package form;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public class FormDashboardPemilik extends JFrame {

    public FormDashboardPemilik() {
        setTitle("Sinar Mart - Dashboard Pemilik");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 260);
        setLocationRelativeTo(null);

        JLabel judul = new JLabel("DASHBOARD PEMILIK");
        judul.setFont(judul.getFont().deriveFont(
                judul.getFont().getStyle() | java.awt.Font.BOLD, 18f));

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));

        JButton btnRiwayat = new JButton("Riwayat Transaksi");
        btnRiwayat.addActionListener(e -> {
            FormRiwayatTransaksi form = new FormRiwayatTransaksi();
            form.setOnKembali(() -> new FormDashboardPemilik().setVisible(true));
            form.setVisible(true);
            dispose();
        });

        JButton btnApprovalRetur = new JButton("Persetujuan Retur");
        btnApprovalRetur.addActionListener(e -> {
            FormApprovalRetur form = new FormApprovalRetur(1);
            form.setOnKembali(() -> new FormDashboardPemilik().setVisible(true));
            form.setVisible(true);
            dispose();
        });

        JButton btnApprovalHarga = new JButton("Persetujuan Harga");
        btnApprovalHarga.addActionListener(e -> {
            FormApprovalHarga form = new FormApprovalHarga(1);
            form.setOnKembali(() -> new FormDashboardPemilik().setVisible(true));
            form.setVisible(true);
            dispose();
        });

        JButton btnShift = new JButton("Shift");
        btnShift.addActionListener(e -> {
            FormShiftKasir form = new FormShiftKasir();
            form.setOnKembali(() -> new FormDashboardPemilik().setVisible(true));
            form.setVisible(true);
            dispose();
        });

        JButton btnServer = new JButton("Status Server: "
                + FormTransaksiKasir.getStatusServer());
        btnServer.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Status server saat ini: "
                        + FormTransaksiKasir.getStatusServer()));

        JButton btnLogout = new JButton("Log Out");
        btnLogout.addActionListener(e -> {
            int p = JOptionPane.showConfirmDialog(this,
                    "Yakin ingin log out?", "Konfirmasi",
                    JOptionPane.YES_NO_OPTION);
            if (p == JOptionPane.YES_OPTION) {
                new FormLogin().setVisible(true);
                dispose();
            }
        });

        panelTombol.add(btnRiwayat);
        panelTombol.add(btnShift);
        panelTombol.add(btnApprovalRetur);
        panelTombol.add(btnApprovalHarga);
        panelTombol.add(btnServer);
        panelTombol.add(btnLogout);

        setLayout(new BorderLayout(10, 10));
        add(judul, BorderLayout.NORTH);
        add(panelTombol, BorderLayout.CENTER);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
                () -> new FormDashboardPemilik().setVisible(true));
    }
}