package atm;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnect {

    // EDIT these to match your MySQL credentials
    private static final String URL = "jdbc:mysql://localhost:3306/atm?serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASS = ""; // put your mysql password here

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("JDBC Driver not found: " + e.getMessage());
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
