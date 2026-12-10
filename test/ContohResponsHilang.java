import java.nio.file.Files;
import java.nio.file.Path;

import service.LayananServer;
import service.PenyimpananLokal;
import util.MiniJson;

/**
 * Contoh menjalankan ulang uji "respons hilang + kirim ulang tetap satu
 * transaksi" secara manual, dengan keluaran langkah demi langkah.
 *
 * Jalankan:
 *   java -cp "build/test-kelas;build/classes;dist/lib/*" ContohResponsHilang
 */
public class ContohResponsHilang {

    public static void main(String[] args) throws Exception {

        // Folder baru supaya data lama tidak ikut terbaca.
        Path folder = Files.createTempDirectory("sinarmart-hilang");

        LayananServer server = new LayananServer(folder);

        String kunci = "kunci-contoh-1";
        String no = "TRX-20261210-0001";

        System.out.println("Folder data : " + folder);
        System.out.println("Kunci unik  : " + kunci);
        System.out.println();

        // 1. Server dibuat seolah respons berikutnya hilang.
        server.simulasiResponsHilangBerikutnya();

        LayananServer.HasilKirim kirim1 = server.kirimTransaksi(kunci, no);
        System.out.println("Kirim ke-1  : " + kirim1);

        // 2. Klien tidak menerima respons, jadi mengirim ulang.
        LayananServer.HasilKirim kirim2 = server.kirimTransaksi(kunci, no);
        System.out.println("Kirim ke-2  : " + kirim2);

        // 3. Kirim sekali lagi untuk memastikan tetap satu data.
        LayananServer.HasilKirim kirim3 = server.kirimTransaksi(kunci, no);
        System.out.println("Kirim ke-3  : " + kirim3);

        System.out.println();
        System.out.println("Jumlah data di server : "
                + server.getJumlahDataServer());
        System.out.println("Kunci sudah diterima  : "
                + server.isKunciDiterima(kunci));

        // 4. Kunci ganda di berkas server harus kosong.
        Path berkas = folder.resolve("server_transaksi.jsonl");

        System.out.println();
        System.out.println("Isi berkas server_transaksi.jsonl:");

        for (String baris : Files.readAllLines(berkas)) {
            System.out.println("  " + baris);
            System.out.println("    kunci = "
                    + PenyimpananLokal.teks(MiniJson.parseObject(baris), "kunci"));
        }

        System.out.println();
        System.out.println("Log server:");

        for (String satu : server.getLog()) {
            System.out.println("  " + satu);
        }

        boolean lulus = kirim1 == LayananServer.HasilKirim.RESPONS_HILANG
                && kirim2 == LayananServer.HasilKirim.DUPLIKAT
                && kirim3 == LayananServer.HasilKirim.DUPLIKAT
                && server.getJumlahDataServer() == 1;

        System.out.println();
        System.out.println(lulus ? "HASIL: LULUS - tetap 1 transaksi"
                : "HASIL: GAGAL");

        if (!lulus) {
            System.exit(1);
        }
    }
}
