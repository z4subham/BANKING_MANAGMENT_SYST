import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Scanner;

public class BankingApp {

    private static final String url =
            "jdbc:mysql://127.0.0.1:3306/banking_system";
    private static final String username = "root";
    private static final String password = System.getenv("DB_PASSWORD");

    public static void main(String[] args) {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.out.println(e.getMessage());
            return;
        }

        try (Connection c1 = DriverManager.getConnection(url, username, password);
             Scanner sc = new Scanner(System.in)) {

            User u1 = new User(c1, sc);
            Accounts a1 = new Accounts(c1, sc);
            AccountManager am1 = new AccountManager(c1, sc);

            while (true) {
                System.out.println("\n*** WELCOME TO BANKING SYSTEM ***");
                System.out.println("1. Register\n2. Login\n3. Exit");
                System.out.print("Enter your choice: ");

                switch (sc.nextLine().trim()) {
                    case "1":
                        u1.register();
                        break;

                    case "2":
                        String email = u1.login();
                        if (email == null) {
                            System.out.println("Incorrect Email or Password!");
                            break;
                        }
                        System.out.println("\nUser Logged In!");

                        if (!a1.account_exists(email)) {
                            System.out.println("\n1. Open a new Bank Account\n2. Exit");
                            System.out.print("Enter your choice: ");
                            if (!sc.nextLine().trim().equals("1")) break;

                            long created = a1.open_account(email);
                            if (created == 0) break;
                            System.out.println("Account created. Your Account Number is: " + created);
                        }
                        banking_menu(sc, am1, a1.get_account_number(email));
                        break;

                    case "3":
                        System.out.println("THANK YOU FOR USING BANKING SYSTEM!!!");
                        return;

                    default:
                        System.out.println("Enter Valid Choice!");
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private static void banking_menu(Scanner sc, AccountManager am1, long account_number)
            throws SQLException {
        while (true) {
            System.out.println("\n*** BANKING MENU ***");
            System.out.println("1. Debit Money\n2. Credit Money\n3. Transfer Money\n4. Check Balance");
            System.out.println("5. Mini Statement\n6. Change PIN\n7. Close Account\n8. Log Out");
            System.out.print("Enter your choice: ");

            switch (sc.nextLine().trim()) {
                case "1": am1.debit_money(account_number); break;
                case "2": am1.credit_money(account_number); break;
                case "3": am1.transfer_money(account_number); break;
                case "4": am1.getBalance(account_number); break;
                case "5": am1.mini_statement(account_number); break;
                case "6": am1.change_pin(account_number); break;
                case "7":
                    if (am1.close_account(account_number)) return;
                    break;
                case "8":
                    System.out.println("Logged out successfully.");
                    return;
                default:
                    System.out.println("Enter Valid Choice!");
            }
        }
    }
}
