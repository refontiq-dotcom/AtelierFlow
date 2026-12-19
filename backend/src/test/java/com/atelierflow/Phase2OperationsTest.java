package com.atelierflow;

import com.atelierflow.domain.PaymentMethod;
import com.atelierflow.domain.UiMode;
import com.atelierflow.dto.AuthDtos.AuthResponse;
import com.atelierflow.dto.AuthDtos.RegisterRequest;
import com.atelierflow.dto.OperationDtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase2OperationsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void customerMeasurementOrderAndBalanceCalculationFlow() throws Exception {
        RegisterRequest reg = new RegisterRequest(
                "Maison Bazin", "Abidjan", "Marcory", "Moussa Diallo", "+22505000010", null, "secret123", UiMode.SIMPLE
        );
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readValue(regRes.getResponse().getContentAsString(), AuthResponse.class).accessToken();

        // 1. Create Customer
        CustomerRequest custReq = new CustomerRequest(null, "Awa Traoré", "+22501020304", "Yopougon", "Préfère pagne wax", null);
        MvcResult custRes = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(custReq)))
                .andExpect(status().isCreated())
                .andReturn();
        CustomerResponse customer = objectMapper.readValue(custRes.getResponse().getContentAsString(), CustomerResponse.class);

        // 2. Create Measurement Profile + duplicate it
        MeasurementProfileRequest measReq = new MeasurementProfileRequest(
                null, "Robe", "Robe Cérémonie", LocalDate.now(), "Mesures prises le matin", null,
                List.of(
                        new MeasurementItemDto("Tour de poitrine", new BigDecimal("96.5"), "cm"),
                        new MeasurementItemDto("Tour de taille", new BigDecimal("78.0"), "cm")
                )
        );
        MvcResult measRes = mockMvc.perform(post("/api/v1/customers/" + customer.id() + "/measurements")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(measReq)))
                .andExpect(status().isCreated())
                .andReturn();
        MeasurementProfileResponse profile = objectMapper.readValue(measRes.getResponse().getContentAsString(), MeasurementProfileResponse.class);

        mockMvc.perform(post("/api/v1/measurements/" + profile.id() + "/duplicate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.measurements.length()").value(2));

        // 3. Create Order with 15,000 FCFA initial deposit on 40,000 FCFA total
        CreateOrderRequest orderReq = new CreateOrderRequest(
                null, customer.id(), 40000L, 15000L, PaymentMethod.MOBILE_MONEY,
                LocalDate.now().plusDays(7), "Livrer samedi matin", null, null,
                List.of(new OrderItemRequest(null, profile.id(), "Robe Wax", 1, 40000L, null))
        );
        MvcResult orderRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPaid").value(15000))
                .andExpect(jsonPath("$.remainingBalance").value(25000))
                .andReturn();
        OrderResponse order = objectMapper.readValue(orderRes.getResponse().getContentAsString(), OrderResponse.class);

        // 4. Add complementary payment of 10,000 FCFA -> remaining balance becomes 15,000 FCFA
        PaymentRequest payReq = new PaymentRequest(null, 10000L, PaymentMethod.CASH, null, "Complément");
        mockMvc.perform(post("/api/v1/orders/" + order.id() + "/payments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/orders/" + order.id())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPaid").value(25000))
                .andExpect(jsonPath("$.remainingBalance").value(15000));
    }
}
