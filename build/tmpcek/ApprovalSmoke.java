import service.ReturService;
import service.BarangService;

public class ApprovalSmoke {
    public static void main(String[] args) {
        ReturService rs = new ReturService();
        System.out.println("Retur menunggu rows: " + rs.getReturMenunggu().getRowCount());
        BarangService bs = new BarangService();
        System.out.println("Permintaan harga menunggu rows: " + bs.getPermintaanHargaMenunggu().getRowCount());
        System.out.println("OK");
    }
}
