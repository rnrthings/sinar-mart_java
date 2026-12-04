import form.FormTransaksiKasir;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

public class ShotGui {
    public static void main(String[] args) throws Exception {
        final FormTransaksiKasir[] ref = new FormTransaksiKasir[1];
        SwingUtilities.invokeAndWait(() -> {
            ref[0] = new FormTransaksiKasir();
            ref[0].setVisible(true);
        });
        Thread.sleep(1500);
        SwingUtilities.invokeAndWait(() -> {
            Rectangle r = ref[0].getBounds();
            System.out.println("BOUNDS=" + r);
            try {
                Robot robot = new Robot();
                BufferedImage img = robot.createScreenCapture(r);
                ImageIO.write(img, "png", new File("build/tmpcek/form.png"));
                System.out.println("SAVED");
            } catch (Exception e) {
                e.printStackTrace();
            }
            ref[0].dispose();
        });
    }
}
