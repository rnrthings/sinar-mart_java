package service;

import koneksi.Koneksi;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

import util.MiniJson;

/**
 * Layanan login. Bila database tidak dapat dihubungi, akun lokal
 * dipakai agar aplikasi tetap dapat didemokan saat offline.
 */
public class LoginService {

    public static final String PERAN_KASIR = "kasir";
    public static final String PERAN_ADMIN = "admin_gudang";
    public static final String PERAN_PEMILIK = "pemilik";
    public static final String PERAN_PEMASOK = "pemasok";

    private final Path filePengguna;

    public LoginService() {
        this(Paths.get("data"));
    }

    public LoginService(Path folder) {
        this.filePengguna = folder.resolve("pengguna.jsonl");
        siapkanAkunLokal(folder);
    }

    /** Akun lokal bawaan, hanya dipakai bila database tidak tersedia. */
    private void siapkanAkunLokal(Path folder) {

        try {
            Files.createDirectories(folder);

            if (Files.exists(filePengguna)) {
                return;
            }

            StringBuilder sb = new StringBuilder();

            sb.append(akun("rina", "kasir123", PERAN_KASIR));
            sb.append(akun("admin", "admin123", PERAN_ADMIN));
            sb.append(akun("pemilik", "pemilik123", PERAN_PEMILIK));
            sb.append(akun("pemasok", "pemasok123", PERAN_PEMASOK));

            Files.write(filePengguna,
                sb.toString().getBytes(StandardCharsets.UTF_8));

        } catch (IOException e) {
            throw new RuntimeException(
                "Gagal menyiapkan akun lokal: " + e.getMessage()
            );
        }
    }

    private String akun(String username, String password, String peran) {

        return "{\"username\":" + MiniJson.str(username)
                + ",\"hash\":" + MiniJson.str(hash(password))
                + ",\"peran\":" + MiniJson.str(peran) + "}"
                + System.lineSeparator();
    }

    public String login(String username, String password) {

        if (username == null || password == null) {
            return null;
        }

        String sql = "SELECT peran FROM pengguna "
                   + "WHERE username = ? AND password_hash = ? "
                   + "AND aktif = 'online'";

        try (Connection conn = Koneksi.getConnection()) {

            if (conn != null) {

                try (PreparedStatement ps =
                        conn.prepareStatement(sql)) {

                    ps.setString(1, username.trim());
                    ps.setString(2, hash(password));

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return rs.getString("peran");
                        }
                    }

                    // database menjawab, tetapi akun tidak ada
                    return null;
                }
            }

        } catch (Exception e) {
            System.out.println(
                "Login database gagal, memakai akun lokal: "
                + e.getMessage()
            );
        }

        return loginLokal(username, password);
    }

    private String loginLokal(String username, String password) {

        String hash = hash(password);

        try {
            for (String baris : Files.readAllLines(
                    filePengguna, StandardCharsets.UTF_8)) {

                if (baris.trim().isEmpty()) {
                    continue;
                }

                java.util.Map<String, Object> akun =
                    MiniJson.parseObject(baris);

                if (username.trim().equals(
                        PenyimpananLokal.teks(akun, "username"))
                        && hash.equals(
                        PenyimpananLokal.teks(akun, "hash"))) {

                    return PenyimpananLokal.teks(akun, "peran");
                }
            }

        } catch (IOException | RuntimeException e) {
            System.out.println(
                "Gagal membaca akun lokal: " + e.getMessage()
            );
        }

        return null;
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
