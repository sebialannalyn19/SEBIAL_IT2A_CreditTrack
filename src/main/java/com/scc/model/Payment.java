package com.scc.model;

public record Payment(int paymentId, int saleId, int customerId, int userId, double amount, String paymentDate) {}