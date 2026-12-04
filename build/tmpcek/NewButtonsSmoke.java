import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.lang.reflect.Field;
import form.FormDashboardAdminGudang;
import form.FormDashboardPemilik;
import form.FormApprovalRetur;
import form.FormApprovalHarga;

public class NewButtonsSmoke {
    static int gagal = 0;
    static void cek(String n, boolean ok) {
        System.out.println((ok?"[LULUS] ":"[GAGAL] ")+n);
        if(!ok) gagal++;
    }
    static Component find(Component c, String text) {
        if (c instanceof AbstractButton && text.equals(((AbstractButton)c).getText())) return c;
        if (c instanceof Container) for (Component k: ((Container)c).getComponents()) { Component r=find(k,text); if(r!=null) return r; }
        return null;
    }
    static Window findWindow(String cls, long ms) {
        long end=System.currentTimeMillis()+ms;
        while(System.currentTimeMillis()<end){
            for(Window w: Window.getWindows()) if(w.isVisible() && w.getClass().getName().equals(cls)) return w;
            try{Thread.sleep(100);}catch(Exception e){}
        }
        return null;
    }
    static JDialog findDialog(String title, long ms) {
        long end=System.currentTimeMillis()+ms;
        while(System.currentTimeMillis()<end){
            for(Window w: Window.getWindows()) if(w.isVisible() && w instanceof JDialog) { String t=((JDialog)w).getTitle(); if(t!=null && t.contains("Stok")) return (JDialog)w; }
            try{Thread.sleep(100);}catch(Exception e){}
        }
        return null;
    }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            FormDashboardAdminGudang d = new FormDashboardAdminGudang();
            d.setVisible(true);
        });
        Thread.sleep(500);
        Window admin = findWindow("form.FormDashboardAdminGudang", 3000);
        cek("dashboard admin terbuka", admin!=null);
        // low stock
        SwingUtilities.invokeLater(() -> {
            JButton b=(JButton)find(admin,"Lihat Stok Menipis");
            if (b != null) b.doClick();
        });
        JDialog dlg = findDialog("Stok Menipis", 3000);
        cek("dialog stok menipis terbuka", dlg!=null);
        if(dlg!=null) SwingUtilities.invokeAndWait(dlg::dispose);
        // approval retur
        SwingUtilities.invokeLater(() -> {
            JButton b=(JButton)find(admin,"Persetujuan Retur");
            if (b != null) b.doClick();
        });
        Window ar = findWindow("form.FormApprovalRetur", 3000);
        cek("form approval retur terbuka", ar!=null);
        if(ar!=null) SwingUtilities.invokeAndWait(ar::dispose);

        // pemilik
        SwingUtilities.invokeAndWait(() -> {
            FormDashboardPemilik d = new FormDashboardPemilik();
            d.setVisible(true);
        });
        Thread.sleep(500);
        Window pemilik = findWindow("form.FormDashboardPemilik", 3000);
        cek("dashboard pemilik terbuka", pemilik!=null);
        SwingUtilities.invokeLater(() -> {
            JButton b=(JButton)find(pemilik,"Persetujuan Harga");
            if (b != null) b.doClick();
        });
        Window ah = findWindow("form.FormApprovalHarga", 3000);
        cek("form approval harga terbuka", ah!=null);
        if(ah!=null) SwingUtilities.invokeAndWait(ah::dispose);

        SwingUtilities.invokeAndWait(() -> {
            // reopen pemilik because disposed? Actually pemilik still open unless approval disposed dashboard? Approval form onKembali creates new dashboard; original disposed on click. Find any pemilik
        });
        System.out.println(gagal==0?"SEMUA LULUS":"ADA "+gagal+" GAGAL");
        System.exit(gagal==0?0:1);
    }
}
