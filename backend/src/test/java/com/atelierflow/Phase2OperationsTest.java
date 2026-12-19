package com.atelierflow;

import com.atelierflow.domain.PaymentMethod;
import com.atelierflow.domain.UiMode;
import com.atelierflow.dto.AuthDtos.AuthResponse;
import com.atelierflow.dto.AuthDtos.RegisterRequest;
import com.atelierflow.dto.OperationDtos.*;
import com.atelierflow.dto.AtelierDtos.AppointmentRequest;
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
    @Test
    void linkedMeasurementsAndAppointmentsMustBelongToTheirCustomer() throws Exception {
        RegisterRequest reg = new RegisterRequest(
                "Atelier Associations", "Abidjan", "Cocody", "Awa Associations",
                "+22505000019", null, "secret123", UiMode.SIMPLE
        );
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readValue(regRes.getResponse().getContentAsString(), AuthResponse.class).accessToken();

        CustomerRequest customerARequest = new CustomerRequest(null, "Cliente A", "+22501000019", "Cocody", null, null);
        MvcResult customerAResult = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerARequest)))
                .andExpect(status().isCreated()).andReturn();
        CustomerResponse customerA = objectMapper.readValue(customerAResult.getResponse().getContentAsString(), CustomerResponse.class);

        CustomerRequest customerBRequest = new CustomerRequest(null, "Cliente B", "+22501000020", "Yopougon", null, null);
        MvcResult customerBResult = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerBRequest)))
                .andExpect(status().isCreated()).andReturn();
        CustomerResponse customerB = objectMapper.readValue(customerBResult.getResponse().getContentAsString(), CustomerResponse.class);

        MeasurementProfileRequest profileRequest = new MeasurementProfileRequest(
                null, "ROBE", "Profil privé cliente A", LocalDate.now(), null, null,
                List.of(new MeasurementItemDto("Tour de taille", new BigDecimal("80"), "cm"))
        );
        MvcResult profileResult = mockMvc.perform(post("/api/v1/customers/" + customerA.id() + "/measurements")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(profileRequest)))
                .andExpect(status().isCreated()).andReturn();
        MeasurementProfileResponse profileA = objectMapper.readValue(profileResult.getResponse().getContentAsString(), MeasurementProfileResponse.class);

        CreateOrderRequest mismatchedOrder = new CreateOrderRequest(
                null, customerB.id(), 25000L, null, null, null, null, null, null,
                List.of(new OrderItemRequest(null, profileA.id(), "Robe", 1, 25000L, null))
        );
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mismatchedOrder)))
                .andExpect(status().isBadRequest());

        CreateOrderRequest customerAOrder = new CreateOrderRequest(
                null, customerA.id(), 25000L, null, null, null, null, null, null, List.of()
        );
        MvcResult orderResult = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerAOrder)))
                .andExpect(status().isCreated()).andReturn();
        OrderResponse orderA = objectMapper.readValue(orderResult.getResponse().getContentAsString(), OrderResponse.class);

        AppointmentRequest mismatchedAppointment = new AppointmentRequest(
                customerB.id(), orderA.id(), "Essayage cliente B", java.time.Instant.now().plusSeconds(3600), null
        );
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mismatchedAppointment)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void paymentsCannotExceedAgreedOrderPrice() throws Exception {
        RegisterRequest reg = new RegisterRequest(
                "Atelier Paiements", "Abidjan", "Cocody", "Awa Paiements",
                "+22505000029", null, "secret123", UiMode.SIMPLE
        );
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated()).andReturn();
        String token = objectMapper.readValue(regRes.getResponse().getContentAsString(), AuthResponse.class).accessToken();

        CustomerRequest customerRequest = new CustomerRequest(null, "Cliente Paiement", "+22501000029", "Cocody", null, null);
        MvcResult customerRes = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerRequest)))
                .andExpect(status().isCreated()).andReturn();
        CustomerResponse customer = objectMapper.readValue(customerRes.getResponse().getContentAsString(), CustomerResponse.class);

        CreateOrderRequest excessiveDeposit = new CreateOrderRequest(
                null, customer.id(), 10000L, 12000L, PaymentMethod.CASH,
                null, null, null, null, List.of()
        );
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(excessiveDeposit)))
                .andExpect(status().isBadRequest());

        CreateOrderRequest orderRequest = new CreateOrderRequest(
                null, customer.id(), 10000L, 5000L, PaymentMethod.CASH,
                null, null, null, null, List.of()
        );
        MvcResult orderRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isCreated()).andReturn();
        OrderResponse order = objectMapper.readValue(orderRes.getResponse().getContentAsString(), OrderResponse.class);

        PaymentRequest excessivePayment = new PaymentRequest(null, 5001L, PaymentMethod.CASH, null, null);
        mockMvc.perform(post("/api/v1/orders/" + order.id() + "/payments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(excessivePayment)))
                .andExpect(status().isBadRequest());
    }

}
