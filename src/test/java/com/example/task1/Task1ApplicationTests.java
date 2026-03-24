package com.example.task1;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class Task1ApplicationTests {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void shouldSignupAndLoginUser() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Charlie User",
                                  "email":"charlie@example.com",
                                  "password":"secret123",
                                  "role":"USER"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("USER"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email":"charlie@example.com",
                                  "password":"secret123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email").value("charlie@example.com"));
    }

    @Test
    void shouldSignupAdminWhenRoleIsAdmin() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Charlie Admin",
                                  "email":"charlie.admin@example.com",
                                  "password":"secret123",
                                  "role":"ADMIN"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.email").value("charlie.admin@example.com"));
    }

    @Test
    void shouldSignupEmployeeWhenRoleIsEmployee() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Charlie Employee",
                                  "email":"charlie.employee@example.com",
                                  "password":"secret123",
                                  "role":"EMPLOYEE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.email").value("charlie.employee@example.com"));
    }

    @Test
    void shouldRaiseAndFetchTicket() throws Exception {
        String userToken = loginAndGetToken("alice@example.com", "user123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Login issue",
                                  "description":"Unable to login"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.createdBy").value(1));

        mockMvc.perform(get("/api/tickets/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Login issue"))
                .andExpect(jsonPath("$.status").value("OPEN"));

        mockMvc.perform(get("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void shouldShowUserOnlyOwnTickets() throws Exception {
        String aliceToken = loginAndGetToken("alice@example.com", "user123");
        String bobToken = loginAndGetToken("bob@example.com", "user123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(aliceToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Alice ticket",
                                  "description":"Created by Alice"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(bobToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Bob ticket",
                                  "description":"Created by Bob"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2));

        mockMvc.perform(get("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(aliceToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].createdBy").value(1));

        mockMvc.perform(get("/api/tickets/2")
                        .header(HttpHeaders.AUTHORIZATION, bearer(aliceToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    void shouldAllowAdminToSeeAllTickets() throws Exception {
        String userToken = loginAndGetToken("alice@example.com", "user123");
        String adminToken = loginAndGetToken("admin1@example.com", "admin123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Visible to admin",
                                  "description":"Admin should see this"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(get("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1));

        mockMvc.perform(get("/api/tickets/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.createdBy").value(1));
    }

    @Test
    void shouldAllowValidEndToEndStatusFlow() throws Exception {
        String userToken = loginAndGetToken("bob@example.com", "user123");
        String adminToken = loginAndGetToken("admin1@example.com", "admin123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Page crash",
                                  "description":"Dashboard crashes"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(put("/api/tickets/1/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedTo":200
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assignedTo").value(200));

        mockMvc.perform(put("/api/tickets/1/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status":"RESOLVED",
                                  "resolutionNote":"Restarted service and fixed config"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNote").value("Restarted service and fixed config"));

        mockMvc.perform(put("/api/tickets/1/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status":"CLOSED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void shouldRejectAssignByNonAdmin() throws Exception {
        String userToken = loginAndGetToken("alice@example.com", "user123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Email issue",
                                  "description":"Not receiving emails"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/tickets/1/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedTo":100
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    void shouldAllowDirectStatusChangeWithoutTransitionChecks() throws Exception {
        String userToken = loginAndGetToken("bob@example.com", "user123");
        String adminToken = loginAndGetToken("admin1@example.com", "admin123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Profile issue",
                                  "description":"Cannot update profile"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/tickets/1/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status":"CLOSED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void shouldAllowStatusUpdateWithResolutionNote() throws Exception {
        String userToken = loginAndGetToken("alice@example.com", "user123");
        String adminToken = loginAndGetToken("admin1@example.com", "admin123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Search issue",
                                  "description":"Search returns wrong data"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/tickets/1/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedTo":200
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/tickets/1/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status":"RESOLVED",
                                  "resolutionNote":"Fixed in status API"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNote").value("Fixed in status API"));
    }

    @Test
    void shouldAllowClosedStatusWithoutResolutionNote() throws Exception {
        String userToken = loginAndGetToken("alice@example.com", "user123");
        String adminToken = loginAndGetToken("admin1@example.com", "admin123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Billing issue",
                                  "description":"Invoice not generated"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/tickets/1/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedTo":200
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/tickets/1/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status":"CLOSED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void shouldAllowCustomFreeTextStatusByAssignedEmployee() throws Exception {
        String userToken = loginAndGetToken("alice@example.com", "user123");
        String adminToken = loginAndGetToken("admin1@example.com", "admin123");
        String employeeToken = loginAndGetToken("employee1@example.com", "employee123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Dependency waiting",
                                  "description":"Blocked by external team"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/tickets/1/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedTo":200
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/tickets/1/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status":"WAITING_FOR_VENDOR_APPROVAL"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITING_FOR_VENDOR_APPROVAL"));

        mockMvc.perform(get("/api/tickets/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITING_FOR_VENDOR_APPROVAL"));
    }

    @Test
    void shouldRejectUnauthenticatedAccessToTickets() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void shouldShowEmployeeOnlyAssignedTickets() throws Exception {
        String aliceToken = loginAndGetToken("alice@example.com", "user123");
        String bobToken = loginAndGetToken("bob@example.com", "user123");
        String adminToken = loginAndGetToken("admin1@example.com", "admin123");
        String employeeOneToken = loginAndGetToken("employee1@example.com", "employee123");
        String employeeTwoToken = loginAndGetToken("employee2@example.com", "employee123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(aliceToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Employee one ticket",
                                  "description":"Assigned to employee one"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(bobToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Employee two ticket",
                                  "description":"Assigned to employee two"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2));

        mockMvc.perform(put("/api/tickets/1/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedTo":200
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/tickets/2/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedTo":201
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeOneToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].assignedTo").value(200));

        mockMvc.perform(get("/api/tickets/2")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeOneToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));

        mockMvc.perform(get("/api/tickets/2")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeTwoToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.assignedTo").value(201));
    }

    @Test
    void shouldAllowAssignedEmployeeToChangeStatusWhereNeeded() throws Exception {
        String userToken = loginAndGetToken("alice@example.com", "user123");
        String adminToken = loginAndGetToken("admin1@example.com", "admin123");
        String employeeToken = loginAndGetToken("employee1@example.com", "employee123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Employee workflow ticket",
                                  "description":"Assigned employee should process this"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(put("/api/tickets/1/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedTo":200
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedTo").value(200));

        mockMvc.perform(put("/api/tickets/1/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status":"RESOLVED",
                                  "resolutionNote":"Fixed by assigned employee"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNote").value("Fixed by assigned employee"));

        mockMvc.perform(put("/api/tickets/1/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status":"CLOSED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void shouldRejectTicketStatusUpdatesByUnassignedEmployee() throws Exception {
        String userToken = loginAndGetToken("alice@example.com", "user123");
        String adminToken = loginAndGetToken("admin1@example.com", "admin123");
        String employeeTwoToken = loginAndGetToken("employee2@example.com", "employee123");

        mockMvc.perform(post("/api/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Unassigned employee block",
                                  "description":"Should be blocked"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/tickets/1/assign")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedTo":200
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/tickets/1/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(employeeTwoToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status":"IN_PROGRESS"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email":"%s",
                                  "password":"%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode jsonNode = objectMapper.readTree(result.getResponse().getContentAsString());
        return jsonNode.get("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
