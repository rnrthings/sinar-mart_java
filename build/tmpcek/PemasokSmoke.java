import form.FormDashboardPemasok;
import javax.swing.*;
public class PemasokSmoke {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            FormDashboardPemasok f = new FormDashboardPemasok();
            System.out.println("TITLE=" + f.getTitle());
            f.setVisible(true);
            System.out.println("VISIBLE=" + f.isVisible());
            f.dispose();
        });
        System.out.println("PEMASOK_SMOKE_OK");
    }
}