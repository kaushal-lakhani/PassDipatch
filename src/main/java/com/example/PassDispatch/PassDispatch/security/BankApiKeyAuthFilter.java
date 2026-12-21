package com.example.PassDispatch.PassDispatch.security;

import com.example.PassDispatch.PassDispatch.dto.BaseExceptionResponseDTO;
import com.example.PassDispatch.PassDispatch.entity.Bank;
import com.example.PassDispatch.PassDispatch.repository.BankRepository;
import com.example.PassDispatch.PassDispatch.util.ApiKeyGenerator;
import com.example.PassDispatch.PassDispatch.util.RequestToolkit;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Component
public class BankApiKeyAuthFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-API-Key";

    private final BankRepository bankRepository;
    private final ApiKeyGenerator apiKeyGenerator;
    private final ObjectMapper objectMapper;

    public BankApiKeyAuthFilter(
            BankRepository bankRepository,
            ApiKeyGenerator apiKeyGenerator,
            ObjectMapper objectMapper
    ) {
        this.bankRepository = bankRepository;
        this.apiKeyGenerator = apiKeyGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String apiKey = request.getHeader(API_KEY_HEADER);

        if (apiKey != null && !apiKey.isBlank() && isBankApiEndpoint(request)) {
            String trimmedKey = apiKey.trim();
            int sep = trimmedKey.indexOf('_');
            if (sep <= 0) {
                writeUnauthorized(request, response, "Invalid API key format");
                return;
            }

            String bankCode = trimmedKey.substring(0, sep).toUpperCase();
            Optional<Bank> bankOpt = bankRepository.findByBankCode(bankCode);

            if (bankOpt.isEmpty() || !bankOpt.get().isActive()
                    || !apiKeyGenerator.matches(trimmedKey, bankOpt.get().getApiKeyHash())) {
                writeUnauthorized(request, response, "Invalid or revoked bank API key");
                return;
            }

            Bank bank = bankOpt.get();
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    bank.getBankCode(),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_BANK_API"))
            );
            SecurityContextHolder.getContext().setAuthentication(auth);
        }

        filterChain.doFilter(request, response);
    }

    private boolean isBankApiEndpoint(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        if (HttpMethod.POST.matches(method) && uri.equals("/dispatch-order")) {
            return true;
        }
        return HttpMethod.GET.matches(method) && uri.startsWith("/dispatch-order/");
    }

    private void writeUnauthorized(HttpServletRequest request, HttpServletResponse response, String message)
            throws IOException {
        BaseExceptionResponseDTO body = BaseExceptionResponseDTO.builder()
                .status(HttpStatus.UNAUTHORIZED.value())
                .message(message)
                .path(request.getRequestURI())
                .refId(RequestToolkit.getRefId(request))
                .build();

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
