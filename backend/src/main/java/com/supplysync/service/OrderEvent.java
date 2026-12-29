package com.supplysync.service;

public record OrderEvent(Long orderId, String customer, String status, String total) {}
