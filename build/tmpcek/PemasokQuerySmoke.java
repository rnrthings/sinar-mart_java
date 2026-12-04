import koneksi.Koneksi;
import java.sql.*;
public class PemasokQuerySmoke {
    public static void main(String[] args) {
        try (Connection c = Koneksi.getConnection()) {
            System.out.println("conn=" + c);
            String sql = "SELECT id, nama, telepon, alamat FROM pemasok ORDER BY nama";
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                System.out.println("query ok");
                while (rs.next()) {
                    System.out.println(rs.getInt("id") + " " + rs.getString("nama"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        System.out.println("DONE");
    }
}