package com.scc.ui;

import com.scc.dao.CreditSaleDao;
import com.scc.dao.CustomerDao;
import com.scc.dao.PaymentDao;
import com.scc.model.Customer;
import com.scc.model.SaleBalance;
import com.scc.model.User;

import java.util.List;
import java.util.Scanner;

public class CashierMenu {
    private final Scanner scanner;
    private final CustomerDao customerDao = new CustomerDao();
    private final CreditSaleDao creditSaleDao = new CreditSaleDao();
    private final PaymentDao paymentDao = new PaymentDao();

    public CashierMenu(Scanner scanner) {
        this.scanner = scanner;
    }

    public void start(User user) {
        while (true) {
            System.out.println("\n=== CASHIER MENU (" + user.username() + ") ===");
            System.out.println("1. Record Credit Sale");
            System.out.println("2. Record Payment");
            System.out.println("3. View Customer Account");
            System.out.println("4. Logout");
            System.out.print("Choose option: ");

            int choice = readInt();
            switch (choice) {
                case 1 -> recordCreditSale(user);
                case 2 -> recordPayment(user);
                case 3 -> viewCustomerAccount();
                case 4 -> {
                    System.out.println("Logging out...");
                    return;
                }
                default -> System.out.println("Invalid choice. Please enter 1-4.");
            }
        }
    }

    // ================= Record Credit Sale =================

    private void recordCreditSale(User user) {
        try {
            Customer customer = pickCustomer("Enter Customer ID for this credit sale (0 to cancel): ");
            if (customer == null) return;

            double outstanding = paymentDao.getOutstandingBalance(customer.customerId());
            double available = PaymentDao.round2(customer.creditLimit() - outstanding);

            System.out.printf("%nCustomer: %s%n", customer.fullName());
            System.out.printf("Credit Limit: ₱%.2f | Outstanding: ₱%.2f | Available Credit: ₱%.2f%n",
                    customer.creditLimit(), outstanding, Math.max(0, available));

            if (available <= 0) {
                System.out.println("Error: This customer has no available credit. Sale not allowed.");
                return;
            }

            System.out.print("Enter Item / Purchase Description: ");
            String description = scanner.nextLine().trim();
            if (description.isEmpty()) {
                description = "General Store Credit";
            }

            double amount = readAmount("Enter Credit Amount in ₱ (0 to cancel): ");
            if (amount == 0) {
                System.out.println("Transaction cancelled.");
                return;
            }
            if (amount > available + 0.005) {
                System.out.printf("Error: Amount exceeds available credit of ₱%.2f. Sale not recorded.%n", available);
                return;
            }

            creditSaleDao.addCreditSale(customer.customerId(), user.userId(), amount, description);
            System.out.printf("-> Success! Credit sale of ₱%.2f recorded for %s.%n", amount, customer.fullName());
        } catch (Exception e) {
            System.out.println("Error recording credit sale: " + e.getMessage());
        }
    }

    // ================= Record Payment =================

    private void recordPayment(User user) {
        try {
            Customer customer = pickCustomer("Enter Customer ID making the payment (0 to cancel): ");
            if (customer == null) return;

            List<SaleBalance> unpaid = creditSaleDao.getSalesWithBalanceByCustomer(customer.customerId(), true);
            if (unpaid.isEmpty()) {
                System.out.println(customer.fullName() + " has no unpaid credit sales.");
                return;
            }

            System.out.println("\nUnpaid sales for " + customer.fullName() + ":");
            TablePrinter.printSaleBalances(unpaid);

            SaleBalance selected = null;
            while (selected == null) {
                System.out.print("Enter Sale ID to pay (0 to cancel): ");
                int saleId = readInt();
                if (saleId == 0) {
                    System.out.println("Payment cancelled.");
                    return;
                }
                for (SaleBalance sb : unpaid) {
                    if (sb.sale().saleId() == saleId) {
                        selected = sb;
                        break;
                    }
                }
                if (selected == null) {
                    System.out.println("Error: Sale ID " + saleId + " is not in the unpaid list. Try again.");
                }
            }

            double balance = selected.balance();
            System.out.printf("Remaining balance for Sale #%d: ₱%.2f%n", selected.sale().saleId(), balance);

            double amount;
            while (true) {
                amount = readAmount("Enter Payment Amount in ₱ (0 to cancel): ");
                if (amount == 0) {
                    System.out.println("Payment cancelled.");
                    return;
                }
                if (amount > balance + 0.005) {
                    System.out.printf("Error: Payment cannot exceed the balance of ₱%.2f.%n", balance);
                    continue;
                }
                break;
            }

            paymentDao.addPayment(selected.sale().saleId(), user.userId(), amount);
            double remaining = PaymentDao.round2(balance - amount);
            System.out.printf("-> Success! Payment of ₱%.2f recorded. Remaining on Sale #%d: ₱%.2f%s%n",
                    amount, selected.sale().saleId(), Math.max(0, remaining),
                    remaining <= 0 ? " (FULLY PAID)" : "");
        } catch (Exception e) {
            System.out.println("Error recording payment: " + e.getMessage());
        }
    }

    // ================= View Customer Account =================

    private void viewCustomerAccount() {
        try {
            Customer customer = pickCustomer("Enter Customer ID to view (0 to cancel): ");
            if (customer == null) return;

            int id = customer.customerId();
            double totalCredit = paymentDao.getTotalCredit(id);
            double totalPaid = paymentDao.getTotalPaid(id);
            double outstanding = PaymentDao.round2(totalCredit - totalPaid);
            double available = PaymentDao.round2(customer.creditLimit() - outstanding);

            System.out.println("\n=== ACCOUNT: " + customer.fullName() + " (ID " + id + ") ===");
            System.out.printf("Credit Limit     : ₱%.2f%n", customer.creditLimit());
            System.out.printf("Total Credit     : ₱%.2f%n", totalCredit);
            System.out.printf("Total Paid       : ₱%.2f%n", totalPaid);
            System.out.printf("Outstanding      : ₱%.2f%n", outstanding);
            System.out.printf("Available Credit : ₱%.2f%n", Math.max(0, available));

            System.out.println("\nCredit Sales:");
            TablePrinter.printSaleBalances(creditSaleDao.getSalesWithBalanceByCustomer(id, false));
            System.out.println("\nPayments:");
            TablePrinter.printPayments(paymentDao.getPaymentsByCustomerId(id));
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ================= Helpers =================

    /** Shows all customers and asks for an ID. Returns null if cancelled / not found / none exist. */
    private Customer pickCustomer(String prompt) throws Exception {
        List<Customer> customers = customerDao.getAllCustomers();
        if (customers.isEmpty()) {
            System.out.println("No customers found. Ask the Admin to add a customer first.");
            return null;
        }
        TablePrinter.printCustomers(customers);

        System.out.print(prompt);
        int id = readInt();
        if (id == 0) {
            System.out.println("Cancelled.");
            return null;
        }
        Customer c = customerDao.getCustomerById(id);
        if (c == null) {
            System.out.println("Error: Customer ID not found.");
        }
        return c;
    }

    private int readInt() {
        while (true) {
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.print("Invalid number. Please enter again: ");
            }
        }
    }

    /** Returns a positive amount rounded to 2 decimals, or 0 if the user cancels. */
    private double readAmount(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                double v = Double.parseDouble(scanner.nextLine().trim());
                if (Double.isNaN(v) || Double.isInfinite(v) || v < 0 || v > 1_000_000_000) {
                    System.out.println("Invalid amount. Enter a positive number (e.g. 150.00).");
                    continue;
                }
                if (v == 0) return 0;
                double r = PaymentDao.round2(v);
                if (r <= 0) {
                    System.out.println("Amount is too small. Minimum is ₱0.01.");
                    continue;
                }
                return r;
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount. Enter a numeric value (e.g. 150.00).");
            }
        }
    }
}