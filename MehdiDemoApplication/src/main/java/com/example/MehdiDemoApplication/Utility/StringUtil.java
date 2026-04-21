package com.example.MehdiDemoApplication.Utility;

import java.util.UUID;

public class StringUtil {
    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
    public static String createUUID(){
        return UUID.randomUUID().toString().replace("-", "");
    }
}
