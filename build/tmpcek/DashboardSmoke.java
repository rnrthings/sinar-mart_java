import form.*;
import service.LoginService;
import javax.swing.*;
import java.awt.*;
import java.awt.Window;

public class DashboardSmoke {
    public static void main(String[] args) throws Exception {
        LoginService ls = new LoginService();
        if (!"pemilik".equals(ls.login("pemilik", "pemilik123"))) throw new AssertionError("login pemilik gagal");
        if (!"admin_gudang".equals(ls.login("admin", "admin123"))) throw new AssertionError("login admin gagal");
        if (!"pemasok".equals(ls.login("pemasok", "pemasok123"))) throw new AssertionError("login pemasok gagal");
        System.out.println("LOGIN_SERVICE_OK");

        testDashboard(new FormDashboardPemilik(), "Sinar Mart - Dashboard Pemilik");
        testDashboard(new FormDashboardAdminGudang(), "Sinar Mart - Dashboard Admin Gudang");
        testDashboard(new FormDashboardPemasok(), "Sinar Mart - Dashboard Pemasok");
        System.out.println("DASHBOARD_SMOKE_OK");
    }

    static void testDashboard(JFrame dash, String title) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            if (!title.equals(dash.getTitle())) throw new AssertionError("title salah: " + dash.getTitle());
            dash.setVisible(true);
        });

        JButton logout = findButton(dash, "Log Out");
        if (logout == null) throw new AssertionError("tombol Log Out tidak ada");

        Thread dismisser = new Thread(() -> {
            for (int i = 0; i < 100; i++) {
                try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                for (Window w : Window.getWindows()) {
                    if (w instanceof JDialog && w.isVisible()) {
                        JButton yes = findButton((Container) w, "Yes") != null
                                ? findButton((Container) w, "Yes")
                                : findButton((Container) w, "Ya");
                        if (yes != null) {
                            try {
                                SwingUtilities.invokeAndWait(yes::doClick);
                            } catch (Exception ignored) {}
                        }
                    }
                }
            }
        });
        dismisser.start();

        SwingUtilities.invokeAndWait(logout::doClick);
        dismisser.join();

        boolean foundLogin = false;
        for (int i = 0; i < 40; i++) {
            Thread.sleep(50);
            for (Window w : Window.getWindows()) {
                if (w instanceof FormLogin && w.isVisible()) {
                    foundLogin = true;
                }
            }
            if (foundLogin) break;
        }
        if (!foundLogin) throw new AssertionError("FormLogin tidak muncul setelah logout: " + title);

        SwingUtilities.invokeAndWait(() -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof FormLogin) w.dispose();
            }
        });
        System.out.println("OK: " + title);
    }

    static JButton findButton(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton && text.equals(((JButton) c).getText())) {
                return (JButton) c;
            }
            if (c instanceof Container) {
                JButton r = findButton((Container) c, text);
                if (r != null) return r;
            }
        }
        return null;
    }
}