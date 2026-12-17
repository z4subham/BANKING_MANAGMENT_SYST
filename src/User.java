import java.sql.*;
import java.util.Scanner;

public class User {

    private Connection c1;
    private Scanner sc;

    public User(Connection c1, Scanner sc) {
        this.c1 = c1;
        this.sc = sc;
    }

    public void register() throws SQLException {
        System.out.print("Enter full name: ");
        String full_name = sc.nextLine().trim();
        System.out.print("Email: ");
        String email = sc.nextLine().trim();
        System.out.print("Password: ");
        String password = sc.nextLine();

        if (full_name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            System.out.println("All fields are required!");
            return;
        }
        if (user_exist(email)) {
            System.out.println("User already exists for this email address!");
            return;
        }

        String query = "INSERT INTO users(full_name, email, password) VALUES(?,?,?)";
        try (PreparedStatement p1 = c1.prepareStatement(query)) {
            p1.setString(1, full_name);
            p1.setString(2, email);
            p1.setString(3, Security.hash(password));
            p1.executeUpdate();
            System.out.println("Registered successfully.");
        }
    }

    // returns the email if login is correct, otherwise null
    public String login() throws SQLException {
        System.out.print("Email: ");
        String email = sc.nextLine().trim();
        System.out.print("Password: ");
        String password = sc.nextLine();

        String stored;
        try (PreparedStatement p1 = c1.prepareStatement("SELECT password FROM users WHERE email = ?")) {
            p1.setString(1, email);
            try (ResultSet r1 = p1.executeQuery()) {
                if (!r1.next()) return null;
                stored = r1.getString("password");
            }
        }

        if (!Security.matches(password, stored)) return null;

        // convert an old plain text password to a hash
        if (!Security.isHashed(stored)) {
            try (PreparedStatement p2 = c1.prepareStatement("UPDATE users SET password = ? WHERE email = ?")) {
                p2.setString(1, Security.hash(password));
                p2.setString(2, email);
                p2.executeUpdate();
            }
        }
        return email;
    }

    public boolean user_exist(String email) throws SQLException {
        try (PreparedStatement p1 = c1.prepareStatement("SELECT email FROM users WHERE email = ?")) {
            p1.setString(1, email);
            try (ResultSet r1 = p1.executeQuery()) {
                return r1.next();
            }
        }
    }
}
