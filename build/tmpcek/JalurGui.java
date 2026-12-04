import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Window;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import koneksi.Koneksi;

/**
 * Menelusuri alur GUI asli (login, buka shift, transaksi, bayar,
 * cetak struk, tutup shift) dengan mengklik tombol form yang
 * sesungguhnya. Dialog modal dijawab otomatis oleh driver.
 */
public class JalurGui {

    static final List<String> laporan = Collections.synchronizedList(new ArrayList<>());
    static int gagal = 0;

    static final Set<Window> sudahDitangani =
            Collections.newSetFromMap(new IdentityHashMap<Window, Boolean>());

    static volatile String isianUangFisik = null;

    // ---------------------------------------------------------------
    // Utilitas
    // ---------------------------------------------------------------

    static void catat(String pesan) {
        laporan.add(pesan);
        System.out.println(pesan);
    }

    static void cek(String nama, boolean ok, String detail) {
        catat((ok ? "[LULUS] " : "[GAGAL] ") + nama
                + (detail == null || detail.isEmpty() ? "" : " -> " + detail));
        if (!ok) {
            gagal++;
        }
    }

    static void edt(Runnable aksi) {
        try {
            SwingUtilities.invokeAndWait(aksi);
        } catch (Exception e) {
            catat("[GAGAL] aksi EDT: " + e);
            gagal++;
        }
    }

    static void edtAsync(Runnable aksi) {
        SwingUtilities.invokeLater(aksi);
    }

    static void klikPada(Window w, String teks) {
        edt(() -> {
            try {
                klik((Container) w, teks);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    static void isiTeks(Window w, String field, String nilai) {
        edt(() -> {
            try {
                ((JTextField) fld(w, field)).setText(nilai);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    static void klikField(Window w, String field) {
        edt(() -> {
            try {
                ((JButton) fld(w, field)).doClick();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    static Object fld(Object objek, String nama) {
        Class<?> k = objek.getClass();
        while (k != null) {
            try {
                Field f = k.getDeclaredField(nama);
                f.setAccessible(true);
                return f.get(objek);
            } catch (NoSuchFieldException e) {
                k = k.getSuperclass();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        throw new RuntimeException("Field tidak ada: " + nama);
    }

    @SuppressWarnings("unchecked")
    static <T> T cari(Container induk, Class<T> tipe) {
        for (Component k : induk.getComponents()) {
            if (tipe.isInstance(k)) {
                return (T) k;
            }
            if (k instanceof Container) {
                T hasil = cari((Container) k, tipe);
                if (hasil != null) {
                    return hasil;
                }
            }
        }
        return null;
    }

    static JButton tombol(Container induk, String teks) {
        for (Component k : induk.getComponents()) {
            if (k instanceof JButton
                    && teks.equals(((JButton) k).getText())) {
                return (JButton) k;
            }
            if (k instanceof Container) {
                JButton hasil = tombol((Container) k, teks);
                if (hasil != null) {
                    return hasil;
                }
            }
        }
        return null;
    }

    static JButton klik(Container induk, String teks) {
        JButton b = tombol(induk, teks);
        if (b == null) {
            throw new RuntimeException("Tombol tidak ditemukan: " + teks);
        }
        b.doClick();
        return b;
    }

    static Window tungguWindow(String kelas, long milidetik) {
        long akhir = System.currentTimeMillis() + milidetik;
        while (System.currentTimeMillis() < akhir) {
            for (Window w : Window.getWindows()) {
                if (w.isVisible() && w.getClass().getName().equals(kelas)) {
                    return w;
                }
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                return null;
            }
        }
        return null;
    }

    static JDialog tungguDialog(String awalanJudul, long milidetik) {
        long akhir = System.currentTimeMillis() + milidetik;
        while (System.currentTimeMillis() < akhir) {
            for (Window w : Window.getWindows()) {
                if (w.isVisible() && w instanceof JDialog) {
                    String judul = ((Dialog) w).getTitle();
                    if (judul != null && judul.startsWith(awalanJudul)) {
                        return (JDialog) w;
                    }
                }
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                return null;
            }
        }
        return null;
    }

    static void tungguHilang(Window w, long milidetik) {
        long akhir = System.currentTimeMillis() + milidetik;
        while (System.currentTimeMillis() < akhir && w.isVisible()) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    // ---------------------------------------------------------------
    // Driver dialog modal
    // ---------------------------------------------------------------

    static void mulaiDriver() {
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(90);
                } catch (InterruptedException e) {
                    return;
                }
                for (Window w : Window.getWindows()) {
                    if (!(w instanceof JDialog) || !w.isVisible()) {
                        continue;
                    }
                    if (w.getClass().getName().equals("form.FormPembayaran")) {
                        continue; // diurus langkah pembayaran
                    }
                    if (sudahDitangani.contains(w)) {
                        continue;
                    }
                    sudahDitangani.add(w);
                    SwingUtilities.invokeLater(() -> tangani((JDialog) w));
                }
            }
        }, "driver-dialog");
        t.setDaemon(true);
        t.start();
    }

    static void tangani(JDialog d) {
        if (!d.isVisible()) {
            return;
        }

        String judul = d.getTitle() == null ? "" : d.getTitle();

        if (judul.startsWith("Pratinjau Struk")) {
            JButton tutup = tombol(d.getContentPane(), "Tutup");
            if (tutup != null) {
                catat("[GUI] pratinjau struk dibuka, klik Tutup");
                tutup.doClick();
            }
            return;
        }

        if (judul.equals("Tutup Shift") && isianUangFisik != null) {
            JTextField tf = cari(d.getContentPane(), JTextField.class);
            if (tf != null) {
                tf.setText(isianUangFisik);
                catat("[GUI] dialog tutup shift diisi uang fisik "
                        + isianUangFisik);
            }
        }

        JButton pilihan = tombol(d.getContentPane(), "OK");
        if (pilihan == null) {
            pilihan = tombol(d.getContentPane(), "Yes");
        }
        if (pilihan == null) {
            pilihan = tombol(d.getContentPane(), "Ya");
        }
        if (pilihan == null) {
            pilihan = tombol(d.getContentPane(), "Tutup");
        }

        if (pilihan != null) {
            catat("[GUI] dialog \"" + judul + "\" dijawab dengan tombol \""
                    + pilihan.getText() + "\"");
            pilihan.doClick();
        }
    }

    // ---------------------------------------------------------------
    // Akses database untuk verifikasi
    // ---------------------------------------------------------------

    static String satu(String sql, Object... args) {
        try (Connection c = Koneksi.getConnection()) {
            if (c == null) {
                return "DB-NULL";
            }
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < args.length; i++) {
                    ps.setObject(i + 1, args[i]);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next()
                            ? String.valueOf(rs.getObject(1))
                            : "TIDAK-ADA";
                }
            }
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    // ---------------------------------------------------------------
    // Alur
    // ---------------------------------------------------------------

    public static void main(String[] args) throws Exception {

        try {
            for (UIManager.LookAndFeelInfo info
                    : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            System.out.println("Nimbus tidak tersedia");
        }

        mulaiDriver();

        // ---------- 1. LOGIN ----------
        final Object[] loginRef = new Object[1];
        edt(() -> {
            try {
                Object login = Class.forName("form.FormLogin")
                        .getDeclaredConstructor().newInstance();
                ((Window) login).setVisible(true);
                loginRef[0] = login;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        Thread.sleep(800);

        edt(() -> {
            try {
                ((JTextField) fld(loginRef[0], "txtUsername")).setText("rina");
                ((javax.swing.JPasswordField) fld(loginRef[0], "txtPassword"))
                        .setText("kasir123");
                ((JButton) fld(loginRef[0], "btnLogin")).doClick();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        Window dashboard = tungguWindow("form.FormDashboardKasir", 6000);
        cek("login GUI rina/kasir123 membuka dashboard kasir",
                dashboard != null,
                dashboard == null ? "dashboard tidak muncul"
                        : "status " + ((JLabel) fld(dashboard, "lblStatusServer"))
                                .getText());

        // ---------- 2. BUKA SHIFT ----------
        klikPada(dashboard, "Shift");

        Window shiftForm = tungguWindow("form.FormShiftKasir", 5000);
        cek("tombol Shift membuka form shift", shiftForm != null,
                shiftForm == null ? "form shift tidak muncul" : "");

        String statusAwal = String.valueOf(
                ((JLabel) fld(shiftForm, "lblStatus")).getText());
        catat("[GUI] status shift awal: " + statusAwal);

        isiTeks(shiftForm, "txtModalAwal", "150000");
        klikField(shiftForm, "btnBukaShift");

        Thread.sleep(1500);

        String statusSetelahBuka = String.valueOf(
                ((JLabel) fld(shiftForm, "lblStatus")).getText());
        String shiftIdDb = satu(
                "SELECT id FROM shift WHERE kasir_id=2 AND waktu_tutup IS NULL "
                + "ORDER BY id DESC LIMIT 1");
        cek("buka shift dari GUI tercatat di database",
                !"TIDAK-ADA".equals(shiftIdDb)
                && statusSetelahBuka.contains("SHIFT AKTIF"),
                statusSetelahBuka + ", shiftId DB=" + shiftIdDb);
        cek("modal awal 150000 tersimpan di database",
                "1".equals(satu(
                    "SELECT COUNT(*) FROM shift WHERE id=? AND modal_awal=150000",
                    shiftIdDb)), "");

        // ---------- 3. TRANSAKSI ----------
        klikPada(shiftForm, "Kembali");

        dashboard = tungguWindow("form.FormDashboardKasir", 5000);
        cek("tombol Kembali mengembalikan ke dashboard", dashboard != null, "");

        klikPada(dashboard, "Transaksi");

        Window form = tungguWindow("form.FormTransaksiKasir", 5000);
        cek("tombol Transaksi membuka layar kasir", form != null, "");

        catat("[GUI] indikator koneksi: "
                + ((JLabel) fld(form, "lblStatusKoneksi")).getText());

        int stokB001 = Integer.parseInt(satu(
                "SELECT stok FROM barang WHERE kode='B001'"));
        int stokB002 = Integer.parseInt(satu(
                "SELECT stok FROM barang WHERE kode='B002'"));

        edt(() -> {
            try {
                JTextField txtKode = (JTextField) fld(form, "txtKode");
                txtKode.setText("B001");
                klik((Container) form, "Cari");
                ((JSpinner) fld(form, "spJumlah")).setValue(2);
                klik((Container) form, "Tambah ke Keranjang");

                txtKode.setText("B002");
                klik((Container) form, "Cari");
                ((JSpinner) fld(form, "spJumlah")).setValue(1);
                klik((Container) form, "Tambah ke Keranjang");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        Thread.sleep(500);

        String namaBarang = String.valueOf(
                ((JTextField) fld(form, "txtNama")).getText());
        String nomor = String.valueOf(
                ((JLabel) fld(form, "lblNomor")).getText());
        String subtotal = String.valueOf(
                ((JLabel) fld(form, "lblSubtotal")).getText());
        String diskon = String.valueOf(
                ((JLabel) fld(form, "lblDiskon")).getText());
        String totalTeks = String.valueOf(
                ((JLabel) fld(form, "lblTotal")).getText());

        catat("[GUI] barang terakhir dicari: " + namaBarang);
        catat("[GUI] " + subtotal + " | " + diskon + " | " + totalTeks);
        catat("[GUI] nomor transaksi: " + nomor);

        cek("keranjang berisi 2 baris",
                ((javax.swing.table.DefaultTableModel)
                    fld(form, "modelTabel")).getRowCount() == 2, "");
        cek("nomor transaksi format TRX-yyyymmdd-nnnn",
                nomor.matches("No: TRX-\\d{8}-\\d{4}"), nomor);
        cek("diskon 5% muncul untuk belanja > Rp100.000",
                diskon.contains("7.700"), diskon);

        // ---------- 4. BAYAR ----------
        edtAsync(() -> {
            try {
                klik((Container) form, "Bayar");
            } catch (Exception e) {
                catat("[GAGAL] klik Bayar: " + e);
                gagal++;
            }
        });

        JDialog bayar = tungguDialog("Pembayaran", 6000);
        cek("tombol Bayar membuka dialog pembayaran", bayar != null, "");

        if (bayar != null) {
            edt(() -> {
                try {
                    ((JTextField) fld(bayar, "txtNominal"))
                            .setText("200000");
                    klik(bayar.getContentPane(), "Proses Pembayaran");
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }

        JDialog pratinjau = tungguDialog("Pratinjau Struk", 10000);
        cek("struk ditampilkan sebagai pratinjau", pratinjau != null,
                pratinjau == null ? "pratinjau tidak muncul"
                        : pratinjau.getTitle());

        if (pratinjau != null) {
            tungguHilang(pratinjau, 6000);
        }

        Thread.sleep(1200);

        String nomorBersih = nomor.replace("No: ", "").trim();

        cek("transaksi lunas tersimpan di database",
                "1".equals(satu(
                    "SELECT COUNT(*) FROM transaksi WHERE no_transaksi=? "
                    + "AND status='lunas' AND metode_bayar='tunai'",
                    nomorBersih)), nomorBersih);
        cek("detail transaksi 2 baris di database",
                "2".equals(satu(
                    "SELECT COUNT(*) FROM detail_transaksi dt "
                    + "JOIN transaksi t ON t.id=dt.transaksi_id "
                    + "WHERE t.no_transaksi=?", nomorBersih)), "");
        cek("total & kembalian benar di database",
                "1".equals(satu(
                    "SELECT COUNT(*) FROM transaksi WHERE no_transaksi=? "
                    + "AND total=146300 AND nominal_bayar=200000 "
                    + "AND kembalian=53700", nomorBersih)), "");

        Path berkasStruk = Paths.get("struk", nomorBersih + ".txt");
        cek("berkas struk .txt dibuat",
                Files.exists(berkasStruk),
                berkasStruk.toAbsolutePath().toString());

        if (Files.exists(berkasStruk)) {
            List<String> isi = Files.readAllLines(
                    berkasStruk, StandardCharsets.UTF_8);
            catat("[STRUK] " + isi.size() + " baris, cuplikan:");
            for (int i = 0; i < Math.min(isi.size(), 24); i++) {
                catat("   | " + isi.get(i));
            }
            boolean nominalAda = isi.stream().anyMatch(
                    b -> b.contains("146.300") || b.contains("146300"));
            cek("struk memuat total 146.300", nominalAda, "");
        }

        // ---------- 5. TUTUP SHIFT ----------
        klikPada(form, "Kembali");

        dashboard = tungguWindow("form.FormDashboardKasir", 6000);
        cek("kembali dari transaksi ke dashboard", dashboard != null, "");

        klikPada(dashboard, "Shift");

        shiftForm = tungguWindow("form.FormShiftKasir", 5000);
        catat("[GUI] status sebelum tutup: "
                + ((JLabel) fld(shiftForm, "lblStatus")).getText());

        isianUangFisik = String.valueOf(150000 + 146300);

        klikField(shiftForm, "btnTutupShift");

        Thread.sleep(2500);

        String statusTutup = String.valueOf(
                ((JLabel) fld(shiftForm, "lblStatus")).getText());
        catat("[GUI] status setelah tutup: " + statusTutup);

        cek("shift tertutup & terkunci di database",
                "1".equals(satu(
                    "SELECT COUNT(*) FROM shift WHERE id=? "
                    + "AND waktu_tutup IS NOT NULL AND terkunci=1 "
                    + "AND uang_fisik=296300 AND selisih=0", shiftIdDb)),
                "shiftId=" + shiftIdDb);
        cek("tidak ada shift tersisa yang terbuka",
                "TIDAK-ADA".equals(satu(
                    "SELECT id FROM shift WHERE kasir_id=2 "
                    + "AND waktu_tutup IS NULL")), "");

        // ---------- Ringkasan ----------
        catat("");
        catat("Stok B001 di DB: " + stokB001 + " -> " + satu(
                "SELECT stok FROM barang WHERE kode='B001'"));
        catat("Stok B002 di DB: " + stokB002 + " -> " + satu(
                "SELECT stok FROM barang WHERE kode='B002'"));

        System.out.println();
        System.out.println(gagal == 0
                ? "ALUR GUI SELESAI TANPA KEGAGALAN"
                : "ADA " + gagal + " KEGAGALAN");

        System.exit(gagal == 0 ? 0 : 1);
    }
}
