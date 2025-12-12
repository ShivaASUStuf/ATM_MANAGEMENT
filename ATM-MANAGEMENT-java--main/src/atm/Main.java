package atm;

import java.util.List;
import java.util.Scanner;

public class Main {

    private static final String TRANSACTION_TABLE_SQL =
        "-- If you want transaction history, run this SQL in your DB (optional):\n" +
        "CREATE TABLE IF NOT EXISTS transactions (\n" +
        "  id INT AUTO_INCREMENT PRIMARY KEY,\n" +
        "  userid INT NOT NULL,\n" +
        "  type VARCHAR(20) NOT NULL,\n" +
        "  amount DECIMAL(10,2) NOT NULL,\n" +
        "  target_userid INT DEFAULT NULL,\n" +
        "  tx_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP\n" +
        ");\n" +
        "-- Note: This is only a suggestion. The program will NOT create this table for you.";

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.println("=== Simple ATM (Balance / Withdraw / Deposit / Change PIN / View Tx) ===");

        // get numeric userid
        int userid = -1;
        while (true) {
            System.out.print("Enter User ID (numeric): ");
            String u = sc.nextLine().trim();
            try {
                userid = Integer.parseInt(u);
                break;
            } catch (NumberFormatException ex) {
                System.out.println("Please enter a numeric userid.");
            }
        }

        System.out.print("Enter password: ");
        String password = sc.nextLine();

        if (!ATMDAO.validatePassword(userid, password)) {
            System.out.println("Invalid credentials. Exiting.");
            sc.close();
            return;
        }

        System.out.println("Login successful.");

        boolean running = true;
        while (running) {
            System.out.println("\nMenu:");
            System.out.println("1. Check Balance");
            System.out.println("2. Withdraw");
            System.out.println("3. Deposit");
            System.out.println("4. Change PIN");
            System.out.println("5. View Transactions (last N)"); 
            System.out.println("6. Exit");
            System.out.print("Choice: ");
            String choice = sc.nextLine().trim();

            switch (choice) {
                case "1":
                    double bal = ATMDAO.getBalance(userid);
                    if (bal >= 0) System.out.printf("Balance: %.2f%n", bal);
                    else System.out.println("Error retrieving balance.");
                    break;

                case "2":
                    System.out.print("Enter amount to withdraw: ");
                    String wStr = sc.nextLine().trim();
                    try {
                        double wAmt = Double.parseDouble(wStr);
                        if (ATMDAO.withdraw(userid, wAmt)) {
                            System.out.println("Withdrawal successful.");
                            System.out.printf("New balance: %.2f%n", ATMDAO.getBalance(userid));
                        } else {
                            System.out.println("Withdrawal failed.");
                        }
                    } catch (NumberFormatException ex) {
                        System.out.println("Invalid amount.");
                    }
                    break;

                case "3":
                    System.out.print("Enter amount to deposit: ");
                    String dStr = sc.nextLine().trim();
                    try {
                        double dAmt = Double.parseDouble(dStr);
                        if (ATMDAO.deposit(userid, dAmt)) {
                            System.out.println("Deposit successful.");
                            System.out.printf("New balance: %.2f%n", ATMDAO.getBalance(userid));
                        } else {
                            System.out.println("Deposit failed.");
                        }
                    } catch (NumberFormatException ex) {
                        System.out.println("Invalid amount.");
                    }
                    break;

                case "4":
                    System.out.print("Enter new PIN/password: ");
                    String newPin = sc.nextLine();
                    System.out.print("Confirm new PIN/password: ");
                    String conf = sc.nextLine();
                    if (!newPin.equals(conf)) {
                        System.out.println("Pins do not match. Aborted.");
                        break;
                    }
                    if (ATMDAO.changePin(userid, newPin)) {
                        System.out.println("PIN changed successfully. Please use the new PIN next time.");
                    } else {
                        System.out.println("Failed to change PIN.");
                    }
                    break;

                case "5":
                    System.out.print("How many recent transactions to show? (e.g. 10): ");
                    String nStr = sc.nextLine().trim();
                    int n = 10;
                    try { n = Integer.parseInt(nStr); if (n <= 0) n = 10; } catch (NumberFormatException ex) { n = 10; }
                    List<String> history = ATMDAO.getTransactionHistory(userid, n);
                    if (history == null) {
                        System.out.println("\nNo `transactions` table found in DB.");
                        System.out.println("If you want to enable transaction history, run the following SQL manually in your database:");
                        System.out.println(TRANSACTION_TABLE_SQL);
                    } else if (history.isEmpty()) {
                        System.out.println("No transactions found.");
                    } else {
                        System.out.println("Last transactions:");
                        history.forEach(System.out::println);
                    }
                    break;

                case "6":
                    running = false;
                    System.out.println("Goodbye!");
                    break;

                default:
                    System.out.println("Invalid choice.");
            }
        }

        sc.close();
    }
}
