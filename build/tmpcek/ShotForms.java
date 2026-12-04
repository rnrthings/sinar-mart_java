import form.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

public class ShotForms {
    static void shot(JFrame f, String name) throws Exception {
        SwingUtilities.invokeAndWait(() -> f.setVisible(true));
        Thread.sleep(1200);
        SwingUtilities.invokeAndWait(() -> {
            try {
                Rectangle r = f.getBounds();
                BufferedImage img = new Robot().createScreenCapture(r);
                ImageIO.write(img, "png", new File("build/tmpcek/" + name + ".png"));
                System.out.println("SAVED " + name + " " + r);
                f.dispose();
            } catch (Exception e) { e.printStackTrace(); }
        });
        Thread.sleep(300);
    }
    public static void main(String[] args) throws Exception {
        // Dashboard
        shot(new FormDashboardKasir(), "dashboard");
        // Shift
        shot(new FormShiftKasir(), "shift");
        // Riwayat
        shot(new FormRiwayatTransaksi(), "riwayat");
    }
}
