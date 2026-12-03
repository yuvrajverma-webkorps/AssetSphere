package com.assetsphere.integration;

import com.assetsphere.admin.EmployeeRepository;
import com.assetsphere.notifications.NotificationService;
import com.assetsphere.security.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
@TestPropertySource(properties = "application.security.password-reset-expose-token=true")
@Transactional
class AssetSphereApiIntegrationTest {

    private static final String API = "/api/v1";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    UserRepository users;
    @Autowired
    EmployeeRepository employees;
    @Autowired
    NotificationService notificationService;

    private String adminId() {
        return users.findByUsername("admin").orElseThrow().getId();
    }

    private MockHttpServletRequestBuilder asAdmin(MockHttpServletRequestBuilder request) {
        return request.with(user(adminId()).roles("SUPER_ADMIN")).with(csrf());
    }

    private MockHttpServletRequestBuilder asRole(MockHttpServletRequestBuilder request, String role) {
        return request.with(user("api-test-" + role.toLowerCase()).roles(role)).with(csrf());
    }

    private ResultActions admin(MockHttpServletRequestBuilder request)
        throws Exception {
        return mvc.perform(asAdmin(request));
    }

    private ResultActions postAdmin(String path, Object body)
        throws Exception {
        return admin(post(API + path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private ResultActions putAdmin(String path, Object body)
        throws Exception {
        return admin(put(API + path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private ResultActions patchAdmin(String path, Object body)
        throws Exception {
        return admin(patch(API + path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private long responseId(ResultActions result)
        throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray()).path("data").path("id").asLong();
    }

    private String unique(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    private Map<String, Object> assetInput(String tag) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("assetTag", tag);
        body.put("name", "Integration test " + tag);
        body.put("category", "Integration test equipment");
        body.put("brand", "Test brand");
        body.put("model", "Test model");
        body.put("serialNumber", "SER-" + tag);
        body.put("vendor", "Test vendor");
        body.put("location", "Test lab");
        body.put("purchaseDate", LocalDate.now().minusDays(60).toString());
        body.put("purchasePrice", new BigDecimal("1200.00"));
        body.put("warrantyEnd", LocalDate.now().plusDays(10).toString());
        body.put("amcProvider", "Test provider");
        body.put("amcContract", "Contract " + tag);
        body.put("amcEnd", LocalDate.now().plusDays(20).toString());
        body.put("usefulLifeYears", 4);
        body.put("residualValue", new BigDecimal("100.00"));
        return body;
    }

    private long createAsset()
        throws Exception {
        return responseId(postAdmin("/assets", assetInput(unique("AT"))).andExpect(status().isCreated()));
    }

    private long createDepartment()
        throws Exception {
        return responseId(postAdmin("/departments", Map.of("name", unique("Department"), "description", "API test"))
            .andExpect(status().isOk()));
    }

    private long createEmployee(Long departmentId)
        throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("employeeNumber", unique("EMP"));
        body.put("fullName", "API Test Employee");
        body.put("email", unique("employee").toLowerCase() + "@example.test");
        body.put("designation", "API Tester");
        body.put("departmentId", departmentId);
        return responseId(postAdmin("/employees", body).andExpect(status().isOk()));
    }

    private long createLicense(int seats)
        throws Exception {
        return responseId(postAdmin("/licenses", Map.of("softwareName", unique("Test software"),
            "vendor", "Webkorps QA", "licenseKeyRef", unique("LIC"), "totalSeats", seats,
            "expiryDate", LocalDate.now().plusYears(1).toString())).andExpect(status().isOk()));
    }

    @Test
    void publicDiscoveryAuthenticationAndAuthorizationContracts()
        throws Exception {
        mvc.perform(get(API + "/health")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.database").value("UP"));
        mvc.perform(get(API + "/csrf")).andExpect(status().isOk())
            .andExpect(jsonPath("$.token", not(emptyOrNullString())));
        mvc.perform(get("/api/openapi.json")).andExpect(status().isOk())
            .andExpect(jsonPath("$.openapi").value("3.0.3"))
            .andExpect(jsonPath("$.paths['/api/v1/assets']").exists())
            .andExpect(jsonPath("$.paths['/export/assets.pdf']").exists());
        mvc.perform(get(API + "/assets")).andExpect(status().isUnauthorized());
        mvc.perform(get(API + "/users").with(user("employee").roles("EMPLOYEE")))
            .andExpect(status().isForbidden());
        mvc.perform(get(API + "/asset-categories").with(user("asset-manager").roles("ASSET_MANAGER")))
            .andExpect(status().isOk());
        mvc.perform(post(API + "/asset-categories").with(user("asset-manager").roles("ASSET_MANAGER"))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"not permitted\"}"))
            .andExpect(status().isForbidden());
        postAdmin("/assets", Map.of()).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.errors", not(empty())));
        admin(get(API + "/assets/999999999")).andExpect(status().isNotFound());
    }

    @Test
    void assetSearchLifecycleHistoryDepreciationWarrantyAndExports()
        throws Exception {
        String tag = unique("ASSET");
        ResultActions created = postAdmin("/assets", assetInput(tag)).andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.assetTag").value(tag))
            .andExpect(jsonPath("$.data.status").value("AVAILABLE"));
        long id = responseId(created);

        admin(get(API + "/assets").param("q", tag).param("page", "0").param("size", "10")
            .param("sortBy", "createdAt").param("direction", "DESC"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].assetTag").value(tag));
        admin(get(API + "/assets/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id));
        admin(get(API + "/assets/" + id + "/history")).andExpect(status().isOk());
        admin(get(API + "/assets/999999999")).andExpect(status().isNotFound());

        Map<String, Object> updated = assetInput(tag);
        updated.put("name", "Updated " + tag);
        putAdmin("/assets/" + id, updated).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.name").value("Updated " + tag));
        patchAdmin("/assets/" + id + "/status", Map.of("status", "DAMAGED"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DAMAGED"));
        putAdmin("/assets/" + id + "/depreciation",
            Map.of("usefulLifeYears", 6, "residualValue", new BigDecimal("75.00")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.assetId").value(id));
        admin(get(API + "/depreciation").param("asOf", LocalDate.now().toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data", notNullValue()));
        admin(get(API + "/warranty-alerts").param("withinDays", "365"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data", notNullValue()));
        admin(get(API + "/dashboard/summary")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total", notNullValue()));

        notificationService.checkExpiries();
        MvcResult notesResult = admin(get(API + "/notifications")).andExpect(status().isOk()).andReturn();
        JsonNode notes = json.readTree(notesResult.getResponse().getContentAsByteArray()).path("data");
        long noteId = -1;
        for (JsonNode note : notes) {
            if (note.path("message").asText().contains(tag)) {
                noteId = note.path("id").asLong();
                break;
            }
        }
        assertTrue(noteId > 0, "Warranty notification job should create a notification for the expiring test asset");
        admin(post(API + "/notifications/" + noteId + "/read")).andExpect(status().isOk());
        admin(get(API + "/notifications")).andExpect(status().isOk());

        admin(get("/export/assets.csv")).andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith("text/csv"));
        admin(get("/export/assets.pdf")).andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith("application/pdf"));
        admin(get("/export/depreciation.pdf")).andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith("application/pdf"));
        admin(get(API + "/audit-logs")).andExpect(status().isOk());
        admin(get(API + "/assets").param("page", "-1")).andExpect(status().isBadRequest());
    }

    @Test
    void departmentEmployeeCategoryVendorAndCatalogCrudAndFilters()
        throws Exception {
        long departmentId = createDepartment();
        admin(get(API + "/departments")).andExpect(status().isOk());
        admin(get(API + "/departments/" + departmentId)).andExpect(status().isOk());
        putAdmin("/departments/" + departmentId,
            Map.of("name", unique("DepartmentUpdated"), "description", "Updated by API test"))
            .andExpect(status().isOk());
        patchAdmin("/departments/" + departmentId + "/status", Map.of("active", false))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(false));

        Map<String, Object> employeeBody = new LinkedHashMap<>();
        String employeeNumber = unique("EMP");
        employeeBody.put("employeeNumber", employeeNumber);
        employeeBody.put("fullName", "API Test Employee");
        employeeBody.put("email", unique("person").toLowerCase() + "@example.test");
        employeeBody.put("designation", "Systems Tester");
        employeeBody.put("departmentId", departmentId);
        long employeeId = responseId(postAdmin("/employees", employeeBody).andExpect(status().isOk()));
        admin(get(API + "/employees").param("q", employeeNumber).param("active", "true"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].employeeNumber").value(employeeNumber));
        admin(get(API + "/employees/" + employeeId)).andExpect(status().isOk());
        admin(get(API + "/employees/" + employeeId + "/assets")).andExpect(status().isOk());
        admin(get(API + "/employees/" + employeeId + "/history")).andExpect(status().isOk());
        employeeBody.put("fullName", "Updated API Test Employee");
        putAdmin("/employees/" + employeeId, employeeBody).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.fullName").value("Updated API Test Employee"));
        patchAdmin("/employees/" + employeeId + "/status", Map.of("active", false))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(false));

        String categoryName = unique("Category");
        ResultActions category = postAdmin("/asset-categories",
            Map.of("name", categoryName, "description", "Category API test")).andExpect(status().isOk());
        long categoryId = responseId(category);
        admin(get(API + "/asset-categories")).andExpect(status().isOk());
        admin(get(API + "/asset-categories/" + categoryId)).andExpect(status().isOk());
        putAdmin("/asset-categories/" + categoryId,
            Map.of("name", categoryName + "_Edited", "description", "Updated")).andExpect(status().isOk());
        patchAdmin("/asset-categories/" + categoryId + "/status", Map.of("active", false))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(false));

        String vendorName = unique("Vendor");
        ResultActions vendor = postAdmin("/vendors", Map.of("name", vendorName, "contactName", "Test contact",
            "email", unique("vendor").toLowerCase() + "@example.test", "phone", "555-0100", "address", "Test address"))
            .andExpect(status().isCreated());
        long vendorId = responseId(vendor);
        admin(get(API + "/vendors")).andExpect(status().isOk());
        admin(get(API + "/vendors/" + vendorId)).andExpect(status().isOk());
        putAdmin("/vendors/" + vendorId, Map.of("name", vendorName + "Updated", "email", "qa@example.test"))
            .andExpect(status().isOk());
        patchAdmin("/vendors/" + vendorId + "/status", Map.of("active", false))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(false));

        for (String type : List.of("designations", "locations", "brands", "asset-models")) {
            String value = unique("Catalog");
            ResultActions saved = postAdmin("/" + type, Map.of("name", value, "description", "Catalog API test"))
                .andExpect(status().isOk());
            long catalogId = responseId(saved);
            admin(get(API + "/" + type)).andExpect(status().isOk());
            putAdmin("/" + type + "/" + catalogId, Map.of("name", value + "_Edited", "description", "Edited"))
                .andExpect(status().isOk());
            admin(delete(API + "/" + type + "/" + catalogId)).andExpect(status().isOk());
        }
        postAdmin("/departments", Map.of("name", " ", "description", "bad"))
            .andExpect(status().isBadRequest());
        postAdmin("/vendors", Map.of("name", "Broken", "email", "not-an-email"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void userRoleAndPermissionAdministrationCrudValidationAndAccess()
        throws Exception {
        String roleName = unique("QA_ROLE");
        postAdmin("/roles", Map.of("name", roleName, "description", "API test role",
            "permissions", List.of("ASSET_READ")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.name").value(roleName));
        admin(get(API + "/roles")).andExpect(status().isOk());
        admin(get(API + "/permissions")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data", hasItem("ASSET_READ")));
        putAdmin("/roles/" + roleName, Map.of("name", roleName, "description", "Updated test role",
            "permissions", List.of("ASSET_READ", "REPORT_READ")))
            .andExpect(status().isOk());
        postAdmin("/roles/" + roleName + "/permissions", Map.of("permissions", List.of("ASSET_READ")))
            .andExpect(status().isOk());
        admin(delete(API + "/roles/" + roleName)).andExpect(status().isOk());
        postAdmin("/roles", Map.of("name", "invalid role", "description", "bad", "permissions", List.of()))
            .andExpect(status().isBadRequest());

        String username = unique("qauser").toLowerCase();
        String email = unique("user").toLowerCase() + "@example.test";
        ResultActions created = postAdmin("/users", Map.of("username", username, "email", email,
            "password", "TestPassword123!", "roles", List.of("EMPLOYEE")))
            .andExpect(status().isOk());
        String userId = json.readTree(created.andReturn().getResponse().getContentAsByteArray())
            .path("data").path("id").asText();
        assertFalse(userId.isBlank());
        admin(get(API + "/users")).andExpect(status().isOk());
        admin(get(API + "/users/" + userId)).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.username").value(username));
        putAdmin("/users/" + userId, Map.of("email", email.replace("@", ".updated@"),
            "roles", List.of("EMPLOYEE"), "password", "UpdatedPassword123!"))
            .andExpect(status().isOk());
        patchAdmin("/users/" + userId + "/status", Map.of("active", false))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(false));
        patchAdmin("/users/" + userId + "/status", Map.of("active", true))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(true));
        postAdmin("/users/" + userId + "/reset-password", Map.of("password", "ResetPassword123!"))
            .andExpect(status().isOk());
        postAdmin("/users", Map.of("username", "bad", "email", "bad@example.test",
            "password", "short", "roles", List.of("EMPLOYEE")))
            .andExpect(status().isBadRequest());
    }

    @Test
    void allocationsReturnsMaintenanceLicensesAndSeatLimits()
        throws Exception {
        long employeeId = createEmployee(null);
        String employeeNumber = employees.findById(employeeId).orElseThrow().getEmployeeNumber();
        long assetId = createAsset();

        ResultActions allocation = postAdmin("/allocations", Map.of("assetId", assetId,
            "employeeId", employeeNumber, "expectedReturnDate", LocalDate.now().plusDays(10).toString(),
            "remarks", "API lifecycle test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(true));
        long allocationId = responseId(allocation);
        admin(get(API + "/allocations")).andExpect(status().isOk());
        admin(get(API + "/allocations/" + allocationId)).andExpect(status().isOk());
        admin(get(API + "/allocations/employee/" + employeeNumber)).andExpect(status().isOk());
        admin(post(API + "/returns").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("allocationId", allocationId, "condition", "GOOD",
                "remarks", "Returned in good condition"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.active").value(false));
        admin(get(API + "/returns")).andExpect(status().isOk());
        admin(post(API + "/returns").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("allocationId", allocationId, "condition", "GOOD"))))
            .andExpect(status().isConflict());

        for (String condition : List.of("DAMAGED", "LOST")) {
            long nextAsset = createAsset();
            long nextAllocation = responseId(postAdmin("/allocations", Map.of("assetId", nextAsset,
                "employeeId", employeeNumber)).andExpect(status().isOk()));
            admin(post(API + "/returns").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("allocationId", nextAllocation, "condition", condition))))
                .andExpect(status().isOk());
            admin(get(API + "/assets/" + nextAsset)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(condition.equals("DAMAGED") ? "UNDER_MAINTENANCE" : "LOST"));
        }
        long invalidReturnAsset = createAsset();
        long invalidReturnAllocation = responseId(postAdmin("/allocations", Map.of("assetId", invalidReturnAsset,
            "employeeId", employeeNumber)).andExpect(status().isOk()));
        admin(post(API + "/returns").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("allocationId", invalidReturnAllocation, "condition", "INVALID"))))
            .andExpect(status().isBadRequest());

        long maintenanceAsset = createAsset();
        ResultActions scheduled = postAdmin("/maintenance", Map.of("assetId", maintenanceAsset,
            "maintenanceType", "INSPECTION", "scheduledDate", LocalDate.now().toString(),
            "serviceProvider", "Webkorps QA", "cost", 25.00, "description", "Complete this work"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SCHEDULED"));
        long maintenanceId = responseId(scheduled);
        admin(get(API + "/maintenance")).andExpect(status().isOk());
        admin(get(API + "/maintenance/" + maintenanceId)).andExpect(status().isOk());
        admin(post(API + "/maintenance/" + maintenanceId + "/complete")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("COMPLETED"));
        admin(post(API + "/maintenance/" + maintenanceId + "/complete")).andExpect(status().isConflict());
        long cancelAsset = createAsset();
        long cancelId = responseId(postAdmin("/maintenance", Map.of("assetId", cancelAsset,
            "maintenanceType", "CLEANING", "scheduledDate", LocalDate.now().toString())).andExpect(status().isOk()));
        admin(post(API + "/maintenance/" + cancelId + "/cancel")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CANCELLED"));
        long allocatedForMaintenance = createAsset();
        postAdmin("/allocations", Map.of("assetId", allocatedForMaintenance, "employeeId", employeeNumber))
            .andExpect(status().isOk());
        postAdmin("/maintenance", Map.of("assetId", allocatedForMaintenance, "maintenanceType", "INVALID",
            "scheduledDate", LocalDate.now().toString())).andExpect(status().isConflict());
        postAdmin("/maintenance", Map.of("assetId", createAsset(), "maintenanceType", "INVALID"))
            .andExpect(status().isBadRequest());

        long licenseId = createLicense(1);
        admin(get(API + "/licenses")).andExpect(status().isOk());
        admin(get(API + "/licenses/" + licenseId)).andExpect(status().isOk());
        putAdmin("/licenses/" + licenseId, Map.of("softwareName", "Updated QA license", "vendor", "Webkorps",
            "licenseKeyRef", unique("LICENSE"), "totalSeats", 1)).andExpect(status().isOk());
        ResultActions seat = postAdmin("/licenses/assignments",
            Map.of("licenseId", licenseId, "employeeId", employeeNumber)).andExpect(status().isOk());
        long seatId = responseId(seat);
        admin(get(API + "/license-assignments")).andExpect(status().isOk());
        postAdmin("/licenses/assignments", Map.of("licenseId", licenseId, "employeeId", employeeNumber))
            .andExpect(status().isConflict());
        admin(post(API + "/licenses/assignments/" + seatId + "/release")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.releasedOn").isNotEmpty());
        postAdmin("/licenses", Map.of("softwareName", "Invalid", "vendor", "QA", "totalSeats", 0))
            .andExpect(status().isBadRequest());
    }

    @Test
    void procurementApprovalOrderReceiptAndDisposalApprovalScenarios()
        throws Exception {
        ResultActions pending = postAdmin("/purchase-requests", Map.of("description", unique("Laptop order"),
            "vendor", "QA supplier", "quantity", 2, "estimatedCost", 2400.00))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING"));
        long requestId = responseId(pending);
        admin(get(API + "/purchase-requests")).andExpect(status().isOk());
        admin(get(API + "/purchase-requests/mine")).andExpect(status().isOk());
        admin(post(API + "/purchase-requests/" + requestId + "/decision")
            .contentType(MediaType.APPLICATION_JSON).content("{\"approve\":true}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("APPROVED"));
        admin(get(API + "/purchase-orders")).andExpect(status().isOk());
        admin(post(API + "/purchase-requests/" + requestId + "/receive")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"category\":\"Computers\",\"location\":\"Main office\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.assetsCreated").value(2));

        long rejectedRequest = responseId(postAdmin("/purchase-requests", Map.of("description", unique("Reject order"),
            "vendor", "QA supplier", "quantity", 1, "estimatedCost", 500)).andExpect(status().isOk()));
        admin(post(API + "/purchase-requests/" + rejectedRequest + "/decision")
            .contentType(MediaType.APPLICATION_JSON).content("{\"approve\":false}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("REJECTED"));
        admin(post(API + "/purchase-requests/" + rejectedRequest + "/receive")
            .contentType(MediaType.APPLICATION_JSON).content("{\"category\":\"Computers\",\"location\":\"Main office\"}"))
            .andExpect(status().isConflict());

        long retired = createAsset();
        patchAdmin("/assets/" + retired + "/status", Map.of("status", "RETIRED")).andExpect(status().isOk());
        long disposalId = responseId(postAdmin("/disposals", Map.of("assetId", retired, "reason", "End of life",
            "method", "Recycling", "disposalDate", LocalDate.now().toString(), "recoveryValue", 25.00))
            .andExpect(status().isOk()));
        admin(get(API + "/disposals")).andExpect(status().isOk());
        admin(post(API + "/disposals/" + disposalId + "/decision").contentType(MediaType.APPLICATION_JSON)
            .content("{\"approve\":true}")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"));
        admin(get(API + "/assets/" + retired)).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("DISPOSED"));
        admin(post(API + "/disposals/" + disposalId + "/decision").contentType(MediaType.APPLICATION_JSON)
            .content("{\"approve\":false}")).andExpect(status().isConflict());

        long rejectedAsset = createAsset();
        patchAdmin("/assets/" + rejectedAsset + "/status", Map.of("status", "RETIRED")).andExpect(status().isOk());
        long rejectedDisposal = responseId(postAdmin("/disposals", Map.of("assetId", rejectedAsset,
            "reason", "Rejected test", "method", "Auction")).andExpect(status().isOk()));
        admin(post(API + "/disposals/" + rejectedDisposal + "/decision").contentType(MediaType.APPLICATION_JSON)
            .content("{\"approve\":false}")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("REJECTED"));
        postAdmin("/disposals", Map.of("assetId", createAsset(), "reason", "Invalid: asset is not retired"))
            .andExpect(status().isConflict());
        postAdmin("/purchase-requests", Map.of("description", " ", "quantity", 0))
            .andExpect(status().isBadRequest());
    }

    @Test
    void jwtAuthenticationRegistrationRefreshLogoutResetAndPasswordChange()
        throws Exception {
        mvc.perform(post(API + "/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("username", "missing", "password", "bad"))))
            .andExpect(status().isUnauthorized());
        String authUsername = unique("authuser").toLowerCase();
        String authEmail = unique("auth").toLowerCase() + "@example.test";
        postAdmin("/users", Map.of("username", authUsername, "email", authEmail,
            "password", "OriginalPassword123!", "roles", List.of("EMPLOYEE"))).andExpect(status().isOk());
        MvcResult login = mvc.perform(post(API + "/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("username", authUsername, "password", "OriginalPassword123!"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken", not(emptyOrNullString())))
            .andExpect(jsonPath("$.refreshToken", not(emptyOrNullString()))).andReturn();
        JsonNode loginBody = json.readTree(login.getResponse().getContentAsByteArray());
        String accessToken = loginBody.path("accessToken").asText();
        String refreshToken = loginBody.path("refreshToken").asText();
        mvc.perform(get(API + "/auth/me").cookie(new Cookie("ASSETSPHERE_TOKEN", accessToken)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.username").value(authUsername))
            .andExpect(jsonPath("$.roles", hasItem("EMPLOYEE")));

        MvcResult rotated = mvc.perform(post(API + "/auth/refresh").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("refreshToken", refreshToken))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.refreshToken", not(emptyOrNullString()))).andReturn();
        String newRefresh = json.readTree(rotated.getResponse().getContentAsByteArray()).path("refreshToken").asText();
        mvc.perform(post(API + "/auth/logout").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("refreshToken", newRefresh))))
            .andExpect(status().isNoContent());
        mvc.perform(post(API + "/auth/refresh").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("refreshToken", newRefresh))))
            .andExpect(status().isUnauthorized());

        MvcResult forgot = mvc.perform(post(API + "/auth/forgot-password").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("email", authEmail))))
            .andExpect(status().isAccepted()).andExpect(jsonPath("$.developmentOnlyResetToken",
                not(emptyOrNullString())))
            .andReturn();
        String resetToken = json.readTree(forgot.getResponse().getContentAsByteArray())
            .path("developmentOnlyResetToken").asText();
        String resetPassword = "ResetPassword456!";
        mvc.perform(post(API + "/auth/reset-password").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("token", resetToken, "password", resetPassword))))
            .andExpect(status().isOk());
        MvcResult resetLogin = mvc.perform(post(API + "/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("username", authUsername, "password", resetPassword))))
            .andExpect(status().isOk()).andReturn();
        String resetAccess = json.readTree(resetLogin.getResponse().getContentAsByteArray()).path("accessToken").asText();
        String changedPassword = "ChangedPassword789!";
        mvc.perform(put(API + "/auth/change-password").with(csrf())
                .cookie(new Cookie("ASSETSPHERE_TOKEN", resetAccess))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("currentPassword", resetPassword,
                    "newPassword", changedPassword))))
            .andExpect(status().isNoContent());
        mvc.perform(post(API + "/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("username", authUsername, "password", changedPassword))))
            .andExpect(status().isOk());
        mvc.perform(post(API + "/auth/reset-password").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("token", "invalid", "password", changedPassword))))
            .andExpect(status().isBadRequest());
        mvc.perform(post(API + "/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("username", unique("newuser"), "email",
                    unique("new").toLowerCase() + "@example.test", "password", "RegisterPassword123!",
                    "confirmPassword", "MismatchPassword123!", "employeeNumber", unique("REG"),
                    "fullName", "Invalid Registration"))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void registrationCreatesAnEmployeeAndEmployeeCanReadOwnProfileAndRequestPurchases()
        throws Exception {
        String username = unique("employee").toLowerCase();
        String email = unique("employee").toLowerCase() + "@example.test";
        MvcResult registered = mvc.perform(post(API + "/auth/register").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("username", username, "email", email,
                    "password", "EmployeePassword123!", "confirmPassword", "EmployeePassword123!",
                    "employeeNumber", unique("REG"), "fullName", "Registered API Employee"))))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.accessToken", not(emptyOrNullString())))
            .andReturn();
        String token = json.readTree(registered.getResponse().getContentAsByteArray()).path("accessToken").asText();
        Cookie cookie = new Cookie("ASSETSPHERE_TOKEN", token);
        mvc.perform(get(API + "/auth/me").cookie(cookie)).andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value(username))
            .andExpect(jsonPath("$.roles", hasItem("EMPLOYEE")));
        mvc.perform(get(API + "/employees/me").cookie(cookie)).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.fullName").value("Registered API Employee"));
        mvc.perform(get(API + "/employees/me/assets").cookie(cookie)).andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray());
        mvc.perform(get(API + "/purchase-requests/mine").cookie(cookie)).andExpect(status().isOk());
        mvc.perform(get(API + "/users").cookie(cookie)).andExpect(status().isForbidden());
        mvc.perform(post(API + "/purchase-requests").cookie(cookie).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("description", "Employee purchase request",
                    "vendor", "QA supplier", "quantity", 1, "estimatedCost", 100.00))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING"));
    }
}
