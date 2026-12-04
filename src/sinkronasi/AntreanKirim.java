package sinkronasi;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import service.LayananServer;
import service.PenyimpananLokal;
import util.MiniJson;

/**
 * Antrean transaksi yang menunggu dikirim ke Layanan Server.
 * Setiap entri membawa kunci unik transaksi sehingga pengiriman
 * ulang tetap aman (tidak menggandakan transaksi).
 */
public class AntreanKirim {

    private static final DateTimeFormatter FORMAT_WAKTU =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final Path folder;
    private final Path file;
    private final List<Map<String, Object>> antrean = new ArrayList<>();

    public AntreanKirim() {
        this(Paths.get("data"));
    }

    public AntreanKirim(Path folder) {

        this.folder = folder;
        this.file = folder.resolve("antrean.jsonl");
        muat();
    }

    private void muat() {

        try {
            Files.createDirectories(folder);

            if (!Files.exists(file)) {
                return;
            }

            for (String baris : Files.readAllLines(
                    file, StandardCharsets.UTF_8)) {

                if (baris.trim().isEmpty()) {
                    continue;
                }

                try {
                    antrean.add(MiniJson.parseObject(baris));
                } catch (RuntimeException e) {
                    // baris rusak dilewati
                }
            }

        } catch (IOException e) {
            throw new RuntimeException(
                "Gagal membaca antrean: " + e.getMessage()
            );
        }
    }

    private void simpan() {

        try {
            StringBuilder sb = new StringBuilder();

            for (Map<String, Object> entri : antrean) {
                sb.append("{\"kunci\":")
                  .append(MiniJson.str(
                        PenyimpananLokal.teks(entri, "kunci")))
                  .append(",\"no\":")
                  .append(MiniJson.str(
                        PenyimpananLokal.teks(entri, "no")))
                  .append(",\"waktu\":")
                  .append(MiniJson.str(
                        PenyimpananLokal.teks(entri, "waktu")))
                  .append('}')
                  .append(System.lineSeparator());
            }

            Files.write(file,
                sb.toString().getBytes(StandardCharsets.UTF_8));

        } catch (IOException e) {
            throw new RuntimeException(
                "Gagal menyimpan antrean: " + e.getMessage()
            );
        }
    }

    public synchronized void tambahAntrean(String kunciUnik,
            String noTransaksi) {

        if (kunciUnik == null || kunciUnik.trim().isEmpty()) {
            throw new IllegalArgumentException(
                "Kunci transaksi tidak boleh kosong!"
            );
        }

        for (Map<String, Object> entri : antrean) {
            if (kunciUnik.equals(
                    PenyimpananLokal.teks(entri, "kunci"))) {
                return;
            }
        }

        java.util.Map<String, Object> entri =
            new java.util.LinkedHashMap<>();

        entri.put("kunci", kunciUnik);
        entri.put("no", noTransaksi);
        entri.put("waktu", LocalDateTime.now().format(FORMAT_WAKTU));

        antrean.add(entri);
        simpan();
    }

    /**
     * Mengirim seluruh antrean. Entri dihapus hanya bila server
     * mengonfirmasi (DITERIMA atau DUPLIKAT yang diabaikan).
     */
    public synchronized int kirimSemua(LayananServer server) {

        if (!server.isOnline()) {
            return 0;
        }

        int terkirim = 0;

        List<Map<String, Object>> sisa = new ArrayList<>();

        for (Map<String, Object> entri : antrean) {

            String kunci = PenyimpananLokal.teks(entri, "kunci");
            String no = PenyimpananLokal.teks(entri, "no");

            LayananServer.HasilKirim hasil =
                server.kirimTransaksi(kunci, no);

            switch (hasil) {
                case DITERIMA:
                case DUPLIKAT:
                    terkirim++;
                    break;
                default:
                    sisa.add(entri);
            }
        }

        antrean.clear();
        antrean.addAll(sisa);
        simpan();

        return terkirim;
    }

    public synchronized int getJumlahAntrean() {
        return antrean.size();
    }

    public synchronized List<Map<String, Object>> getDaftarAntrean() {
        return new ArrayList<>(antrean);
    }

    public synchronized boolean isEmpty() {
        return antrean.isEmpty();
    }
}
