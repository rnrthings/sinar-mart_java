package service;

/**
 * Peran pengguna yang sedang login, dipakai oleh penjagaan akses.
 * Bernilai null bila aplikasi dijalankan tanpa proses login
 * (misalnya dari method main() untuk keperluan demo).
 */
public final class Sesi {

    private static String peran;

    private Sesi() {
    }

    public static void masuk(String peranBaru) {
        peran = peranBaru;
    }

    public static void keluar() {
        peran = null;
    }

    public static String getPeran() {
        return peran;
    }
}
