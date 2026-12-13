package com.scc.model;

public record SaleBalance(CreditSale sale, double paid) {
    public double balance() {
        return Math.round((sale.amount() - paid) * 100.0) / 100.0;
    }
}