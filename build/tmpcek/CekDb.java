import java.sql.*;
public class CekDb {
  public static void main(String[] a) {
    try {
      Class.forName("org.mariadb.jdbc.Driver");
      Connection c = DriverManager.getConnection("jdbc:mariadb://localhost:3306/db_sinar_mart?sslMode=disable","app_web","PasswordBaruKamu456!");
      System.out.println("CONNECTED");
      ResultSet rs = c.createStatement().executeQuery("SHOW TABLES");
      while (rs.next()) System.out.println("TABLE " + rs.getString(1));
      ResultSet r2 = c.createStatement().executeQuery("SHOW TRIGGERS");
      while (r2.next()) System.out.println("TRIGGER " + r2.getString(1));
    } catch (Exception e) { System.out.println("FAIL: " + e); }
  }
}
