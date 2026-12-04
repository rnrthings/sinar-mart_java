import form.FormTransaksiKasir;
import javax.swing.*;
import java.awt.*;

public class SmokeGui {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            FormTransaksiKasir f = new FormTransaksiKasir();
            System.out.println("VISIBLE_BEFORE=" + f.isVisible());
            f.setVisible(true);
            System.out.println("VISIBLE_AFTER=" + f.isVisible());
            System.out.println("TITLE=" + f.getTitle());
            // ensure removed buttons absent
            boolean hasSimOnline = false, hasSimResp = false, hasPutus = false;
            for (Component c : f.getContentPane().getComponents()) {}
            // search recursively
            java.util.List<Component> all = new java.util.ArrayList<>();
            collect(f, all);
            for (Component c : all) {
                if (c instanceof JButton) {
                    String t = ((JButton)c).getText();
                    if ("Simulasi Online".equals(t)) hasSimOnline = true;
                    if ("Simulasi Respons Hilang".equals(t)) hasSimResp = true;
                    if ("Putus Koneksi".equals(t)) hasPutus = true;
                }
            }
            System.out.println("HAS_SIM_ONLINE=" + hasSimOnline);
            System.out.println("HAS_SIM_RESP=" + hasSimResp);
            System.out.println("HAS_PUTUS=" + hasPutus);
            f.dispose();
        });
        System.out.println("SMOKE_OK");
    }
    static void collect(Component c, java.util.List<Component> out) {
        out.add(c);
        if (c instanceof Container) {
            for (Component ch : ((Container)c).getComponents()) collect(ch, out);
        }
    }
}
