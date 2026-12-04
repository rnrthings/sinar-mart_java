import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

import service.NomorTransaksi;
import service.PenyimpananLokal;

public class UjiNomor {

    static int gagal = 0;

    static void cek(String nama, String harapan, String hasil) {
        boolean ok = harapan.equals(hasil);
        System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + nama
                + " -> " + hasil + (ok ? "" : " (harapan " + harapan + ")"));
        if (!ok) {
            gagal++;
        }
    }

    public static void main(String[] args) throws Exception {

        boolean online = args.length > 0 && "online".equals(args[0]);

        System.out.println("MODE: " + (online ? "ONLINE (database aktif)"
                : "OFFLINE (database tidak terjangkau)"));

        LocalDate tgl4 = LocalDate.of(2026, 12, 4);
        LocalDate tgl5 = LocalDate.of(2026, 12, 5);

        // Berkas lokal kosong
        Path kosong = Paths.get("build/tmpcek/nomor-kosong");
        Files.createDirectories(kosong);
        Files.deleteIfExists(kosong.resolve("transaksi_lokal.jsonl"));
        PenyimpananLokal lokalKosong = new PenyimpananLokal(kosong);

        // Tidak ada TRX-20261204 di database, jadi nomor berikutnya 0001
        cek("lokal kosong, tanggal 04",
                "TRX-20261204-0001",
                NomorTransaksi.berikutnya(lokalKosong, tgl4));

        // Database berisi TRX-20261205-0008, lokal kosong
        cek("lokal kosong, tanggal 05",
                online ? "TRX-20261205-0009" : "TRX-20261205-0001",
                NomorTransaksi.berikutnya(lokalKosong, tgl5));

        // Lokal punya 0009 (lebih besar dari DB 0001) -> pakai yang terbesar
        Path adaLokal = Paths.get("build/tmpcek/nomor-lokal");
        Files.createDirectories(adaLokal);
        Files.write(adaLokal.resolve("transaksi_lokal.jsonl"),
                ("{\"kunci\":\"lokal-1\",\"no\":\"TRX-20261204-0009\"}\n")
                    .getBytes(StandardCharsets.UTF_8));
        PenyimpananLokal lokalAda = new PenyimpananLokal(adaLokal);

        cek("lokal 0009 vs database 0001", "TRX-20261204-0010",
                NomorTransaksi.berikutnya(lokalAda, tgl4));

        System.out.println(gagal == 0
                ? "PENOMORAN OK"
                : "ADA " + gagal + " KEGAGALAN");
        System.exit(gagal == 0 ? 0 : 1);
    }
}
