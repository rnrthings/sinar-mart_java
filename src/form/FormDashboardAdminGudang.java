package form;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import model.Barang;
import service.BarangService;

public class FormDashboardAdminGudang extends JFrame {

    public FormDashboardAdminGudang() {
        setTitle("Sinar Mart - Dashboard Admin Gudang");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(460, 260);
        setLocationRelativeTo(null);

        JLabel judul = new JLabel("DASHBOARD ADMIN GUDANG");
        judul.setFont(judul.getFont().deriveFont(
                judul.getFont().getStyle() | java.awt.Font.BOLD, 18f));

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));

        JButton btnRetur = new JButton("Retur Barang");
        btnRetur.addActionListener(e -> {
            FormReturBarang form = new FormReturBarang();
            form.setOnKembali(() -> new FormDashboardAdminGudang().setVisible(true));
            form.setVisible(true);
            dispose();
        });

        JLabel lblStokMenipis = new JLabel("Stok menipis: " + jumlahStokMenipis() + " barang");

        JButton btnStokMenipis = new JButton("Lihat Stok Menipis");
        btnStokMenipis.addActionListener(e -> tampilkanStokMenipis());

        JButton btnApprovalRetur = new JButton("Persetujuan Retur");
        btnApprovalRetur.addActionListener(e -> {
            FormApprovalRetur form = new FormApprovalRetur(3);
            form.setOnKembali(() -> new FormDashboardAdminGudang().setVisible(true));
            form.setVisible(true);
            dispose();
        });

        JButton btnRiwayat = new JButton("Riwayat Transaksi");
        btnRiwayat.addActionListener(e -> {
            FormRiwayatTransaksi form = new FormRiwayatTransaksi();
            form.setOnKembali(() -> new FormDashboardAdminGudang().setVisible(true));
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

        panelTombol.add(btnRetur);
        panelTombol.add(btnApprovalRetur);
        panelTombol.add(btnStokMenipis);
        panelTombol.add(btnRiwayat);

        add(lblStokMenipis, BorderLayout.SOUTH);
        panelTombol.add(btnServer);
        panelTombol.add(btnLogout);

        setLayout(new BorderLayout(10, 10));
        add(judul, BorderLayout.NORTH);
        add(panelTombol, BorderLayout.CENTER);
    }

    private int jumlahStokMenipis() {
        int jumlah = 0;
        for (Barang barang : new BarangService().getSemuaBarang()) {
            if (barang.stokMenipis()) {
                jumlah++;
            }
        }
        return jumlah;
    }

    private void tampilkanStokMenipis() {
        StringBuilder sb = new StringBuilder();
        for (Barang barang : new BarangService().getSemuaBarang()) {
            if (barang.stokMenipis()) {
                sb.append(barang.getKode()).append(" - ")
                        .append(barang.getNama())
                        .append(" (stok: ").append(barang.getStok())
                        .append(", min: ").append(barang.getStokMinimum())
                        .append(")\n");
            }
        }
        if (sb.length() == 0) {
            sb.append("Tidak ada barang dengan stok menipis.");
        }
        JOptionPane.showMessageDialog(this, sb.toString(),
                "Stok Menipis", JOptionPane.WARNING_MESSAGE);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(
                () -> new FormDashboardAdminGudang().setVisible(true));
    }
}