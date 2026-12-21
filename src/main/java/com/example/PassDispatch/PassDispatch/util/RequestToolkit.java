package com.example.PassDispatch.PassDispatch.util;

import jakarta.servlet.http.HttpServletRequest;

public class RequestToolkit {
    public static String getRefId(HttpServletRequest req) {
        return (String) req.getAttribute("requestId");
    }
}
