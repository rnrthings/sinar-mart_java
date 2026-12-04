package form;

import koneksi.Koneksi;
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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class FormDashboardPemasok extends JFrame {

    private final JTable tabel = new JTable();

    public FormDashboardPemasok() {
        setTitle("Sinar Mart - Dashboard Pemasok");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(520, 320);
        setLocationRelativeTo(null);

        JLabel judul = new JLabel("DASHBOARD PEMASOK");
        judul.setFont(judul.getFont().deriveFont(
                judul.getFont().getStyle() | java.awt.Font.BOLD, 18f));

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"ID", "Nama", "Kontak"}, 0);
        tabel.setModel(model);
        muatPemasok(model);

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> muatPemasok(model));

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

        panelTombol.add(btnRefresh);
        panelTombol.add(btnLogout);

        setLayout(new BorderLayout(10, 10));
        add(judul, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);
        add(panelTombol, BorderLayout.SOUTH);
    }

    private void muatPemasok(DefaultTableModel model) {
        model.setRowCount(0);
        String sql = "SELECT id, nama, kontak FROM pemasok ORDER BY nama";

        try (Connection conn = Koneksi.getConnection()) {
            if (conn == null) {
                return;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                            rs.getInt("id"),
                            rs.getString("nama"),
                            rs.getString("kontak")
                    });
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Gagal memuat pemasok: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
                () -> new FormDashboardPemasok().setVisible(true));
    }
}