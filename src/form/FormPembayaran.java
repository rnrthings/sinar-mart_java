package form;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import model.NonTunai;
import model.Pembayaran;
import model.Tunai;
import util.Format;

/**
 * Dialog pembayaran: memilih metode, memasukkan nominal, dan
 * menampilkan kembalian. Logika validasi tetap di kelas model
 * (Tunai / NonTunai), dialog hanya memanggil objek tersebut.
 */
public class FormPembayaran extends JDialog {

    private final double totalBelanja;

    private boolean pembayaranBerhasil = false;
    private double nominalBayar = 0;
    private double kembalian = 0;
    private String metodeBayar = "";
    private String referensi = "";

    private final JLabel lblTotal = new JLabel();
    private final JLabel lblKembalian = new JLabel("Rp 0");
    private final JComboBox<String> cmbMetode =
        new JComboBox<>(new String[]{"Tunai", "QRIS", "Transfer"});
    private final JTextField txtNominal = new JTextField(14);
    private final JTextField txtReferensi = new JTextField(14);

    public FormPembayaran(JFrame parent, double totalBelanja) {

        super(parent, "Pembayaran", true);

        if (totalBelanja < 0) {
            throw new IllegalArgumentException(
                "Total belanja tidak valid!"
            );
        }

        this.totalBelanja = totalBelanja;

        lblTotal.setText(Format.rupiah(totalBelanja));
        lblTotal.setFont(lblTotal.getFont().deriveFont(
                lblTotal.getFont().getStyle() | java.awt.Font.BOLD, 18f));

        bangunTampilan();

        cmbMetode.addActionListener(e -> perbaruiMetode());
        txtNominal.getDocument().addDocumentListener(
            new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    perbaruiKembalian();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    perbaruiKembalian();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    perbaruiKembalian();
                }
            });

        perbaruiMetode();

        pack();
        setLocationRelativeTo(parent);
    }

    private void bangunTampilan() {

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();

        c.insets = new Insets(6, 10, 6, 10);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        panel.add(new JLabel("Total Belanja"), c);

        c.gridy = 1;
        panel.add(lblTotal, c);

        c.gridwidth = 1;
        c.gridy = 2;
        panel.add(new JLabel("Metode"), c);

        c.gridx = 1;
        panel.add(cmbMetode, c);

        c.gridx = 0;
        c.gridy = 3;
        panel.add(new JLabel("Nominal / Referensi"), c);

        c.gridx = 1;
        panel.add(txtNominal, c);

        c.gridx = 0;
        c.gridy = 4;
        panel.add(new JLabel("Referensi (QRIS/Transfer)"), c);

        c.gridx = 1;
        panel.add(txtReferensi, c);

        c.gridx = 0;
        c.gridy = 5;
        panel.add(new JLabel("Kembalian"), c);

        c.gridx = 1;
        panel.add(lblKembalian, c);

        JButton btnProses = new JButton("Proses Pembayaran");
        btnProses.addActionListener(e -> proses());

        JButton btnBatal = new JButton("Batal");
        btnBatal.addActionListener(e -> {
            pembayaranBerhasil = false;
            dispose();
        });

        JPanel tombol = new JPanel();

        tombol.add(btnProses);
        tombol.add(btnBatal);

        c.gridx = 0;
        c.gridy = 6;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.CENTER;
        panel.add(tombol, c);

        getContentPane().add(panel);
    }

    private void perbaruiMetode() {

        boolean tunai = "Tunai".equals(cmbMetode.getSelectedItem());

        txtNominal.setEnabled(tunai);
        txtNominal.setEditable(tunai);
        txtReferensi.setEnabled(!tunai);

        if (tunai) {
            txtReferensi.setText("");
            txtNominal.requestFocusInWindow();
        } else {
            txtNominal.setText("");
            txtReferensi.requestFocusInWindow();
        }

        perbaruiKembalian();
    }

    private double bacaNominal() {

        String teks = txtNominal.getText().trim().replace(".", "");

        if (teks.isEmpty()) {
            return 0;
        }

        try {
            return Double.parseDouble(teks);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void perbaruiKembalian() {

        if (!"Tunai".equals(cmbMetode.getSelectedItem())) {
            lblKembalian.setText("Rp 0");
            return;
        }

        double nominal = bacaNominal();

        if (nominal < totalBelanja) {
            lblKembalian.setText("Kurang "
                    + Format.rupiah(totalBelanja - Math.max(0, nominal)));
            return;
        }

        lblKembalian.setText(Format.rupiah(nominal - totalBelanja));
    }

    private void proses() {

        String metode = cmbMetode.getSelectedItem().toString();

        Pembayaran pembayaran;

        if ("Tunai".equals(metode)) {

            double nominal = bacaNominal();

            if (nominal < 0) {
                JOptionPane.showMessageDialog(this,
                    "Nominal pembayaran harus berupa angka!",
                    "Nominal Tidak Valid",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }

            pembayaran = new Tunai(totalBelanja, nominal);

            if (!pembayaran.prosesPembayaran()) {
                JOptionPane.showMessageDialog(this,
                    "Pembayaran tunai kurang dari total belanja!\n"
                    + "Total: " + Format.rupiah(totalBelanja)
                    + "\nDiterima: " + Format.rupiah(nominal),
                    "Pembayaran Ditolak",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }

        } else {

            String nomor = txtReferensi.getText().trim();

            if (nomor.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "Nomor referensi " + metode
                    + " wajib diisi setelah bukti pembayaran diterima!",
                    "Referensi Kosong",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }

            String metodeDb = "QRIS".equals(metode)
                    ? "qris" : "transfer";

            pembayaran = new NonTunai(totalBelanja, metodeDb, nomor);

            if (!pembayaran.prosesPembayaran()) {
                JOptionPane.showMessageDialog(this,
                    "Data pembayaran tidak valid!",
                    "Pembayaran Ditolak",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }

            int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Pastikan pembayaran " + metode + " sudah diterima.\n\n"
                + "Total: " + Format.rupiah(totalBelanja)
                + "\nReferensi: " + nomor
                + "\n\nKonfirmasi pembayaran?",
                "Konfirmasi Pembayaran " + metode,
                JOptionPane.YES_NO_OPTION
            );

            if (konfirmasi != JOptionPane.YES_OPTION) {
                return;
            }
        }

        pembayaranBerhasil = true;
        metodeBayar = pembayaran.getMetode();
        nominalBayar = pembayaran.getNominalDibayar();
        kembalian = pembayaran.hitungKembalian();
        referensi = pembayaran.getReferensi();

        lblKembalian.setText(Format.rupiah(kembalian));

        dispose();
    }

    public boolean isPembayaranBerhasil() {
        return pembayaranBerhasil;
    }

    public double getNominalBayar() {
        return nominalBayar;
    }

    public double getKembalian() {
        return kembalian;
    }

    public String getMetodeBayar() {
        return metodeBayar;
    }

    public String getReferensi() {
        return referensi;
    }

    public double getTotalBelanja() {
        return totalBelanja;
    }
}
