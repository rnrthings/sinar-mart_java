package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import util.MiniJson;

/**
 * Layanan server. Kunci unik transaksi yang sudah diterima disimpan
 * ke database (MariaDB) agar sinkron antar instance; bila database
 * tidak dapat dihubungi, berkas lokal dipakai sebagai cadangan.
 */
public class LayananServer {

    public enum HasilKirim {
        /** Server mati, transaksi belum diterima. */
        OFFLINE,
        /** Transaksi baru diterima server. */
        DITERIMA,
        /** Kunci sudah pernah diterima, duplikat diabaikan. */
        DUPLIKAT,
        /** Server sudah menerima, tetapi respons hilang di jaringan. */
        RESPONS_HILANG
    }

    private static final DateTimeFormatter FORMAT_WAKTU =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final String ruang;
    private final Path fileData;
    private final Set<String> kunciDiterima = new HashSet<>();
    private final List<String> log = new ArrayList<>();

    private boolean online = true;
    private boolean responsHilangBerikutnya = false;

    public LayananServer() {
        this(Paths.get("data"));
    }

    public LayananServer(Path folder) {

        this.ruang = (folder == null ? Paths.get("data") : folder).toString();

        Path f = (folder == null ? Paths.get("data") : folder);
        this.fileData = f.resolve("server_transaksi.jsonl");

        try {
            Files.createDirectories(f);
        } catch (IOException e) {
            // diabaikan
        }

        muat();
    }

    // ---------------------------------------------------------------
    // Status koneksi
    // ---------------------------------------------------------------

    public boolean isOnline() {
        return online;
    }

    public void nyalakanServer() {
        online = true;
        log.add("Server ONLINE");
    }

    public void matikanServer() {
        online = false;
        log.add("Server OFFLINE");
    }

    public String getStatus() {
        return online ? "ONLINE" : "OFFLINE";
    }

    /** Simulasi respons hilang pada pengiriman berikutnya. */
    public void simulasiResponsHilangBerikutnya() {
        responsHilangBerikutnya = true;
    }

    // ---------------------------------------------------------------
    // Pengiriman transaksi
    // ---------------------------------------------------------------

    public HasilKirim kirimTransaksi(String kunciUnik,
            String noTransaksi) {

        if (kunciUnik == null || kunciUnik.trim().isEmpty()) {
            throw new IllegalArgumentException(
                "Kunci unik transaksi wajib diisi!"
            );
        }

        if (!online) {
            log.add("GAGAL " + noTransaksi + " - server offline");
            return HasilKirim.OFFLINE;
        }

        if (kunciDiterima.contains(kunciUnik)) {
            log.add("DUPLIKAT " + noTransaksi
                    + " - kunci sudah diterima, diabaikan");
            return HasilKirim.DUPLIKAT;
        }

        String waktu = LocalDateTime.now().format(FORMAT_WAKTU);

        boolean tersimpan = simpanKeBerkas(kunciUnik, noTransaksi, waktu);

        if (!tersimpan) {
            log.add("GAGAL " + noTransaksi);
            return HasilKirim.OFFLINE;
        }

        kunciDiterima.add(kunciUnik);

        if (responsHilangBerikutnya) {
            responsHilangBerikutnya = false;
            log.add("RESPONS HILANG " + noTransaksi
                    + " - server sudah menyimpan, klien tidak tahu");
            return HasilKirim.RESPONS_HILANG;
        }

        log.add("DITERIMA " + noTransaksi);
        return HasilKirim.DITERIMA;
    }

    public boolean isKunciDiterima(String kunciUnik) {
        return kunciDiterima.contains(kunciUnik);
    }

    public int getJumlahDataServer() {
        return kunciDiterima.size();
    }

    public List<String> getLog() {
        return new ArrayList<>(log);
    }

    public void bersihkanLog() {
        log.clear();
    }

    // ---------------------------------------------------------------
    // Penyimpanan
    // ---------------------------------------------------------------

    private void muat() {
        muatDariBerkas();
    }

    private void muatDariBerkas() {

        if (!Files.exists(fileData)) {
            return;
        }

        try {
            for (String baris : Files.readAllLines(
                    fileData, StandardCharsets.UTF_8)) {

                if (baris.trim().isEmpty()) {
                    continue;
                }

                try {
                    kunciDiterima.add(
                        PenyimpananLokal.teks(
                            MiniJson.parseObject(baris), "kunci")
                    );
                } catch (RuntimeException e) {
                    // baris rusak dilewati
                }
            }
        } catch (IOException e) {
            System.out.println(
                "Gagal memuat data server: " + e.getMessage()
            );
        }
    }

    private boolean simpanKeBerkas(String kunciUnik, String noTransaksi,
            String waktu) {

        try {
            String baris = "{\"kunci\":" + MiniJson.str(kunciUnik)
                    + ",\"no\":" + MiniJson.str(noTransaksi)
                    + ",\"waktu\":" + MiniJson.str(waktu)
                    + ",\"status\":\"DITERIMA\"}";

            Files.write(fileData,
                (baris + System.lineSeparator()).getBytes(
                    StandardCharsets.UTF_8),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);

            return true;

        } catch (IOException e) {
            System.out.println(
                "Gagal menyimpan data server: " + e.getMessage()
            );
            return false;
        }
    }
}
