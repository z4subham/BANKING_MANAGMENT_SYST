Banking Management System

A console-based banking application built with Java, JDBC and MySQL.

Features
User registration and login
Open and close a bank account
Credit, debit and transfer money using database transactions
Check balance and view the last 10 transactions
Change security PIN
Passwords and PINs stored as salted PBKDF2 hashes
Daily limit of Rs 25,000 on debits and transfers combined
Tech Stack

Java, JDBC, MySQL 8.0, IntelliJ IDEA

Project Structure
File	Purpose
BankingApp.java	Entry point and menus
User.java	Registration and login
Accounts.java	Account creation and lookup
AccountManager.java	Money operations, statement, PIN change, account closing
Security.java	Password and PIN hashing
Setup
1. Create the database
sql
CREATE DATABASE banking_system;
USE banking_system;

CREATE TABLE users (
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) PRIMARY KEY,
    password VARCHAR(100) NOT NULL
);

CREATE TABLE accounts (
    account_number BIGINT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    balance DECIMAL(12,2) NOT NULL,
    security_pin VARCHAR(100) NOT NULL
);

CREATE TABLE transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_number BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX (account_number, created_at)
);
2. Configure the project
Clone the repository and open it in IntelliJ IDEA.
Add the MySQL Connector/J JAR to the project libraries.
In the run configuration for BankingApp, add the environment variable DB_PASSWORD with your MySQL password.

The application connects to 127.0.0.1:3306 as root. Change this in BankingApp.java if your setup differs.

3. Run

Run BankingApp.java.
