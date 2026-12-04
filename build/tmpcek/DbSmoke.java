import koneksi.Koneksi;
import java.sql.*;
public class DbSmoke {
    public static void main(String[] args) {
        try (Connection c = Koneksi.getConnection()) {
            System.out.println("conn=" + c);
            if (c != null) {
                try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM pemasok");
                     ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) System.out.println("count=" + rs.getInt(1));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        System.out.println("DB_SMOKE_OK");
    }
}