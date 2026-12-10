import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;

import javax.swing.AbstractButton;
import javax.swing.JDialog;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import form.FormPenandaanDuplikat;
import koneksi.Koneksi;
import service.LoginService;
import service.Sesi;

/**
 * Uji alur GUI FormPenandaanDuplikat: form dibuka, pasangan dimuat lewat
 * tombol "Muat Ulang", dipilih, diberi alasan, lalu ditandai lewat tombol
 * "Tandai Diduga Duplikat" (dialog konfirmasi/informasi ditutup otomatis).
 * Data uji disiapkan dan dibersihkan sendiri sehingga dapat diulang.
 *
 * Jalankan: java -cp "build/test-kelas;build/classes;dist/lib/*" UjiGuiDuplikat
 */
public class UjiGuiDuplikat {

    private static final String ALASAN =
        "Uji GUI duplikat: rincian dan waktu sama";

    private static int lulus = 0;
    private static int gagal = 0;

    private static void cek(String nama, boolean kondisi, String catatan) {

        if (kondisi) {
            lulus++;
        } else {
            gagal++;
        }

        System.out.println((kondisi ? "[LULUS] " : "[GAGAL] ") + nama
            + " | " + catatan);
    }

    public static void main(String[] args) throws Exception {

        System.setProperty("java.awt.headless", "false");

        int[] ids = new int[0];

        try {
            ids = siapkanData();
            Sesi.masuk(LoginService.PERAN_PEMILIK);

            ujiForm(ids);

        } finally {
            Sesi.keluar();
            tutupSemuaDialog();
            bersihkanData();
        }

        System.out.println();
        System.out.println("LULUS: " + lulus + "   GAGAL: " + gagal);

        System.exit(gagal > 0 ? 1 : 0);
    }

    private static void ujiForm(int[] ids) throws Exception {

        FormPenandaanDuplikat[] form = new FormPenandaanDuplikat[1];

        SwingUtilities.invokeAndWait(() -> {
            form[0] = new FormPenandaanDuplikat();
            form[0].setVisible(true);
        });

        try {
            JTable tabel = (JTable) cari(form[0].getContentPane(),
                JTable.class);
            Component btnMuat = cariTombol(form[0], "Muat Ulang");
            Component btnTandai = cariTombol(form[0],
                "Tandai Diduga Duplikat");
            Component txtAlasan = cari(form[0].getContentPane(),
                JTextField.class);

            cek("Form Penandaan Duplikat terbuka",
                form[0].isShowing() && tabel != null && btnMuat != null
                && btnTandai != null && txtAlasan != null,
                "jendela tampil dengan tabel, tombol Muat Ulang & Tandai, "
                + "kolom alasan");

            SwingUtilities.invokeAndWait(
                () -> ((AbstractButton) btnMuat).doClick());

            int baris = cariBaris(tabel, ids[0], ids[1]);
            boolean miripAman = cariBaris(tabel, ids[2], ids[3]) < 0;

            cek("Muat pasangan duplikat lewat tombol form",
                baris >= 0 && miripAman,
                "pasangan uji tampil di baris " + baris
                + ", pasangan mirip tidak ikut=" + miripAman
                + ", total baris=" + tabel.getRowCount());

            if (baris < 0) {
                return;
            }

            SwingUtilities.invokeAndWait(() -> {
                tabel.setRowSelectionInterval(baris, baris);
                ((JTextField) txtAlasan).setText(ALASAN);
            });

            pengamatDialog();

            SwingUtilities.invokeAndWait(
                () -> ((AbstractButton) btnTandai).doClick());

            String statusA = teks(
                "SELECT status FROM transaksi WHERE id = " + ids[0]);
            String statusB = teks(
                "SELECT status FROM transaksi WHERE id = " + ids[1]);
            int jejak = hitung("SELECT COUNT(*) FROM jejak_perubahan "
                + "WHERE aksi = 'DUGAAN_DUPLIKAT' AND alasan = '"
                + ALASAN + "'");

            cek("Tandai lewat form menyimpan status & jejak",
                "diduga_duplikat".equals(statusA)
                && "diduga_duplikat".equals(statusB) && jejak == 1,
                "status " + statusA + "/" + statusB
                + ", jejak alasan=" + jejak);

            boolean hilang = cariBaris(tabel, ids[0], ids[1]) < 0;

            cek("Tabel form dimuat ulang setelah penandaan", hilang,
                "pasangan yang sudah ditandai tidak lagi tampil");

        } finally {
            SwingUtilities.invokeAndWait(() -> form[0].dispose());
        }
    }

    /** Menutup otomatis dialog konfirmasi (Yes) dan informasi (OK). */
    private static void pengamatDialog() {

        Thread pengamat = new Thread(() -> {

            while (true) {
                for (Window w : Window.getWindows()) {
                    if (w instanceof JDialog && w.isShowing()) {
                        SwingUtilities.invokeLater(
                            () -> klikSetuju((JDialog) w));
                    }
                }

                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    return;
                }
            }
        });

        pengamat.setDaemon(true);
        pengamat.start();
    }

    private static void klikSetuju(JDialog dialog) {

        AbstractButton tombol = tombolSetuju(dialog.getContentPane());

        if (tombol != null && tombol.isShowing()) {
            tombol.doClick();
        }
    }

    private static AbstractButton tombolSetuju(Component komponen) {

        if (komponen instanceof AbstractButton) {
            String teks = ((AbstractButton) komponen).getText();

            if (teks != null) {
                String kecil = teks.trim().toLowerCase();

                if (kecil.equals("yes") || kecil.equals("ya")
                        || kecil.equals("ok") || kecil.equals("oke")) {
                    return (AbstractButton) komponen;
                }
            }
        }

        if (komponen instanceof Container) {
            for (Component anak : ((Container) komponen).getComponents()) {
                AbstractButton hasil = tombolSetuju(anak);

                if (hasil != null) {
                    return hasil;
                }
            }
        }

        return null;
    }

    private static void tutupSemuaDialog() {

        SwingUtilities.invokeLater(() -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog && w.isDisplayable()) {
                    w.dispose();
                }
            }
        });
    }

    private static Component cari(Container wadah, Class<?> tipe) {

        for (Component c : wadah.getComponents()) {

            if (tipe.isInstance(c)) {
                return c;
            }

            if (c instanceof Container) {
                Component hasil = cari((Container) c, tipe);

                if (hasil != null) {
                    return hasil;
                }
            }
        }

        return null;
    }

    private static Component cariTombol(Container wadah, String teks) {

        for (Component c : wadah.getComponents()) {

            if (c instanceof AbstractButton
                    && teks.equals(((AbstractButton) c).getText())) {
                return c;
            }

            if (c instanceof Container) {
                Component hasil = cariTombol((Container) c, teks);

                if (hasil != null) {
                    return hasil;
                }
            }
        }

        return null;
    }

    private static int cariBaris(JTable tabel, int idA, int idB) {

        int kecil = Math.min(idA, idB);
        int besar = Math.max(idA, idB);

        for (int i = 0; i < tabel.getRowCount(); i++) {
            int a = Integer.parseInt(String.valueOf(
                tabel.getModel().getValueAt(i, 0)));
            int b = Integer.parseInt(String.valueOf(
                tabel.getModel().getValueAt(i, 2)));

            if (a == kecil && b == besar) {
                return i;
            }
        }

        return -1;
    }

    private static int[] siapkanData() throws Exception {

        Timestamp dasar = Timestamp.valueOf("2001-03-04 05:06:07");

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                throw new IllegalStateException("Database tidak terhubung");
            }

            // Shift 1 berasal dari data uji guru sehingga tidak perlu
            // membuat shift baru yang akan tertinggal setelah pembersihan.
            int dupA = buatTransaksi(conn, "UJI-GUI-DUP-A", 1, dasar,
                68000, "B001");
            int dupB = buatTransaksi(conn, "UJI-GUI-DUP-B", 1,
                new Timestamp(dasar.getTime() + 30000), 68000, "B001");
            int miripA = buatTransaksi(conn, "UJI-GUI-MIRIP-A", 1, dasar,
                69000, "B001");
            int miripB = buatTransaksi(conn, "UJI-GUI-MIRIP-B", 1,
                new Timestamp(dasar.getTime() + 30000), 69000, "B002");

            return new int[]{dupA, dupB, miripA, miripB};
        }
    }

    private static int buatTransaksi(Connection conn, String no, int shiftId,
            Timestamp waktu, double total, String kodeBarang)
            throws Exception {

        int id;

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO transaksi (no_transaksi, kunci_idempoten, "
                + "shift_id, waktu, subtotal, diskon, total, metode_bayar, "
                + "nominal_bayar, kembalian, status) "
                + "VALUES (?, ?, ?, ?, ?, 0, ?, 'tunai', ?, 0, 'lunas')",
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, no + "-" + System.nanoTime());
            ps.setString(2, "uji-gui-" + System.nanoTime());
            ps.setInt(3, shiftId);
            ps.setTimestamp(4, waktu);
            ps.setDouble(5, total);
            ps.setDouble(6, total);
            ps.setDouble(7, total);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                id = rs.getInt(1);
            }
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO detail_transaksi (transaksi_id, kode_barang, "
                + "jumlah, harga_satuan, harga_beli) "
                + "VALUES (?, ?, 1, ?, ?)")) {
            ps.setInt(1, id);
            ps.setString(2, kodeBarang);
            ps.setDouble(3, total);
            ps.setDouble(4, total - 1000);
            ps.executeUpdate();
        }

        return id;
    }

    /**
     * Menghapus seluruh data uji. Trigger transaksi/detail melarang DELETE
     * transaksi lunas, jadi kedua trigger asli dilepas sementara lalu dibuat
     * kembali persis dari definisinya di information_schema. Stok yang
     * berkurang akibat trigger detail dikembalikan lebih dulu.
     */
    private static void bersihkanData() throws Exception {

        String syarat = "no_transaksi LIKE 'UJI-GUI-DUP-%' "
            + "OR no_transaksi LIKE 'UJI-GUI-MIRIP-%'";
        String idUji = "(SELECT id FROM transaksi WHERE " + syarat + ")";

        jalankan("DELETE FROM jejak_perubahan "
            + "WHERE alasan LIKE 'Uji GUI duplikat%'");

        pulihkanStok(idUji);

        String triggerTransaksi = definisiTrigger("tg_transaksi_bd");
        String triggerDetail = definisiTrigger("tg_detail_transaksi_bd");

        jalankan("DROP TRIGGER IF EXISTS tg_transaksi_bd");
        jalankan("DROP TRIGGER IF EXISTS tg_detail_transaksi_bd");

        try {
            jalankan("DELETE FROM detail_transaksi WHERE transaksi_id IN "
                + idUji);
            jalankan("DELETE FROM transaksi WHERE " + syarat);
        } finally {
            if (triggerTransaksi == null) {
                triggerTransaksi = "BEGIN SIGNAL SQLSTATE '45000' "
                    + "SET MESSAGE_TEXT = 'Transaksi tidak boleh dihapus'; "
                    + "END";
            }

            if (triggerDetail == null) {
                triggerDetail = "BEGIN IF (SELECT status FROM transaksi "
                    + "WHERE id = OLD.transaksi_id) = 'lunas' THEN SIGNAL "
                    + "SQLSTATE '45000' SET MESSAGE_TEXT = 'Detail transaksi "
                    + "lunas tidak boleh dihapus; koreksi melalui retur'; "
                    + "END IF; END";
            }

            jalankan("CREATE TRIGGER tg_transaksi_bd "
                + "BEFORE DELETE ON transaksi FOR EACH ROW "
                + triggerTransaksi);
            jalankan("CREATE TRIGGER tg_detail_transaksi_bd "
                + "BEFORE DELETE ON detail_transaksi FOR EACH ROW "
                + triggerDetail);
        }

        int sisa = hitung("SELECT COUNT(*) FROM transaksi WHERE " + syarat);

        cek("Data uji dibersihkan", sisa == 0,
            "sisa baris transaksi uji=" + sisa
            + ", stok dikembalikan & trigger transaksi/detail dipulihkan");
    }

    /** Mengembalikan stok yang dipotong trigger detail saat data uji dibuat. */
    private static void pulihkanStok(String idUji) throws Exception {

        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                "SELECT kode_barang, SUM(jumlah) FROM detail_transaksi "
                + "WHERE transaksi_id IN " + idUji
                + " GROUP BY kode_barang")) {

            while (rs.next()) {
                jalankan("UPDATE barang SET stok = stok + " + rs.getInt(2)
                    + " WHERE kode = '" + rs.getString(1) + "'");
            }
        }
    }

    private static String definisiTrigger(String nama) throws Exception {

        return teks("SELECT ACTION_STATEMENT "
            + "FROM information_schema.TRIGGERS "
            + "WHERE TRIGGER_SCHEMA = 'db_sinar_mart' "
            + "AND TRIGGER_NAME = '" + nama + "'");
    }

    private static void jalankan(String sql) throws Exception {

        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    private static String teks(String sql) throws Exception {

        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    private static int hitung(String sql) throws Exception {

        try (Connection conn = Koneksi.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
