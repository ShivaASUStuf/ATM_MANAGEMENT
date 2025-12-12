package atm;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ATMDAO {

    // Validate userid + password
    public static boolean validatePassword(int userid, String password) {
        String sql = "SELECT 1 FROM atm_users WHERE userid = ? AND password = ?";
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userid);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.out.println("validatePassword error: " + e.getMessage());
            return false;
        }
    }

    // Get balance (or -1 on error/not found)
    public static double getBalance(int userid) {
        String sql = "SELECT amount FROM atm_users WHERE userid = ?";
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("amount");
            }
        } catch (SQLException e) {
            System.out.println("getBalance error: " + e.getMessage());
        }
        return -1;
    }

    // Withdraw using transaction + SELECT ... FOR UPDATE
    public static boolean withdraw(int userid, double amount) {
        if (amount <= 0) return false;

        String selectForUpdate = "SELECT amount FROM atm_users WHERE userid = ? FOR UPDATE";
        String updateSql = "UPDATE atm_users SET amount = amount - ? WHERE userid = ?";
        Connection con = null;
        PreparedStatement psSelect = null;
        PreparedStatement psUpdate = null;
        ResultSet rs = null;

        try {
            con = DBConnect.getConnection();
            con.setAutoCommit(false);

            psSelect = con.prepareStatement(selectForUpdate);
            psSelect.setInt(1, userid);
            rs = psSelect.executeQuery();

            if (!rs.next()) {
                System.out.println("User not found.");
                con.rollback();
                return false;
            }

            double balance = rs.getDouble("amount");
            if (balance < amount) {
                System.out.println("Insufficient balance.");
                con.rollback();
                return false;
            }

            psUpdate = con.prepareStatement(updateSql);
            psUpdate.setDouble(1, amount);
            psUpdate.setInt(2, userid);
            int updated = psUpdate.executeUpdate();

            if (updated == 1) {
                con.commit();
                return true;
            } else {
                con.rollback();
                return false;
            }

        } catch (SQLException e) {
            System.out.println("withdraw error: " + e.getMessage());
            try { if (con != null) con.rollback(); } catch (SQLException ex) { /* ignore */ }
            return false;
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException ex) { /* ignore */ }
            try { if (psSelect != null) psSelect.close(); } catch (SQLException ex) { /* ignore */ }
            try { if (psUpdate != null) psUpdate.close(); } catch (SQLException ex) { /* ignore */ }
            try { if (con != null) { con.setAutoCommit(true); con.close(); } } catch (SQLException ex) { /* ignore */ }
        }
    }

    // Deposit (simple update inside transaction)
    public static boolean deposit(int userid, double amount) {
        if (amount <= 0) return false;

        String updateSql = "UPDATE atm_users SET amount = amount + ? WHERE userid = ?";
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(updateSql)) {
            con.setAutoCommit(false);
            ps.setDouble(1, amount);
            ps.setInt(2, userid);
            int updated = ps.executeUpdate();
            if (updated == 1) {
                con.commit();
                return true;
            } else {
                con.rollback();
                return false;
            }
        } catch (SQLException e) {
            System.out.println("deposit error: " + e.getMessage());
            return false;
        }
    }

    // Change PIN/password (returns true if updated)
    public static boolean changePin(int userid, String newPin) {
        if (newPin == null || newPin.isEmpty()) return false;
        String sql = "UPDATE atm_users SET password = ? WHERE userid = ?";
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            con.setAutoCommit(false);
            ps.setString(1, newPin);
            ps.setInt(2, userid);
            int updated = ps.executeUpdate();
            if (updated == 1) {
                con.commit();
                return true;
            } else {
                con.rollback();
                return false;
            }
        } catch (SQLException e) {
            System.out.println("changePin error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Get transaction history for a user.
     * IMPORTANT: This method assumes there is a table named `transactions` with
     * columns (id, userid, type, amount, target_userid, tx_time). If the table
     * does not exist, this method returns null.
     *
     * Returns: List<String> (each String is a human-readable line) or null if
     * the transactions table is missing.
     */
    public static List<String> getTransactionHistory(int userid, int limit) {
        String sql = "SELECT type, amount, target_userid, tx_time FROM transactions WHERE userid = ? ORDER BY tx_time DESC LIMIT ?";
        List<String> list = new ArrayList<>();
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userid);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String type = rs.getString("type");
                    double amt = rs.getDouble("amount");
                    int tuser = rs.getInt("target_userid");
                    java.sql.Timestamp ts = rs.getTimestamp("tx_time");
                    String line;
                    if (rs.wasNull() || tuser == 0) {
                        line = String.format("%s  %.2f  at %s", type, amt, ts.toString());
                    } else {
                        line = String.format("%s  %.2f  (target:%d)  at %s", type, amt, tuser, ts.toString());
                    }
                    list.add(line);
                }
            }
            return list;
        } catch (SQLException e) {
            // If the table doesn't exist, MySQL will report an error like "Table 'atm.transactions' doesn't exist"
            String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (msg.contains("doesn't exist") || msg.contains("does not exist") || msg.contains("unknown table")) {
                return null; // indicate missing table
            }
            System.out.println("getTransactionHistory error: " + e.getMessage());
            return new ArrayList<>(); // treat as empty on other errors
        }
    }
}
