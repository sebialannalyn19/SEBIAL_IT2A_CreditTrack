package com.scc.ui;

import com.scc.dao.CreditSaleDao;
import com.scc.dao.CustomerDao;
import com.scc.dao.PaymentDao;
import com.scc.model.Customer;
import com.scc.model.User;

import java.util.Scanner;

public class CustomerMenu {
    private final Scanner scanner;
    private final CustomerDao customerDao = new CustomerDao();
    private final CreditSaleDao creditSaleDao = new CreditSaleDao();
    private final PaymentDao paymentDao = new PaymentDao();

    public CustomerMenu(Scanner scanner) {
        this.scanner = scanner;
    }

    public void start(User user) {
        while (true) {
            System.out.println("\n=== CUSTOMER MENU (" + user.username() + ") ===");
            System.out.println("1. View Credit History");
            System.out.println("2. View Balance");
            System.out.println("3. View Payment History");
            System.out.println("4. Logout");
            System.out.print("Choose option: ");

            String input = scanner.nextLine().trim();
            switch (input) {
                case "1" -> viewCreditHistory(user);
                case "2" -> viewBalance(user);
                case "3" -> viewPaymentHistory(user);
                case "4" -> {
                    System.out.println("Logging out...");
                    return;
                }
                default -> System.out.println("Invalid choice. Please enter 1-4.");
            }
        }
    }

    private Customer findProfile(User user) {
        try {
            Customer c = customerDao.getCustomerByUserId(user.userId());
            if (c == null) {
                System.out.println("No customer profile is linked to your account yet. Please ask the Admin to link it.");
            }
            return c;
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
            return null;
        }
    }

    private void viewCreditHistory(User user) {
        Customer c = findProfile(user);
        if (c == null) return;
        try {
            System.out.println("\n=== CREDIT HISTORY: " + c.fullName() + " ===");
            TablePrinter.printSaleBalances(creditSaleDao.getSalesWithBalanceByCustomer(c.customerId(), false));
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void viewBalance(User user) {
        Customer c = findProfile(user);
        if (c == null) return;
        try {
            double totalCredit = paymentDao.getTotalCredit(c.customerId());
            double totalPaid = paymentDao.getTotalPaid(c.customerId());
            double outstanding = PaymentDao.round2(totalCredit - totalPaid);
            double available = PaymentDao.round2(c.creditLimit() - outstanding);

            System.out.println("\n=== MY BALANCE: " + c.fullName() + " ===");
            System.out.printf("Credit Limit     : ₱%.2f%n", c.creditLimit());
            System.out.printf("Total Credit     : ₱%.2f%n", totalCredit);
            System.out.printf("Total Paid       : ₱%.2f%n", totalPaid);
            System.out.printf("Outstanding      : ₱%.2f%n", outstanding);
            System.out.printf("Available Credit : ₱%.2f%n", Math.max(0, available));
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void viewPaymentHistory(User user) {
        Customer c = findProfile(user);
        if (c == null) return;
        try {
            System.out.println("\n=== PAYMENT HISTORY: " + c.fullName() + " ===");
            TablePrinter.printPayments(paymentDao.getPaymentsByCustomerId(c.customerId()));
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}