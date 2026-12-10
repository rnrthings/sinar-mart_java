package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import model.DetailTransaksi;
import model.Pembayaran;
import model.Transaksi;
import util.MiniJson;

/**
 * Penyimpanan lokal berbasis berkas JSON (satu objek per baris).
 * Dipakai agar transaksi tetap tersimpan walaupun jaringan/server
 * terputus, sesuai Tugas 4 SAS.
 */
public class PenyimpananLokal {

    private static final DateTimeFormatter FORMAT_WAKTU =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final Path folder;
    private final Path fileTransaksi;
    private final Path fileShift;

    public PenyimpananLokal() {
        this(Paths.get("data"));
    }

    public PenyimpananLokal(Path folder) {

        this.folder = folder;
        this.fileTransaksi = folder.resolve("transaksi_lokal.jsonl");
        this.fileShift = folder.resolve("shift_lokal.jsonl");

        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new RuntimeException(
                "Gagal membuat folder data: " + e.getMessage()
            );
        }
    }

    // ---------------------------------------------------------------
    // Transaksi lokal
    // ---------------------------------------------------------------

    /** Menyimpan transaksi lunas beserta status pengirimannya. */
    public synchronized void simpanTransaksi(Transaksi transaksi,
            Pembayaran pembayaran, int shiftId, String statusKirim) {

        if (transaksi == null || pembayaran == null) {
            throw new IllegalArgumentException(
                "Transaksi dan pembayaran wajib diisi!"
            );
        }

        if (adaKunci(transaksi.getKunciUnik())) {
            throw new IllegalStateException(
                "Transaksi dengan kunci yang sama sudah tersimpan!"
            );
        }

        StringBuilder sb = new StringBuilder();

        sb.append('{');
        sb.append("\"kunci\":").append(MiniJson.str(
                transaksi.getKunciUnik()));
        sb.append(",\"no\":").append(MiniJson.str(
                transaksi.getNoTransaksi()));
        sb.append(",\"waktu\":").append(MiniJson.str(
                transaksi.getTanggal().format(FORMAT_WAKTU)));
        sb.append(",\"kasir\":").append(MiniJson.str(
                transaksi.getNamaKasir()));
        sb.append(",\"metode\":").append(MiniJson.str(
                pembayaran.getMetode()));
        sb.append(",\"subtotal\":").append(
                MiniJson.number(transaksi.hitungSubtotal()));
        sb.append(",\"diskon\":").append(
                MiniJson.number(transaksi.hitungDiskon()));
        sb.append(",\"total\":").append(
                MiniJson.number(transaksi.hitungTotal()));
        sb.append(",\"dibayar\":").append(
                MiniJson.number(pembayaran.getNominalDibayar()));
        sb.append(",\"kembali\":").append(
                MiniJson.number(pembayaran.hitungKembalian()));
        sb.append(",\"referensi\":").append(MiniJson.str(
                pembayaran.getReferensi()));
        sb.append(",\"shift\":").append(shiftId);
        sb.append(",\"status\":").append(MiniJson.str(
                transaksi.getStatus()));
        sb.append(",\"statusKirim\":").append(MiniJson.str(statusKirim));
        sb.append(",\"items\":[");

        List<DetailTransaksi> daftar = transaksi.getDaftarBarang();

        for (int i = 0; i < daftar.size(); i++) {

            DetailTransaksi detail = daftar.get(i);

            if (i > 0) {
                sb.append(',');
            }

            sb.append('{');
            sb.append("\"kode\":").append(MiniJson.str(
                    detail.getBarang().getKode()));
            sb.append(",\"nama\":").append(MiniJson.str(
                    detail.getBarang().getNama()));
            sb.append(",\"jumlah\":").append(detail.getJumlah());
            sb.append(",\"harga\":").append(MiniJson.number(
                    detail.getBarang().getHargaJual()));
            sb.append(",\"subtotal\":").append(MiniJson.number(
                    detail.getSubtotal()));
            sb.append('}');
        }

        sb.append("]}");

        tulisBaris(fileTransaksi, sb.toString());
    }

    /** Mengubah status kirim sebuah transaksi (MENUNGGU/TERKIRIM). */
    public synchronized void perbaruiStatusKirim(String kunci,
            String statusKirim) {

        List<Map<String, Object>> semua = baca(fileTransaksi);
        List<String> hasil = new ArrayList<>();
        boolean berubah = false;

        for (Map<String, Object> baris : semua) {

            if (kunci.equals(teks(baris, "kunci"))) {
                baris.put("statusKirim", statusKirim);
                berubah = true;
            }

            hasil.add(tulisUlang(baris));
        }

        if (berubah) {
            tulisSemua(fileTransaksi, hasil);
        }
    }

    /** Daftar transaksi lokal, urut dari yang paling lama. */
    public synchronized List<Map<String, Object>> semuaTransaksi() {
        return baca(fileTransaksi);
    }

    /**
     * Menghapus satu transaksi lokal berdasarkan kuncinya.
     * Mengembalikan false bila transaksi dengan kunci tersebut tidak ada.
     */
    public synchronized boolean hapusTransaksi(String kunci) {

        List<Map<String, Object>> semua = baca(fileTransaksi);
        List<String> hasil = new ArrayList<>();
        boolean terhapus = false;

        for (Map<String, Object> baris : semua) {

            if (kunci.equals(teks(baris, "kunci"))) {
                terhapus = true;
                continue;
            }

            hasil.add(tulisUlang(baris));
        }

        if (terhapus) {
            tulisSemua(fileTransaksi, hasil);
        }

        return terhapus;
    }

    public synchronized boolean adaKunci(String kunci) {

        for (Map<String, Object> baris : baca(fileTransaksi)) {
            if (kunci.equals(teks(baris, "kunci"))) {
                return true;
            }
        }

        return false;
    }

    /** Nomor urut terakhir untuk tanggal tertentu (format yyyymmdd). */
    public synchronized int nomorTerakhir(LocalDate tanggal) {

        String prefix = "TRX-"
                + tanggal.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-";

        int maksimal = 0;

        for (Map<String, Object> baris : baca(fileTransaksi)) {

            String no = teks(baris, "no");

            if (no.startsWith(prefix)) {

                try {
                    int urut = Integer.parseInt(
                        no.substring(prefix.length())
                    );

                    maksimal = Math.max(maksimal, urut);

                } catch (NumberFormatException e) {
                    // abaikan nomor dengan format lama
                }
            }
        }

        return maksimal;
    }

    public synchronized int hitungStatusKirim(String statusKirim) {

        int jumlah = 0;

        for (Map<String, Object> baris : baca(fileTransaksi)) {
            if (statusKirim.equals(teks(baris, "statusKirim"))) {
                jumlah++;
            }
        }

        return jumlah;
    }

    // ---------------------------------------------------------------
    // Shift lokal
    // ---------------------------------------------------------------

    /** Shift yang masih terbuka untuk kasir, atau null. */
    public synchronized Map<String, Object> shiftAktif(int kasirId) {

        for (Map<String, Object> baris : baca(fileShift)) {

            if ((int) angka(baris, "kasir") == kasirId
                    && !benar(baris, "terkunci")) {
                return baris;
            }
        }

        return null;
    }

    /** Membuka shift lokal. Mengembalikan -1 bila sudah ada shift aktif. */
    public synchronized int bukaShift(int kasirId, double modalAwal) {

        if (shiftAktif(kasirId) != null) {
            return -1;
        }

        int idBaru = 1;

        for (Map<String, Object> baris : baca(fileShift)) {
            idBaru = Math.max(idBaru, (int) angka(baris, "id") + 1);
        }

        StringBuilder sb = new StringBuilder();
        sb.append('{');
        sb.append("\"id\":").append(idBaru);
        sb.append(",\"kasir\":").append(kasirId);
        sb.append(",\"modal\":").append(MiniJson.number(modalAwal));
        sb.append(",\"buka\":").append(MiniJson.str(
                LocalDateTime.now().format(FORMAT_WAKTU)));
        sb.append(",\"tutup\":null");
        sb.append(",\"uangFisik\":0");
        sb.append(",\"selisih\":0");
        sb.append(",\"terkunci\":false");
        sb.append('}');

        tulisBaris(fileShift, sb.toString());

        return idBaru;
    }

    /**
     * Menutup shift lokal dan mengembalikan rekapnya.
     * Mengembalikan null bila tidak ada shift aktif.
     */
    public synchronized Map<String, Object> tutupShift(int kasirId,
            double uangFisik) {
        return tutupShift(kasirId, uangFisik, "");
    }

    public synchronized Map<String, Object> tutupShift(int kasirId,
            double uangFisik, String catatan) {

        Map<String, Object> aktif = shiftAktif(kasirId);

        if (aktif == null) {
            return null;
        }

        int id = (int) angka(aktif, "id");
        double modal = angka(aktif, "modal");

        double tunai = 0;
        double nonTunai = 0;
        int jumlah = 0;

        for (Map<String, Object> trx : baca(fileTransaksi)) {

            if ((int) angka(trx, "shift") != id) {
                continue;
            }

            double total = angka(trx, "total");

            if ("tunai".equals(teks(trx, "metode"))) {
                tunai += total;
            } else {
                nonTunai += total;
            }

            jumlah++;
        }

        double seharusnya = modal + tunai;
        double selisih = uangFisik - seharusnya;

        Map<String, Object> rekap = aktif;
        rekap.put("tutup", LocalDateTime.now().format(FORMAT_WAKTU));
        rekap.put("uangFisik", uangFisik);
        rekap.put("selisih", selisih);
        rekap.put("terkunci", Boolean.TRUE);
        rekap.put("penjualanTunai", tunai);
        rekap.put("penjualanNonTunai", nonTunai);
        rekap.put("jumlahTransaksi", jumlah);
        rekap.put("seharusnya", seharusnya);
        rekap.put("catatan", catatan == null ? "" : catatan);

        List<Map<String, Object>> semua = baca(fileShift);
        List<String> hasil = new ArrayList<>();

        for (Map<String, Object> baris : semua) {

            if ((int) angka(baris, "id") == id) {
                hasil.add(tulisUlang(rekap));
            } else {
                hasil.add(tulisUlang(baris));
            }
        }

        tulisSemua(fileShift, hasil);

        return rekap;
    }

    // ---------------------------------------------------------------
    // Utilitas berkas
    // ---------------------------------------------------------------

    private List<Map<String, Object>> baca(Path file) {

        List<Map<String, Object>> hasil = new ArrayList<>();

        if (!Files.exists(file)) {
            return hasil;
        }

        try {
            for (String baris : Files.readAllLines(
                    file, StandardCharsets.UTF_8)) {

                if (baris.trim().isEmpty()) {
                    continue;
                }

                try {
                    hasil.add(MiniJson.parseObject(baris));
                } catch (RuntimeException e) {
                    // baris rusak dilewati agar data lain tetap terbaca
                }
            }

        } catch (IOException e) {
            throw new RuntimeException(
                "Gagal membaca " + file.getFileName() + ": "
                + e.getMessage()
            );
        }

        return hasil;
    }

    private void tulisBaris(Path file, String baris) {

        try {
            Files.createDirectories(folder);
            Files.write(file,
                (baris + System.lineSeparator())
                    .getBytes(StandardCharsets.UTF_8),
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new RuntimeException(
                "Gagal menyimpan " + file.getFileName() + ": "
                + e.getMessage()
            );
        }
    }

    private void tulisSemua(Path file, List<String> baris) {

        try {
            Path sementara = file.resolveSibling(
                file.getFileName() + ".tmp"
            );

            StringBuilder sb = new StringBuilder();

            for (String b : baris) {
                sb.append(b).append(System.lineSeparator());
            }

            Files.write(sementara,
                sb.toString().getBytes(StandardCharsets.UTF_8));

            Files.move(sementara, file,
                StandardCopyOption.REPLACE_EXISTING);

        } catch (IOException e) {
            throw new RuntimeException(
                "Gagal memperbarui " + file.getFileName() + ": "
                + e.getMessage()
            );
        }
    }

    @SuppressWarnings("unchecked")
    private String tulisUlang(Map<String, Object> map) {

        StringBuilder sb = new StringBuilder("{");
        boolean pertama = true;

        for (Map.Entry<String, Object> entry : map.entrySet()) {

            if (!pertama) {
                sb.append(',');
            }

            pertama = false;

            sb.append(MiniJson.str(entry.getKey())).append(':');
            sb.append(nilaiJson(entry.getValue()));
        }

        return sb.append('}').toString();
    }

    @SuppressWarnings("unchecked")
    private String nilaiJson(Object nilai) {

        if (nilai == null) {
            return "null";
        }

        if (nilai instanceof String) {
            return MiniJson.str((String) nilai);
        }

        if (nilai instanceof Boolean) {
            return nilai.toString();
        }

        if (nilai instanceof Number) {
            return MiniJson.number(((Number) nilai).doubleValue());
        }

        if (nilai instanceof Map) {

            Map<String, Object> map = (Map<String, Object>) nilai;

            StringBuilder sb = new StringBuilder("{");
            boolean pertama = true;

            for (Map.Entry<String, Object> entry : map.entrySet()) {

                if (!pertama) {
                    sb.append(',');
                }

                pertama = false;

                sb.append(MiniJson.str(entry.getKey()))
                  .append(':')
                  .append(nilaiJson(entry.getValue()));
            }

            return sb.append('}').toString();
        }

        if (nilai instanceof List) {

            StringBuilder sb = new StringBuilder("[");
            boolean pertama = true;

            for (Object item : (List<Object>) nilai) {

                if (!pertama) {
                    sb.append(',');
                }

                pertama = false;

                sb.append(nilaiJson(item));
            }

            return sb.append(']').toString();
        }

        return MiniJson.str(nilai.toString());
    }

    // ---------------------------------------------------------------
    // Pembantu tipe data
    // ---------------------------------------------------------------

    public static String teks(Map<String, Object> map, String key) {

        Object nilai = map.get(key);

        return nilai == null ? "" : nilai.toString();
    }

    public static double angka(Map<String, Object> map, String key) {

        Object nilai = map.get(key);

        if (nilai instanceof Number) {
            return ((Number) nilai).doubleValue();
        }

        if (nilai instanceof String) {
            try {
                return Double.parseDouble((String) nilai);
            } catch (NumberFormatException e) {
                return 0;
            }
        }

        return 0;
    }

    public static boolean benar(Map<String, Object> map, String key) {

        Object nilai = map.get(key);

        if (nilai instanceof Boolean) {
            return (Boolean) nilai;
        }

        return nilai != null && "true".equalsIgnoreCase(nilai.toString());
    }
}
