package com.example.PassDispatch.PassDispatch.security;

import com.example.PassDispatch.PassDispatch.dto.order.response.GetDispatchOrderDTO;
import com.example.PassDispatch.PassDispatch.entity.Bank;
import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import com.example.PassDispatch.PassDispatch.entity.States;
import com.example.PassDispatch.PassDispatch.repository.BankRepository;
import com.example.PassDispatch.PassDispatch.service.DispatchOrderService;
import com.example.PassDispatch.PassDispatch.util.ApiKeyGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApiKeyGenerator apiKeyGenerator;

    @MockitoBean
    private BankRepository bankRepository;

    @MockitoBean
    private DispatchOrderService dispatchOrderService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private String hdfcApiKey;

    @BeforeEach
    void setUp() {
        hdfcApiKey = apiKeyGenerator.generateRawKey("HDFC");
        Bank hdfc = new Bank();
        hdfc.setBankId(1L);
        hdfc.setBankCode("HDFC");
        hdfc.setBankName("HDFC Bank");
        hdfc.setActive(true);
        hdfc.setApiKeyHash(apiKeyGenerator.hashKey(hdfcApiKey));

        when(bankRepository.findByBankCode("HDFC")).thenReturn(Optional.of(hdfc));

        when(jwtDecoder.decode("admin-token")).thenReturn(buildJwt("admin-user", List.of("admin")));
        when(jwtDecoder.decode("viewer-token")).thenReturn(buildJwt("viewer-user", List.of("viewer")));
        when(jwtDecoder.decode("bad-token")).thenThrow(new BadJwtException("Invalid token"));
    }

    @Test
    void unauthenticatedRequestReturns401WithRefId() throws Exception {
        mockMvc.perform(get("/dispatch-order/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("requestId"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"))
                .andExpect(jsonPath("$.refId").isNotEmpty());
    }

    @Test
    void dualCredentialsAreRejectedWith401() throws Exception {
        mockMvc.perform(post("/dispatch-order")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .header(BankApiKeyAuthFilter.API_KEY_HEADER, hdfcApiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validOrderJson(1L)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Ambiguous authentication: provide either Bearer token or X-API-Key, not both"))
                .andExpect(jsonPath("$.refId").isNotEmpty());
    }

    @Test
    void bankApiKeyCanCreateOrderForOwnBank() throws Exception {
        when(dispatchOrderService.createAndDispatchOrder(any())).thenReturn(sampleOrderDto(1L));

        mockMvc.perform(post("/dispatch-order")
                        .header(BankApiKeyAuthFilter.API_KEY_HEADER, hdfcApiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validOrderJson(1L)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(201));
    }

    @Test
    void bankApiKeyCannotCreateOrderForDifferentBank() throws Exception {
        mockMvc.perform(post("/dispatch-order")
                        .header(BankApiKeyAuthFilter.API_KEY_HEADER, hdfcApiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validOrderJson(2L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Access denied: cannot create order for another bank"));
    }

    @Test
    void bankApiKeyCannotAccessAdminOrListEndpoints() throws Exception {
        mockMvc.perform(get("/dispatch-order")
                        .header(BankApiKeyAuthFilter.API_KEY_HEADER, hdfcApiKey))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/bank")
                        .header(BankApiKeyAuthFilter.API_KEY_HEADER, hdfcApiKey))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/dispatch-order/1/cancel")
                        .header(BankApiKeyAuthFilter.API_KEY_HEADER, hdfcApiKey))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void adminJwtCannotCallBankApiEndpoints() throws Exception {
        mockMvc.perform(post("/dispatch-order")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validOrderJson(1L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/dispatch-order/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void adminJwtCanCallAdminEndpoints() throws Exception {
        mockMvc.perform(get("/dispatch-order")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/dispatch-order/1/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk());
    }

    @Test
    void viewerJwtCannotCreateOrder() throws Exception {
        mockMvc.perform(post("/dispatch-order")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer viewer-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validOrderJson(1L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void invalidBearerTokenReturns401WithSafeMessage() throws Exception {
        mockMvc.perform(get("/dispatch-order")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer bad-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid or expired bearer token"))
                .andExpect(jsonPath("$.refId").isNotEmpty());
    }

    private Jwt buildJwt(String username, List<String> roles) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject(username)
                .claim("preferred_username", username)
                .claim("realm_access", Map.of("roles", roles))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }

    private String validOrderJson(Long bankId) {
        return """
                {
                  "bankOrderRef": "ORD-1001",
                  "bankId": %d,
                  "productId": 1,
                  "customerType": "RETAIL",
                  "destinationState": "MAHARASHTRA",
                  "recipientName": "Jane Doe",
                  "recipientPhone": "9876543210",
                  "deliveryAddress": "123 MG Road, Mumbai",
                  "pincode": "400001"
                }
                """.formatted(bankId);
    }

    private GetDispatchOrderDTO sampleOrderDto(Long bankId) {
        return new GetDispatchOrderDTO(
                10L, "ORD-1001", bankId, "HDFC", 1L, "PRD-1",
                1L, "DHL", null, States.MAHARASHTRA, CustomerType.RETAIL,
                "Jane Doe", "9876543210", "123 MG Road", "400001",
                OrderStatus.DISPATCHED, "TRK-1",
                null, 0, null, null, null, null
        );
    }
}
