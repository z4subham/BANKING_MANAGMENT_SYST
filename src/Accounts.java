import java.math.BigDecimal;
import java.sql.*;
import java.util.Scanner;

public class Accounts {

    private Connection c1;
    private Scanner sc;

    public Accounts(Connection c1, Scanner sc) {
        this.c1 = c1;
        this.sc = sc;
    }

    public boolean account_exists(String email) throws SQLException {
        try (PreparedStatement p1 = c1.prepareStatement("SELECT account_number FROM accounts WHERE email = ?")) {
            p1.setString(1, email);
            try (ResultSet r1 = p1.executeQuery()) {
                return r1.next();
            }
        }
    }

    public long get_account_number(String email) throws SQLException {
        try (PreparedStatement p1 = c1.prepareStatement("SELECT account_number FROM accounts WHERE email = ?")) {
            p1.setString(1, email);
            try (ResultSet r1 = p1.executeQuery()) {
                if (r1.next()) return r1.getLong("account_number");
            }
        }
        throw new SQLException("Account doesn't exist");
    }

    // also checks transactions, so a closed account's history is not reused
    private long generate_account_number() throws SQLException {
        String query = "SELECT MAX(n) FROM (SELECT MAX(account_number) AS n FROM accounts "
                + "UNION ALL SELECT MAX(account_number) FROM transactions) t";
        try (Statement s1 = c1.createStatement(); ResultSet r1 = s1.executeQuery(query)) {
            r1.next();
            long last = r1.getLong(1);
            return last == 0 ? 10000100 : last + 1;
        }
    }

    // returns the new account number, or 0 if the input was invalid
    public long open_account(String email) throws SQLException {
        System.out.print("Enter full name: ");
        String full_name = sc.nextLine().trim();
        System.out.print("Enter initial amount: ");
        BigDecimal balance;
        try {
            balance = new BigDecimal(sc.nextLine().trim()).setScale(2);
        } catch (NumberFormatException | ArithmeticException e) {
            System.out.println("Invalid amount!");
            return 0;
        }
        System.out.print("Set security PIN: ");
        String security_pin = sc.nextLine();

        if (full_name.isEmpty() || security_pin.isEmpty() || balance.signum() < 0) {
            System.out.println("Invalid details!");
            return 0;
        }

        try {
            c1.setAutoCommit(false);
            long account_number = generate_account_number();
            String query = "INSERT INTO accounts(account_number, full_name, email, balance, security_pin) VALUES(?,?,?,?,?)";
            try (PreparedStatement p1 = c1.prepareStatement(query)) {
                p1.setLong(1, account_number);
                p1.setString(2, full_name);
                p1.setString(3, email);
                p1.setBigDecimal(4, balance);
                p1.setString(5, Security.hash(security_pin));
                p1.executeUpdate();
            }
            if (balance.signum() > 0) {
                try (PreparedStatement p2 = c1.prepareStatement(
                        "INSERT INTO transactions(account_number, type, amount) VALUES(?, 'CREDIT', ?)")) {
                    p2.setLong(1, account_number);
                    p2.setBigDecimal(2, balance);
                    p2.executeUpdate();
                }
            }
            c1.commit();
            return account_number;
        } finally {
            c1.rollback(); // does nothing after a commit
            c1.setAutoCommit(true);
        }
    }
}
