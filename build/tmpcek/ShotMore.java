import form.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

public class ShotMore {
    static void shot(Window f, String name) throws Exception {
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
        shot(new FormLogin(), "login");
        shot(new FormPembayaran(null, 113050), "pembayaran");
        shot(new FormReturBarang(), "retur");
    }
}
