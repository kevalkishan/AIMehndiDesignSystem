package com.example.MehdiDemoApplication.service;

import java.math.BigDecimal;

public interface RazorpayService {

    boolean isEnabled();

    String createOrderId(BigDecimal amountInr, String receipt);

    boolean verifyPaymentSignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature);
}
