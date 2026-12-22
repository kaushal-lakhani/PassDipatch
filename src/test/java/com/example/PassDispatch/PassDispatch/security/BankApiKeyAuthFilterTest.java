package com.example.PassDispatch.PassDispatch.security;

import com.example.PassDispatch.PassDispatch.entity.Bank;
import com.example.PassDispatch.PassDispatch.repository.BankRepository;
import com.example.PassDispatch.PassDispatch.util.ApiKeyGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BankApiKeyAuthFilterTest {

    @Mock
    private BankRepository bankRepository;

    private ApiKeyGenerator apiKeyGenerator;
    private BankApiKeyAuthFilter filter;

    @BeforeEach
    void setUp() {
        apiKeyGenerator = new ApiKeyGenerator();
        SecurityErrorResponder errorResponder = new SecurityErrorResponder(new ObjectMapper());
        filter = new BankApiKeyAuthFilter(bankRepository, apiKeyGenerator, errorResponder);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesValidApiKeyWithBankPrincipal() throws Exception {
        String rawKey = apiKeyGenerator.generateRawKey("HDFC");
        Bank bank = new Bank();
        bank.setBankId(7L);
        bank.setBankCode("HDFC");
        bank.setActive(true);
        bank.setApiKeyHash(apiKeyGenerator.hashKey(rawKey));

        when(bankRepository.findByBankCode("HDFC")).thenReturn(Optional.of(bank));

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/dispatch-order");
        request.addHeader(BankApiKeyAuthFilter.API_KEY_HEADER, rawKey);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertInstanceOf(BankPrincipal.class, auth.getPrincipal());
        BankPrincipal principal = (BankPrincipal) auth.getPrincipal();
        assertEquals(7L, principal.bankId());
        assertEquals("HDFC", principal.bankCode());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> "ROLE_BANK_API".equals(a.getAuthority())));
    }

    @Test
    void rejectsAmbiguousDualCredentials() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/dispatch-order");
        request.addHeader(BankApiKeyAuthFilter.API_KEY_HEADER, "HDFC_somekey");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer some.jwt.token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("Ambiguous authentication"));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void rejectsMalformedApiKey() throws Exception {
        for (String badKey : new String[]{"", "   ", "NOUNDERSCORE", "HDFC_", "_token"}) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/dispatch-order");
            request.addHeader(BankApiKeyAuthFilter.API_KEY_HEADER, badKey);
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, new MockFilterChain());

            assertEquals(401, response.getStatus());
            assertTrue(response.getContentAsString().contains("Invalid API key format"));
        }
    }

    @Test
    void rejectsInactiveBankApiKey() throws Exception {
        String rawKey = apiKeyGenerator.generateRawKey("ICICI");
        Bank bank = new Bank();
        bank.setBankId(2L);
        bank.setBankCode("ICICI");
        bank.setActive(false);
        bank.setApiKeyHash(apiKeyGenerator.hashKey(rawKey));

        when(bankRepository.findByBankCode("ICICI")).thenReturn(Optional.of(bank));

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/dispatch-order");
        request.addHeader(BankApiKeyAuthFilter.API_KEY_HEADER, rawKey);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("Invalid or revoked bank API key"));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void passesThroughWhenNoApiKeyHeaderPresent() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/bank");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(200, response.getStatus());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
