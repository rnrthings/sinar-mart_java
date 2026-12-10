package sinarmart;

import form.FormLogin;
import javax.swing.UIManager;

/**
 * Titik masuk aplikasi Sinar Mart POS.
 *
 * Akun demo (dipakai saat database tidak tersedia):
 * pemilik, rina, admin_gudang — semuanya berpassword uji12345.
 */
public class Main {

    public static void main(String[] args) {

        try {
            for (UIManager.LookAndFeelInfo info
                    : UIManager.getInstalledLookAndFeels()) {

                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            System.out.println(
                "Look and feel Nimbus tidak tersedia, memakai default."
            );
        }

        java.awt.EventQueue.invokeLater(
            () -> new FormLogin().setVisible(true));
    }
}
