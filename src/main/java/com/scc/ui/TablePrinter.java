package com.scc.ui;

import com.scc.model.Customer;
import com.scc.model.Payment;
import com.scc.model.SaleBalance;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TablePrinter {
    private TablePrinter() {}

    private static String border(int[] w) {
        StringBuilder sb = new StringBuilder("+");
        for (int x : w) sb.append("-".repeat(x + 2)).append("+");
        return sb.toString();
    }

    private static String rowFormat(int[] w) {
        StringBuilder sb = new StringBuilder("|");
        for (int x : w) sb.append(" %-").append(x).append("s |");
        return sb.append("%n").toString();
    }

    private static String fit(Object o, int max) {
        String s = (o == null) ? "" : String.valueOf(o);
        s = s.replace('\n', ' ').replace('\r', ' ');
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 3)) + "...";
    }

    private static String peso(double v) {
        return String.format(Locale.US, "₱%.2f", v);
    }

    private static void printTable(int[] w, String[] headers, List<String[]> rows, String emptyMsg) {
        String border = border(w);
        String format = rowFormat(w);
        int inner = 0;
        for (int x : w) inner += x;
        inner += 3 * (w.length - 1);

        System.out.println("\n" + border);
        Object[] h = new Object[headers.length];
        for (int i = 0; i < headers.length; i++) h[i] = fit(headers[i], w[i]);
        System.out.printf(format, h);
        System.out.println(border);

        if (rows.isEmpty()) {
            System.out.printf("| %-" + inner + "s |%n", fit(emptyMsg, inner));
        } else {
            for (String[] row : rows) {
                Object[] cells = new Object[row.length];
                for (int i = 0; i < row.length; i++) cells[i] = fit(row[i], w[i]);
                System.out.printf(format, cells);
            }
        }
        System.out.println(border);
    }

    public static void printCustomers(List<Customer> customers) {
        int[] w = {11, 30, 15, 30, 12};
        List<String[]> rows = new ArrayList<>();
        for (Customer c : customers) {
            rows.add(new String[]{String.valueOf(c.customerId()), c.fullName(), c.contactNo(),
                    c.address(), peso(c.creditLimit())});
        }
        printTable(w, new String[]{"CUSTOMER ID", "FULL NAME", "CONTACT NO", "ADDRESS", "CREDIT LIMIT"},
                rows, "No customer records found.");
    }

    public static void printSaleBalances(List<SaleBalance> sales) {
        int[] w = {7, 19, 30, 12, 12, 12, 8};
        List<String[]> rows = new ArrayList<>();
        for (SaleBalance sb : sales) {
            rows.add(new String[]{String.valueOf(sb.sale().saleId()), sb.sale().saleDate(),
                    sb.sale().description(), peso(sb.sale().amount()), peso(sb.paid()),
                    peso(sb.balance()), sb.sale().status()});
        }
        printTable(w, new String[]{"SALE ID", "SALE DATE", "DESCRIPTION", "AMOUNT", "PAID", "BALANCE", "STATUS"},
                rows, "No credit sales found.");
    }

    public static void printPayments(List<Payment> payments) {
        int[] w = {10, 7, 12, 19, 11};
        List<String[]> rows = new ArrayList<>();
        for (Payment p : payments) {
            rows.add(new String[]{String.valueOf(p.paymentId()), String.valueOf(p.saleId()),
                    peso(p.amount()), p.paymentDate(), String.valueOf(p.userId())});
        }
        printTable(w, new String[]{"PAYMENT ID", "SALE ID", "AMOUNT", "DATE", "RECEIVED BY"},
                rows, "No payments found.");
    }
}