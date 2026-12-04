import koneksi.Koneksi;
import java.sql.*;
public class Schema {
  public static void main(String[] args) throws Exception {
    Connection c = Koneksi.getConnection();
    DatabaseMetaData md = c.getMetaData();
    ResultSet rs = md.getTables(null, null, "%", new String[]{"TABLE"});
    while (rs.next()) {
      String t = rs.getString("TABLE_NAME");
      System.out.println("TABLE: " + t);
      ResultSet cols = md.getColumns(null, null, t, "%");
      while (cols.next()) {
        System.out.println("  " + cols.getString("COLUMN_NAME") + " " + cols.getString("TYPE_NAME"));
      }
      cols.close();
    }
    rs.close();
    c.close();
  }
}
