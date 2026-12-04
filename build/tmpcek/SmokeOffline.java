import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import model.Barang;
import model.Tunai;
import model.Transaksi;
import model.RekapShift;
import service.BarangService;
import service.LayananServer;
import service.PenyimpananLokal;
import service.ShiftService;
import sinkronasi.AntreanKirim;

public class SmokeOffline {

    public static void main(String[] a) throws Exception {

        Path folder = Files.createTempDirectory("smoke-sinar");
        Path folderServer = Files.createTempDirectory("smoke-server");

        BarangService barangService = new BarangService();
        PenyimpananLokal penyimpanan = new PenyimpananLokal(folder);
        ShiftService shift = new ShiftService(penyimpanan);

        System.out.println("Buka shift: " + shift.bukaShift(2, 200000));
        System.out.println("Shift aktif: " + shift.getShiftAktif(2));
        System.out.println("Buka shift kedua: " + shift.bukaShift(2, 50000));

        LayananServer server = new LayananServer(folderServer);
        AntreanKirim antrean = new AntreanKirim(folderServer);

        server.matikanServer();

        Transaksi trx = new Transaksi("TRX-20261205-0007", "Rina");
        Barang beras = barangService.cariBarang("B001");
        Barang minyak = barangService.cariBarang("B002");
        Barang teh = barangService.cariBarang("B003");
        trx.tambahBarang(beras, 1);
        trx.tambahBarang(minyak, 2);
        trx.tambahBarang(teh, 3);
        trx.lunasi();

        System.out.println("Subtotal: " + trx.hitungSubtotal());
        System.out.println("Diskon: " + trx.hitungDiskon());
        System.out.println("Total: " + trx.hitungTotal());

        // status 1 = lokal (shift id 1)
        penyimpanan.simpanTransaksi(trx,
            new Tunai(trx.hitungTotal(), 120000), 1, "MENUNGGU");
        antrean.tambahAntrean(trx.getKunciUnik(), trx.getNoTransaksi());

        System.out.println("Stok B003 setelah jual: "
            + barangService.cariBarang("B003").getStok());

        server.nyalakanServer();
        System.out.println("Kirim antrean: " + antrean.kirimSemua(server));
        System.out.println("Data server: " + server.getJumlahDataServer());
        System.out.println("Sisa antrean: " + antrean.getJumlahAntrean());

        // kirim ulang
        System.out.println("Kirim ulang: " + antrean.kirimSemua(server)
            + " data server: " + server.getJumlahDataServer());

        penyimpanan.perbaruiStatusKirim(trx.getKunciUnik(), "TERKIRIM");

        for (Map<String, Object> b : penyimpanan.semuaTransaksi()) {
            System.out.println("Riwayat: " + b.get("no")
                + " status=" + b.get("statusKirim")
                + " total=" + b.get("total"));
        }

        RekapShift rekap = shift.tutupShift(2, 310000);
        System.out.println("Uang seharusnya: " + rekap.getUangSeharusnya());
        System.out.println("Selisih: " + rekap.getSelisih());
        System.out.println("Shift aktif setelah tutup: "
            + shift.getShiftAktif(2));

        System.out.println("SMOKE OK");
    }
}
