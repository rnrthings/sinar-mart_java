
package koneksi;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Koneksi {

    private static final String URL =
        "jdbc:mariadb://localhost:3306/db_sinar_mart?sslMode=disable";

    private static final String USER = "app_web";
    private static final String PASSWORD = "PasswordBaruKamu456!";

    public static Connection getConnection() {
        try {
            Class.forName("org.mariadb.jdbc.Driver");

            Connection conn = DriverManager.getConnection(
                URL, USER, PASSWORD
            );

            return conn;

        } catch (ClassNotFoundException | SQLException e) {
            System.out.println("Koneksi database gagal: "
                    + e.getMessage());
            return null;
        }
    }
}
