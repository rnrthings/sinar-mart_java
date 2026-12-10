package service;

import java.awt.Component;

import javax.swing.JOptionPane;

/**
 * Penjagaan hak akses modul aplikasi desktop.
 * Modul di luar wewenang peran yang sedang login ditolak dengan
 * pesan "Akses Ditolak" dan tidak dibuka.
 */
public final class Akses {

    public static final String PESAN_DITOLAK =
        "Akses Ditolak: Anda tidak memiliki wewenang untuk membuka modul ini";

    private Akses() {
    }

    /**
     * true bila peran sesi termasuk yang diizinkan. Tanpa sesi login
     * (dijalankan mandiri) akses dibiarkan agar form tetap dapat dibuka
     * untuk demo; penolakan berlaku untuk pengguna yang sudah login.
     */
    public static boolean boleh(String... peranDiizinkan) {

        String peran = Sesi.getPeran();

        if (peran == null) {
            return true;
        }

        for (String izin : peranDiizinkan) {
            if (peran.equals(izin)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Memeriksa akses dan menampilkan peringatan bila ditolak.
     *
     * @return true bila modul boleh dibuka.
     */
    public static boolean pastikan(Component induk,
            String... peranDiizinkan) {

        if (boleh(peranDiizinkan)) {
            return true;
        }

        JOptionPane.showMessageDialog(induk, PESAN_DITOLAK,
                "Akses Ditolak", JOptionPane.ERROR_MESSAGE);

        return false;
    }
}
