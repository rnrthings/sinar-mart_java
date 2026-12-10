package service;

import koneksi.Koneksi;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Layanan login. Autentikasi hanya dilakukan terhadap tabel pengguna
 * di database SinarMart. Tidak ada akun lokal cadangan.
 */
public class LoginService {

    public static final String PERAN_KASIR = "kasir";
    public static final String PERAN_ADMIN = "admin_gudang";
    public static final String PERAN_PEMILIK = "pemilik";
    public static final String PERAN_PEMASOK = "pemasok";

    public LoginService() {
        this(Paths.get("data"));
    }

    public LoginService(Path folder) {
        // Parameter dipertahankan untuk kompatibilitas pemanggil lama.
        // Akun lokal tidak lagi dibuat maupun dipakai.
    }

    public String login(String username, String password) {

        if (username == null || password == null) {
            return null;
        }

        String sql = "SELECT peran, password_hash, aktif FROM pengguna "
                   + "WHERE username = ?";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn == null) {
                return null;
            }

            try (PreparedStatement ps =
                    conn.prepareStatement(sql)) {

                ps.setString(1, username.trim());

                try (ResultSet rs = ps.executeQuery()) {

                    if (!rs.next()) {
                        return null;
                    }

                    String peran = rs.getString("peran");
                    String hashDb = rs.getString("password_hash");
                    String aktif = rs.getString("aktif");

                    String status = aktif == null ? "" : aktif.trim();
                    boolean aktifOnline = "online".equalsIgnoreCase(status)
                        || "1".equals(status)
                        || "true".equalsIgnoreCase(status);

                    if (!aktifOnline) {
                        System.out.println("Akun " + username
                            + " tidak aktif (status: " + aktif + ")");
                        return null;
                    }

                    if (!cocok(password, hashDb)) {
                        return null;
                    }

                    return peran;
                }
            }

        } catch (Exception e) {
            System.out.println(
                "Login database gagal: " + e.getMessage()
            );
        }

        return null;
    }

    /** Mencocokkan password dengan hash bcrypt atau SHA-256 di database. */
    static boolean cocok(String password, String hashDb) {

        if (hashDb == null || hashDb.trim().isEmpty()) {
            return false;
        }

        String hash = hashDb.trim();

        if (hash.startsWith("$2")) {

            String bcrypt = hash.replaceFirst(
                    "^\\$2[abxy]\\$", "\\$2a\\$");

            try {
                return BCrypt.checkpw(password, bcrypt);
            } catch (RuntimeException e) {
                System.out.println(
                    "Hash bcrypt tidak valid: " + e.getMessage());
                return false;
            }
        }

        return hash(password).equalsIgnoreCase(hash);
    }

    static String hash(String password) {

        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hasil = md.digest(
                password.getBytes(StandardCharsets.UTF_8)
            );

            StringBuilder hex = new StringBuilder();

            for (byte b : hasil) {
                hex.append(String.format("%02x", b & 0xff));
            }

            return hex.toString();

        } catch (Exception e) {
            throw new RuntimeException("Gagal membuat hash password");
        }
    }
}