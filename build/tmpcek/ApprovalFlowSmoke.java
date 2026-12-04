import service.BarangService;

public class ApprovalFlowSmoke {
    public static void main(String[] args) {
        BarangService bs = new BarangService();
        boolean diajukan = bs.ajukanPerubahanHarga("B001", 1000.0, 3, "uji smoke");
        System.out.println("ajukan: " + diajukan);
        int rows = bs.getPermintaanHargaMenunggu().getRowCount();
        System.out.println("pending rows: " + rows);
        // tolak permintaan terakhir (id = max)
        // cari id dengan query via service? gunakan baris pertama
        int id = (int) bs.getPermintaanHargaMenunggu().getValueAt(rows-1, 0);
        System.out.println("tolak id: " + id + " -> " + bs.tolakPerubahanHarga(id, 1));
        System.out.println("pending rows setelah tolak: " + bs.getPermintaanHargaMenunggu().getRowCount());
    }
}
