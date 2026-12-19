package com.atelierflow;

import com.atelierflow.domain.RoleCode;
import com.atelierflow.domain.UiMode;
import com.atelierflow.dto.AuthDtos.AuthResponse;
import com.atelierflow.dto.AuthDtos.LoginRequest;
import com.atelierflow.dto.AuthDtos.RegisterRequest;
import com.atelierflow.dto.WorkshopDtos.CreateUserRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase1SecurityAndTenantIsolationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private AuthResponse registerWorkshop(String workshopName, String fullName, String phone) throws Exception {
        RegisterRequest req = new RegisterRequest(
                workshopName, "Abidjan", "Cocody", fullName, phone, null, "secret123", UiMode.SIMPLE
        );
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), AuthResponse.class);
    }

    @Test
    void anotherWorkshopCannotReuseExistingCustomerId() throws Exception {
        AuthResponse atelierA = registerWorkshop("Atelier Identifiant A", "Awa A", "+22507000101");
        AuthResponse atelierB = registerWorkshop("Atelier Identifiant B", "Awa B", "+22507000102");

        java.util.UUID customerId = java.util.UUID.randomUUID();
        var customerA = new com.atelierflow.dto.OperationDtos.CustomerRequest(
                customerId, "Client Atelier A", "+22501000101", "Cocody", null, null
        );

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + atelierA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerA)))
                .andExpect(status().isCreated());

        var attemptedReuse = new com.atelierflow.dto.OperationDtos.CustomerRequest(
                customerId, "Client injecté Atelier B", "+22501000102", "Yopougon", null, null
        );

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + atelierB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(attemptedReuse)))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/customers")
                        .header("Authorization", "Bearer " + atelierA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fullName").value("Client Atelier A"));

        mockMvc.perform(get("/api/v1/customers")
                        .header("Authorization", "Bearer " + atelierB.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }


    @Test
    void anotherWorkshopCannotReuseExistingClothingModelId() throws Exception {
        AuthResponse atelierA = registerWorkshop("Atelier Modèle A", "Awa Modèle A", "+22507000111");
        AuthResponse atelierB = registerWorkshop("Atelier Modèle B", "Awa Modèle B", "+22507000112");

        java.util.UUID modelId = java.util.UUID.randomUUID();
        var modelA = new com.atelierflow.dto.OperationDtos.ClothingModelRequest(
                modelId, "Robe atelier A", "ROBE", null, "Coton", null, 25000L, 4, null
        );

        mockMvc.perform(post("/api/v1/models")
                        .header("Authorization", "Bearer " + atelierA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(modelA)))
                .andExpect(status().isCreated());

        var attemptedReuse = new com.atelierflow.dto.OperationDtos.ClothingModelRequest(
                modelId, "Modèle injecté atelier B", "COSTUME", null, "Lin", null, 50000L, 8, null
        );

        mockMvc.perform(post("/api/v1/models")
                        .header("Authorization", "Bearer " + atelierB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(attemptedReuse)))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/models")
                        .header("Authorization", "Bearer " + atelierA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Robe atelier A"));

        mockMvc.perform(get("/api/v1/models")
                        .header("Authorization", "Bearer " + atelierB.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }


    @Test
    void anotherWorkshopCannotReuseExistingOrderId() throws Exception {
        AuthResponse atelierA = registerWorkshop("Atelier Commande A", "Awa Commande A", "+22507000121");
        AuthResponse atelierB = registerWorkshop("Atelier Commande B", "Awa Commande B", "+22507000122");

        var customerRequestA = new com.atelierflow.dto.OperationDtos.CustomerRequest(
                null, "Cliente A", "+22501000121", "Cocody", null, null
        );
        MvcResult customerResultA = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + atelierA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerRequestA)))
                .andExpect(status().isCreated())
                .andReturn();
        java.util.UUID customerIdA = objectMapper.readTree(customerResultA.getResponse().getContentAsString())
                .get("id").traverse(objectMapper).readValueAs(java.util.UUID.class);

        var customerRequestB = new com.atelierflow.dto.OperationDtos.CustomerRequest(
                null, "Cliente B", "+22501000122", "Yopougon", null, null
        );
        MvcResult customerResultB = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + atelierB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerRequestB)))
                .andExpect(status().isCreated())
                .andReturn();
        java.util.UUID customerIdB = objectMapper.readTree(customerResultB.getResponse().getContentAsString())
                .get("id").traverse(objectMapper).readValueAs(java.util.UUID.class);

        java.util.UUID orderId = java.util.UUID.randomUUID();
        var orderA = new com.atelierflow.dto.OperationDtos.CreateOrderRequest(
                orderId, customerIdA, 30000L, null, null, null, "Commande atelier A", null, null, null
        );

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + atelierA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderA)))
                .andExpect(status().isCreated());

        var attemptedReuse = new com.atelierflow.dto.OperationDtos.CreateOrderRequest(
                orderId, customerIdB, 45000L, null, null, null, "Commande injectée atelier B", null, null, null
        );

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + atelierB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(attemptedReuse)))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/orders")
                        .header("Authorization", "Bearer " + atelierA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].specialInstructions").value("Commande atelier A"));

        mockMvc.perform(get("/api/v1/orders")
                        .header("Authorization", "Bearer " + atelierB.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void anotherWorkshopCannotReuseExistingMeasurementProfileId() throws Exception {
        AuthResponse atelierA = registerWorkshop("Atelier Mensurations A", "Awa Mensurations A", "+22507000131");
        AuthResponse atelierB = registerWorkshop("Atelier Mensurations B", "Awa Mensurations B", "+22507000132");

        var customerRequestA = new com.atelierflow.dto.OperationDtos.CustomerRequest(
                null, "Cliente mensurations A", "+22501000131", "Cocody", null, null
        );
        MvcResult customerResultA = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + atelierA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerRequestA)))
                .andExpect(status().isCreated())
                .andReturn();
        java.util.UUID customerIdA = java.util.UUID.fromString(
                objectMapper.readTree(customerResultA.getResponse().getContentAsString()).get("id").asText());

        var customerRequestB = new com.atelierflow.dto.OperationDtos.CustomerRequest(
                null, "Cliente mensurations B", "+22501000132", "Yopougon", null, null
        );
        MvcResult customerResultB = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + atelierB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerRequestB)))
                .andExpect(status().isCreated())
                .andReturn();
        java.util.UUID customerIdB = java.util.UUID.fromString(
                objectMapper.readTree(customerResultB.getResponse().getContentAsString()).get("id").asText());

        java.util.UUID profileId = java.util.UUID.randomUUID();
        var profileA = new com.atelierflow.dto.OperationDtos.MeasurementProfileRequest(
                profileId, "ROBE", "Mensurations atelier A", null, "Profil privé A", null,
                java.util.List.of(new com.atelierflow.dto.OperationDtos.MeasurementItemDto(
                        "Tour de poitrine", new java.math.BigDecimal("92"), "cm"))
        );

        mockMvc.perform(post("/api/v1/customers/" + customerIdA + "/measurements")
                        .header("Authorization", "Bearer " + atelierA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(profileA)))
                .andExpect(status().isCreated());

        var attemptedReuse = new com.atelierflow.dto.OperationDtos.MeasurementProfileRequest(
                profileId, "COSTUME", "Profil injecté atelier B", null, "Ne doit pas être enregistré", null,
                java.util.List.of(new com.atelierflow.dto.OperationDtos.MeasurementItemDto(
                        "Tour de poitrine", new java.math.BigDecimal("110"), "cm"))
        );

        mockMvc.perform(post("/api/v1/customers/" + customerIdB + "/measurements")
                        .header("Authorization", "Bearer " + atelierB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(attemptedReuse)))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/customers/" + customerIdA + "/measurements")
                        .header("Authorization", "Bearer " + atelierA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].label").value("Mensurations atelier A"))
                .andExpect(jsonPath("$[0].comments").value("Profil privé A"));

        mockMvc.perform(get("/api/v1/customers/" + customerIdB + "/measurements")
                        .header("Authorization", "Bearer " + atelierB.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void multiTenantIsolationAndRbacAreEnforced() throws Exception {
        AuthResponse atelierA = registerWorkshop("Atelier A", "Kouassi A", "+22507000001");
        AuthResponse atelierB = registerWorkshop("Atelier B", "Konan B", "+22507000002");

        // Owner A creates a tailor in Atelier A
        CreateUserRequest createTailor = new CreateUserRequest(
                "Amina Couturière", "+22507000003", null, "tailor123", RoleCode.TAILOR, UiMode.SIMPLE
        );
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + atelierA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createTailor)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("TAILOR"));

        // Owner A sees 2 users; Owner B sees only 1 user (strict isolation)
        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + atelierA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + atelierB.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fullName").value("Konan B"));

        // Tailor logs in and tries to create a user -> 403 Forbidden
        MvcResult tailorLoginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("+22507000003", "tailor123"))))
                .andExpect(status().isOk())
                .andReturn();
        AuthResponse tailorAuth = objectMapper.readValue(tailorLoginRes.getResponse().getContentAsString(), AuthResponse.class);

        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + tailorAuth.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createTailor)))
                .andExpect(status().isForbidden());
    }

    @Test
    void anotherWorkshopCannotReuseExistingAppointmentIdDuringOfflineSync() throws Exception {
        AuthResponse atelierA = registerWorkshop("Atelier Rendez-vous A", "Awa Rendez-vous A", "+22507000141");
        AuthResponse atelierB = registerWorkshop("Atelier Rendez-vous B", "Awa Rendez-vous B", "+22507000142");

        var customerRequestA = new com.atelierflow.dto.OperationDtos.CustomerRequest(
                null, "Cliente rendez-vous A", "+22501000141", "Cocody", null, null
        );
        MvcResult customerResultA = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + atelierA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerRequestA)))
                .andExpect(status().isCreated())
                .andReturn();
        java.util.UUID customerIdA = java.util.UUID.fromString(
                objectMapper.readTree(customerResultA.getResponse().getContentAsString()).get("id").asText());

        var customerRequestB = new com.atelierflow.dto.OperationDtos.CustomerRequest(
                null, "Cliente rendez-vous B", "+22501000142", "Yopougon", null, null
        );
        MvcResult customerResultB = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + atelierB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerRequestB)))
                .andExpect(status().isCreated())
                .andReturn();
        java.util.UUID customerIdB = java.util.UUID.fromString(
                objectMapper.readTree(customerResultB.getResponse().getContentAsString()).get("id").asText());

        java.util.UUID appointmentId = java.util.UUID.randomUUID();
        java.util.UUID operationIdA = java.util.UUID.randomUUID();
        var payloadA = java.util.Map.of(
                "customerId", customerIdA,
                "title", "Essayage atelier A",
                "scheduledAt", "2026-12-20T10:00:00Z",
                "notes", "Rendez-vous privé A"
        );
        var operationA = java.util.Map.of(
                "operationId", operationIdA,
                "entityType", "APPOINTMENT",
                "entityId", appointmentId,
                "action", "CREATE",
                "clientTimestamp", "2026-12-19T12:00:00Z",
                "payload", payloadA
        );

        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", "Bearer " + atelierA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.List.of(operationA))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("APPLIED"));

        java.util.UUID operationIdB = java.util.UUID.randomUUID();
        var payloadB = java.util.Map.of(
                "customerId", customerIdB,
                "title", "Rendez-vous injecté atelier B",
                "scheduledAt", "2026-12-21T10:00:00Z",
                "notes", "Ne doit pas être enregistré"
        );
        var operationB = java.util.Map.of(
                "operationId", operationIdB,
                "entityType", "APPOINTMENT",
                "entityId", appointmentId,
                "action", "CREATE",
                "clientTimestamp", "2026-12-19T12:01:00Z",
                "payload", payloadB
        );

        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", "Bearer " + atelierB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.List.of(operationB))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ERROR"));

        mockMvc.perform(get("/api/v1/appointments")
                        .header("Authorization", "Bearer " + atelierA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Essayage atelier A"));

        mockMvc.perform(get("/api/v1/appointments")
                        .header("Authorization", "Bearer " + atelierB.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }


    @Test
    void refreshTokenCanOnlyBeRotatedOnce() throws Exception {
        AuthResponse initial = registerWorkshop("Atelier Rotation Token", "Awa Rotation", "+22507000151");

        var refreshPayload = java.util.Map.of("refreshToken", initial.refreshToken());
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshPayload)))
                .andExpect(status().isUnauthorized());
    }


    @Test
    void onlyWorkshopAdminsCanUpdateWorkshopSettings() throws Exception {
        AuthResponse owner = registerWorkshop("Atelier Paramètres", "Propriétaire", "+22507000991");
        CreateUserRequest createTailor = new CreateUserRequest(
                "Couturière", "+22507000992", null, "tailor123", RoleCode.TAILOR, UiMode.SIMPLE
        );
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + owner.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createTailor)))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("+22507000992", "tailor123"))))
                .andExpect(status().isOk())
                .andReturn();
        AuthResponse tailor = objectMapper.readValue(login.getResponse().getContentAsString(), AuthResponse.class);

        var update = java.util.Map.of(
                "name", "Atelier modifié sans autorisation",
                "city", "Abidjan",
                "currency", "XOF"
        );

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/v1/users/self/workshop")
                        .header("Authorization", "Bearer " + tailor.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isForbidden());

        var ownerUpdate = java.util.Map.of(
                "name", "Atelier Paramètres mis à jour",
                "city", "Abidjan",
                "currency", "XOF"
        );
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/v1/users/self/workshop")
                        .header("Authorization", "Bearer " + owner.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ownerUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workshopName").value("Atelier Paramètres mis à jour"));
    }

    @Test
    void unsupportedOfflineSyncActionIsRejectedInsteadOfMarkedApplied() throws Exception {
        AuthResponse atelier = registerWorkshop("Atelier Sync Action", "Awa Sync", "+22507000981");
        var operation = java.util.Map.of(
                "operationId", java.util.UUID.randomUUID(),
                "entityType", "CUSTOMER",
                "entityId", java.util.UUID.randomUUID(),
                "action", "DELETE",
                "clientTimestamp", "2026-12-19T12:00:00Z",
                "payload", java.util.Map.of()
        );

        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", "Bearer " + atelier.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.List.of(operation))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ERROR"));
    }

    @Test
    void passwordsLongerThanBcryptUtf8ByteLimitAreRejected() throws Exception {
        String multibytePassword = "é".repeat(37); // 74 UTF-8 bytes, but only 37 characters
        RegisterRequest registration = new RegisterRequest(
                "Atelier Mot de passe Unicode", "Abidjan", "Cocody",
                "Awa Unicode", "+22507000971", null, multibytePassword, UiMode.SIMPLE
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registration)))
                .andExpect(status().isBadRequest());

        AuthResponse owner = registerWorkshop("Atelier Collaborateur Unicode", "Awa Owner", "+22507000972");
        CreateUserRequest collaborator = new CreateUserRequest(
                "Couturière Unicode", "+22507000973", null,
                multibytePassword, RoleCode.TAILOR, UiMode.SIMPLE
        );
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + owner.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(collaborator)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void syncRejectsBatchesLargerThanOneHundredOperations() throws Exception {
        AuthResponse atelier = registerWorkshop("Atelier Limite Sync", "Awa Limite", "+22507000961");
        java.util.List<java.util.Map<String, Object>> operations = new java.util.ArrayList<>();
        for (int i = 0; i < 101; i++) {
            operations.add(java.util.Map.of(
                    "operationId", java.util.UUID.randomUUID(),
                    "entityType", "CUSTOMER",
                    "entityId", java.util.UUID.randomUUID(),
                    "action", "DELETE",
                    "clientTimestamp", "2026-12-19T12:00:00Z",
                    "payload", java.util.Map.of()
            ));
        }

        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", "Bearer " + atelier.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(operations)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void readOnlyViewerCannotWriteThroughOfflineSyncEndpoint() throws Exception {
        AuthResponse owner = registerWorkshop("Atelier Viewer Sync", "Awa Owner", "+22507000951");
        CreateUserRequest viewerRequest = new CreateUserRequest(
                "Consultation seule", "+22507000952", null, "viewer123", RoleCode.VIEWER, UiMode.SIMPLE
        );
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + owner.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(viewerRequest)))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("+22507000952", "viewer123"))))
                .andExpect(status().isOk()).andReturn();
        AuthResponse viewer = objectMapper.readValue(login.getResponse().getContentAsString(), AuthResponse.class);

        var operation = java.util.Map.of(
                "operationId", java.util.UUID.randomUUID(),
                "entityType", "CUSTOMER",
                "entityId", java.util.UUID.randomUUID(),
                "action", "CREATE",
                "clientTimestamp", "2026-12-19T12:00:00Z",
                "payload", java.util.Map.of(
                        "fullName", "Client interdit",
                        "phone", "+22501000952"
                )
        );
        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", "Bearer " + viewer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.List.of(operation))))
                .andExpect(status().isForbidden());
    }

    @Test
    void disabledCollaboratorCannotRenewRefreshSession() throws Exception {
        AuthResponse owner = registerWorkshop("Atelier Session Désactivée", "Awa Owner", "+22507000941");
        CreateUserRequest collaboratorRequest = new CreateUserRequest(
                "Couturière", "+22507000942", null, "tailor123", RoleCode.TAILOR, UiMode.SIMPLE
        );
        MvcResult created = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + owner.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(collaboratorRequest)))
                .andExpect(status().isCreated()).andReturn();
        java.util.UUID collaboratorId = java.util.UUID.fromString(
                objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText());

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("+22507000942", "tailor123"))))
                .andExpect(status().isOk()).andReturn();
        AuthResponse collaborator = objectMapper.readValue(login.getResponse().getContentAsString(), AuthResponse.class);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v1/users/" + collaboratorId)
                        .header("Authorization", "Bearer " + owner.accessToken()))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("refreshToken", collaborator.refreshToken()))))
                .andExpect(status().isUnauthorized());
    }

}
