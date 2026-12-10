    package form;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.JOptionPane;
import javax.swing.DefaultComboBoxModel;
import koneksi.Koneksi;

public class FormReturBarang extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(FormReturBarang.class.getName());

    public FormReturBarang() {

        if (!service.Akses.pastikan(this,
                service.LoginService.PERAN_KASIR,
                service.LoginService.PERAN_PEMILIK)) {
            dispose();
            return;
        }

        initComponents();
    }
    
    private final service.ReturService returService =
        new service.ReturService();
    
    private int transaksiId = -1;

    private Runnable onKembali =
        () -> new FormDashboardKasir().setVisible(true);

    private void cariTransaksi() {

    String noTransaksi = txtNoTransaksi.getText().trim();

    if (noTransaksi.isEmpty()) {
        JOptionPane.showMessageDialog(this,
                "Nomor transaksi wajib diisi!");
        return;
    }

    String sql =
        "SELECT id FROM transaksi " +
        "WHERE no_transaksi = ? AND status = 'lunas'";

    try (Connection conn = Koneksi.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {

        ps.setString(1, noTransaksi);

        try (ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                transaksiId = rs.getInt("id");
                muatBarangTransaksi();
            } else {
                transaksiId = -1;
                cmbBarang.removeAllItems();

                JOptionPane.showMessageDialog(this,
                        "Transaksi tidak ditemukan atau belum lunas!");
            }
        }

    } catch (Exception e) {
        JOptionPane.showMessageDialog(this,
                "Gagal mencari transaksi: " + e.getMessage());
    }
}

    
    private void muatBarangTransaksi() {

        cmbBarang.removeAllItems();

        String sql =
            "SELECT dt.kode_barang, b.nama, dt.jumlah " +
            "FROM detail_transaksi dt " +
            "JOIN barang b ON b.kode = dt.kode_barang " +
            "WHERE dt.transaksi_id = ?";

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, transaksiId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    String kode = rs.getString("kode_barang");
                    String nama = rs.getString("nama");
                    int jumlah = rs.getInt("jumlah");

                    cmbBarang.addItem(
                        kode + " - " + nama + " (Beli: " + jumlah + ")"
                    );
                }
            }

            if (cmbBarang.getItemCount() == 0) {
                JOptionPane.showMessageDialog(this,
                        "Tidak ada barang dalam transaksi ini!");
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Gagal memuat barang: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        txtNoTransaksi = new javax.swing.JTextField();
        btnCari = new javax.swing.JButton();
        cmbBarang = new javax.swing.JComboBox<>();
        cmbTindakan = new javax.swing.JComboBox<>();
        txtJumlah = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        txtAlasan = new javax.swing.JTextArea();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        chkLayakJual = new javax.swing.JCheckBox();
        btnSimpan = new javax.swing.JButton();
        btnKembali = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        txtNoTransaksi.addActionListener(this::txtNoTransaksiActionPerformed);

        btnCari.setText("Cari");
        btnCari.addActionListener(this::btnCariActionPerformed);

        cmbBarang.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        cmbTindakan.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "uang_kembali", "tukar_barang" }));

        txtAlasan.setColumns(20);
        txtAlasan.setRows(5);
        jScrollPane1.setViewportView(txtAlasan);

        jLabel1.setText("No Transaksi");

        jLabel2.setText("Jumlah Retur");

        jLabel3.setText("Alasan");

        jLabel4.setText("RETUR");

        chkLayakJual.setText("Barang layak dijual kembali");

        btnSimpan.setText("Simpan");
        btnSimpan.addActionListener(this::btnSimpanActionPerformed);

        btnKembali.setText("Kembali");
        btnKembali.addActionListener(this::btnKembaliActionPerformed);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(51, 51, 51)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txtJumlah, javax.swing.GroupLayout.PREFERRED_SIZE, 151, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 44, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cmbBarang, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 93, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnCari)
                            .addGroup(layout.createSequentialGroup()
                                .addGap(1, 1, 1)
                                .addComponent(jLabel2))
                            .addComponent(cmbTindakan, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txtNoTransaksi, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(chkLayakJual)))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(100, 100, 100)
                        .addComponent(btnSimpan)
                        .addGap(18, 18, 18)
                        .addComponent(btnKembali))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(178, 178, 178)
                        .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(135, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel4)
                .addGap(16, 16, 16)
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(txtNoTransaksi, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnCari)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(cmbBarang, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(txtJumlah, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel3)
                .addGap(4, 4, 4)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(cmbTindakan, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(chkLayakJual)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnSimpan)
                    .addComponent(btnKembali))
                .addContainerGap(79, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void txtNoTransaksiActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtNoTransaksiActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtNoTransaksiActionPerformed

    private void btnCariActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCariActionPerformed
    cariTransaksi();
    }//GEN-LAST:event_btnCariActionPerformed

    private void btnSimpanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSimpanActionPerformed
    if (transaksiId == -1) {
        JOptionPane.showMessageDialog(this,
                "Cari transaksi terlebih dahulu!");
        return;
    }

    if (cmbBarang.getSelectedItem() == null) {
        JOptionPane.showMessageDialog(this,
                "Pilih barang yang akan diretur!");
        return;
    }

    String pilihan = cmbBarang.getSelectedItem().toString();
    String kodeBarang = pilihan.split(" - ")[0];

    int jumlah;

    try {
        jumlah = Integer.parseInt(txtJumlah.getText().trim());

        if (jumlah <= 0) {
            JOptionPane.showMessageDialog(this,
                    "Jumlah retur harus lebih dari 0!");
            return;
        }

    } catch (NumberFormatException e) {
        JOptionPane.showMessageDialog(this,
                "Jumlah retur harus berupa angka!");
        return;
    }

    String alasan = txtAlasan.getText().trim();

    if (alasan.isEmpty()) {
        JOptionPane.showMessageDialog(this,
                "Alasan retur wajib diisi!");
        return;
    }

    String tindakan = cmbTindakan.getSelectedItem().toString();

    int konfirmasi = JOptionPane.showConfirmDialog(
            this,
            "Simpan pengajuan retur barang?",
            "Konfirmasi Retur",
            JOptionPane.YES_NO_OPTION
    );

    if (konfirmasi != JOptionPane.YES_OPTION) {
        return;
    }

    model.Retur retur = new model.Retur(
            "",
            transaksiId,
            kodeBarang,
            jumlah,
            alasan,
            tindakan,
            chkLayakJual.isSelected()
    );

    boolean berhasil = returService.simpanRetur(retur);

    if (berhasil) {
        JOptionPane.showMessageDialog(this,
                "Pengajuan retur berhasil disimpan!\n"
                + "Status: MENUNGGU");

        txtNoTransaksi.setText("");
        txtJumlah.setText("");
        txtAlasan.setText("");
        cmbBarang.removeAllItems();
        transaksiId = -1;

    } else {
        JOptionPane.showMessageDialog(this,
                "Pengajuan retur gagal disimpan.\n"
                + "Periksa transaksi dan jumlah retur.");
    }
    }//GEN-LAST:event_btnSimpanActionPerformed

    public void setOnKembali(Runnable onKembali) {
        if (onKembali != null) {
            this.onKembali = onKembali;
        }
    }

    private void btnKembaliActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnKembaliActionPerformed
    onKembali.run();
    this.dispose();
    }//GEN-LAST:event_btnKembaliActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new FormReturBarang().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCari;
    private javax.swing.JButton btnKembali;
    private javax.swing.JButton btnSimpan;
    private javax.swing.JCheckBox chkLayakJual;
    private javax.swing.JComboBox<String> cmbBarang;
    private javax.swing.JComboBox<String> cmbTindakan;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTextArea txtAlasan;
    private javax.swing.JTextField txtJumlah;
    private javax.swing.JTextField txtNoTransaksi;
    // End of variables declaration//GEN-END:variables
}
