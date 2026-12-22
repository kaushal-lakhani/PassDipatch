package com.example.PassDispatch.PassDispatch.security;

import java.security.Principal;

/**
 * Authenticated principal representing a bank caller authenticated via API key.
 */
public record BankPrincipal(Long bankId, String bankCode) implements Principal {

    @Override
    public String getName() {
        return bankCode;
    }
}
