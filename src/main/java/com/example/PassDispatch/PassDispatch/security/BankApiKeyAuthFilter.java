package com.example.PassDispatch.PassDispatch.security;

import com.example.PassDispatch.PassDispatch.entity.Bank;
import com.example.PassDispatch.PassDispatch.repository.BankRepository;
import com.example.PassDispatch.PassDispatch.util.ApiKeyGenerator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Authenticates requests carrying an {@code X-API-Key} header as {@code ROLE_BANK_API}.
 * Rejects requests that supply both {@code Authorization: Bearer} and {@code X-API-Key}.
 * Intentionally not a Spring {@code @Component} so it is only registered inside {@link SecurityConfig}.
 */
public class BankApiKeyAuthFilter extends OncePerRequestFilter {

    public static final String API_KEY_HEADER = "X-API-Key";

    private final BankRepository bankRepository;
    private final ApiKeyGenerator apiKeyGenerator;
    private final AuthenticationEntryPoint authenticationEntryPoint;

    public BankApiKeyAuthFilter(
            BankRepository bankRepository,
            ApiKeyGenerator apiKeyGenerator,
            AuthenticationEntryPoint authenticationEntryPoint
    ) {
        this.bankRepository = bankRepository;
        this.apiKeyGenerator = apiKeyGenerator;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String apiKeyHeader = request.getHeader(API_KEY_HEADER);
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        boolean hasApiKey = apiKeyHeader != null;
        boolean hasBearer = authHeader != null && authHeader.regionMatches(true, 0, "Bearer ", 0, 7);

        if (hasApiKey && hasBearer) {
            failAuthentication(
                    request,
                    response,
                    "Ambiguous authentication: provide either Bearer token or X-API-Key, not both"
            );
            return;
        }

        if (!hasApiKey) {
            filterChain.doFilter(request, response);
            return;
        }

        String trimmedKey = apiKeyHeader.trim();
        int sep = trimmedKey.indexOf('_');
        if (trimmedKey.isEmpty() || sep <= 0 || sep >= trimmedKey.length() - 1) {
            failAuthentication(request, response, "Invalid API key format");
            return;
        }

        String bankCode = trimmedKey.substring(0, sep).toUpperCase(Locale.ROOT);
        Optional<Bank> bankOpt = bankRepository.findByBankCode(bankCode);

        if (bankOpt.isEmpty()
                || !bankOpt.get().isActive()
                || !apiKeyGenerator.matches(trimmedKey, bankOpt.get().getApiKeyHash())) {
            failAuthentication(request, response, "Invalid or revoked bank API key");
            return;
        }

        Bank bank = bankOpt.get();
        BankPrincipal principal = new BankPrincipal(bank.getBankId(), bank.getBankCode());
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_BANK_API"))
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        filterChain.doFilter(request, response);
    }

    private void failAuthentication(
            HttpServletRequest request,
            HttpServletResponse response,
            String message
    ) throws IOException, ServletException {
        SecurityContextHolder.clearContext();
        authenticationEntryPoint.commence(request, response, new BadCredentialsException(message));
    }
}
