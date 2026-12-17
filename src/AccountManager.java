import java.math.BigDecimal;
import java.sql.*;
import java.util.Scanner;

public class AccountManager {

    // maximum debit + transfer per day
    private static final BigDecimal DAILY_LIMIT = new BigDecimal("25000");

    private Connection c1;
    private Scanner sc;

    AccountManager(Connection c1, Scanner sc) {
        this.c1 = c1;
        this.sc = sc;
    }

    public void credit_money(long account_number) throws SQLException {
        BigDecimal amount = read_amount();
        if (amount == null) return;
        String pin = read("Enter Security PIN: ");

        try {
            c1.setAutoCommit(false);
            if (check_pin(account_number, pin) == null) return;

            change_balance(account_number, amount);
            record(account_number, "CREDIT", amount);
            c1.commit();
            System.out.println("Rs " + amount + " credited successfully.");
        } finally {
            end_transaction();
        }
    }

    public void debit_money(long account_number) throws SQLException {
        BigDecimal amount = read_amount();
        if (amount == null) return;
        String pin = read("Enter Security PIN: ");

        try {
            c1.setAutoCommit(false);
            BigDecimal balance = check_pin(account_number, pin);
            if (balance == null || !can_withdraw(account_number, amount, balance)) return;

            change_balance(account_number, amount.negate());
            record(account_number, "DEBIT", amount);
            c1.commit();
            System.out.println("Rs " + amount + " debited successfully.");
        } finally {
            end_transaction();
        }
    }

    public void transfer_money(long sender) throws SQLException {
        long receiver;
        try {
            receiver = Long.parseLong(read("Enter Receiver Account Number: ").trim());
        } catch (NumberFormatException e) {
            System.out.println("Invalid account number!");
            return;
        }
        if (receiver == sender) {
            System.out.println("You cannot transfer to your own account!");
            return;
        }
        BigDecimal amount = read_amount();
        if (amount == null) return;
        String pin = read("Enter Security PIN: ");

        try {
            c1.setAutoCommit(false);
            BigDecimal balance = check_pin(sender, pin);
            if (balance == null || !can_withdraw(sender, amount, balance)) return;

            if (change_balance(receiver, amount) == 0) {
                System.out.println("Receiver account not found!");
                return;
            }
            change_balance(sender, amount.negate());
            record(sender, "TRANSFER_OUT", amount);
            record(receiver, "TRANSFER_IN", amount);
            c1.commit();
            System.out.println("Rs " + amount + " transferred successfully.");
        } finally {
            end_transaction();
        }
    }

    public void getBalance(long account_number) throws SQLException {
        String pin = read("Enter Security PIN: ");
        try {
            c1.setAutoCommit(false);
            BigDecimal balance = check_pin(account_number, pin);
            if (balance == null) return;
            c1.commit();
            System.out.println("Balance is: Rs " + balance);
        } finally {
            end_transaction();
        }
    }

    // last 10 transactions
    public void mini_statement(long account_number) throws SQLException {
        String pin = read("Enter Security PIN: ");
        try {
            c1.setAutoCommit(false);
            if (check_pin(account_number, pin) == null) return;

            String query = "SELECT type, amount, created_at FROM transactions "
                    + "WHERE account_number = ? ORDER BY id DESC LIMIT 10";
            try (PreparedStatement p1 = c1.prepareStatement(query)) {
                p1.setLong(1, account_number);
                try (ResultSet r1 = p1.executeQuery()) {
                    System.out.println("\n--- MINI STATEMENT ---");
                    boolean found = false;
                    while (r1.next()) {
                        found = true;
                        System.out.println(r1.getTimestamp("created_at") + " | "
                                + r1.getString("type") + " | Rs " + r1.getBigDecimal("amount"));
                    }
                    if (!found) System.out.println("No transactions yet.");
                }
            }
            c1.commit();
        } finally {
            end_transaction();
        }
    }

    public void change_pin(long account_number) throws SQLException {
        String old_pin = read("Enter current PIN: ");
        String new_pin = read("Enter new PIN: ");
        String confirm = read("Confirm new PIN: ");
        if (new_pin.isEmpty() || !new_pin.equals(confirm)) {
            System.out.println("New PINs are empty or do not match!");
            return;
        }
        try {
            c1.setAutoCommit(false);
            if (check_pin(account_number, old_pin) == null) return;
            save_pin(account_number, new_pin);
            c1.commit();
            System.out.println("PIN changed successfully.");
        } finally {
            end_transaction();
        }
    }

    // returns true if the account was closed
    public boolean close_account(long account_number) throws SQLException {
        String pin = read("Enter Security PIN: ");
        try {
            c1.setAutoCommit(false);
            BigDecimal balance = check_pin(account_number, pin);
            if (balance == null) return false;
            if (balance.signum() != 0) {
                System.out.println("Balance must be zero to close. Current balance: Rs " + balance);
                return false;
            }
            if (!read("Type YES to close the account: ").equals("YES")) return false;

            try (PreparedStatement p1 = c1.prepareStatement("DELETE FROM accounts WHERE account_number = ?")) {
                p1.setLong(1, account_number);
                p1.executeUpdate();
            }
            c1.commit();
            System.out.println("Account closed.");
            return true;
        } finally {
            end_transaction();
        }
    }

    // ---------- helper methods ----------

    private String read(String message) {
        System.out.print(message);
        return sc.nextLine();
    }

    private BigDecimal read_amount() {
        try {
            BigDecimal amount = new BigDecimal(read("Enter amount: ").trim()).setScale(2);
            if (amount.signum() > 0) return amount;
        } catch (NumberFormatException | ArithmeticException e) {
            // message printed below
        }
        System.out.println("Invalid amount!");
        return null;
    }

    // locks the account row and returns the balance, or null if the PIN is wrong
    private BigDecimal check_pin(long account_number, String pin) throws SQLException {
        String query = "SELECT balance, security_pin FROM accounts WHERE account_number = ? FOR UPDATE";
        try (PreparedStatement p1 = c1.prepareStatement(query)) {
            p1.setLong(1, account_number);
            try (ResultSet r1 = p1.executeQuery()) {
                if (r1.next()) {
                    String stored = r1.getString("security_pin");
                    if (Security.matches(pin, stored)) {
                        if (!Security.isHashed(stored)) save_pin(account_number, pin);
                        return r1.getBigDecimal("balance");
                    }
                }
            }
        }
        System.out.println("Invalid Security PIN!");
        return null;
    }

    private void save_pin(long account_number, String pin) throws SQLException {
        try (PreparedStatement p1 = c1.prepareStatement(
                "UPDATE accounts SET security_pin = ? WHERE account_number = ?")) {
            p1.setString(1, Security.hash(pin));
            p1.setLong(2, account_number);
            p1.executeUpdate();
        }
    }

    private boolean can_withdraw(long account_number, BigDecimal amount, BigDecimal balance)
            throws SQLException {
        if (amount.compareTo(balance) > 0) {
            System.out.println("Insufficient balance!");
            return false;
        }
        String query = "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE account_number = ? "
                + "AND type IN ('DEBIT', 'TRANSFER_OUT') AND created_at >= CURDATE()";
        try (PreparedStatement p1 = c1.prepareStatement(query)) {
            p1.setLong(1, account_number);
            try (ResultSet r1 = p1.executeQuery()) {
                r1.next();
                BigDecimal used = r1.getBigDecimal(1);
                if (used.add(amount).compareTo(DAILY_LIMIT) > 0) {
                    System.out.println("Daily limit is Rs " + DAILY_LIMIT + ". Already used: Rs " + used);
                    return false;
                }
            }
        }
        return true;
    }

    private int change_balance(long account_number, BigDecimal change) throws SQLException {
        try (PreparedStatement p1 = c1.prepareStatement(
                "UPDATE accounts SET balance = balance + ? WHERE account_number = ?")) {
            p1.setBigDecimal(1, change);
            p1.setLong(2, account_number);
            return p1.executeUpdate();
        }
    }

    private void record(long account_number, String type, BigDecimal amount) throws SQLException {
        try (PreparedStatement p1 = c1.prepareStatement(
                "INSERT INTO transactions(account_number, type, amount) VALUES(?,?,?)")) {
            p1.setLong(1, account_number);
            p1.setString(2, type);
            p1.setBigDecimal(3, amount);
            p1.executeUpdate();
        }
    }

    private void end_transaction() throws SQLException {
        c1.rollback(); // does nothing after a commit
        c1.setAutoCommit(true);
    }
}
