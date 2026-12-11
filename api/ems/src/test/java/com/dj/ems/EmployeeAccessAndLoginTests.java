package com.dj.ems;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = "spring.datasource.url=${EMS_PHASE3_TEST_DB_URL}")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "EMS_PHASE3_TEST_DB_URL", matches = ".+")
class EmployeeAccessAndLoginTests {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private JdbcTemplate database;
    @Value("${ems.auth.admin-username}") private String adminUsername;
    @Value("${ems.auth.admin-password}") private String adminPassword;

    @Test
    void employeeEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/employees")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/employees/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void managerCanManageEmployeeDetailsAndOnlyAdminCanSoftDelete() throws Exception {
        String admin = token(new Account(adminUsername, adminPassword));
        String manager = token(createManager(admin));

        String email = UUID.randomUUID() + "@example.invalid";
        var employee = new HashMap<String, String>(Map.of("firstName", "Asha", "lastName", "Patil",
                "designation", "Engineer", "workEmail", email, "dateOfJoining", "2025-01-01",
                "dateOfBirth", "1995-01-01", "phone", "+919876543210"));

        JsonNode created = read(write(post("/api/employees"), manager, employee).andExpect(status().isCreated()));
        long id = created.path("id").asLong();
        String employeeCode = created.path("employeeCode").asText();
        mvc.perform(get("/api/employees").param("search", email).header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].employeeCode").value(employeeCode));

        employee.put("designation", "Senior Engineer");
        write(put("/api/employees/{id}", id), manager, employee).andExpect(status().isOk());
        mvc.perform(get("/api/employees/{id}", id).header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(status().isOk()).andExpect(jsonPath("$.designation").value("Senior Engineer"));

        mvc.perform(delete("/api/employees/{id}", id).header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/employees/{id}", id).header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(status().isOk());
        mvc.perform(get("/api/admin/login-logs").header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/employees/{id}", id).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/employees/{id}", id).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/employees").param("search", email).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());

        assertThat(database.queryForObject("""
                select count(*) from employees
                where id = ? and deleted = true and deleted_by = ? and deleted_at is not null
                """, Integer.class, id, adminUsername)).isEqualTo(1);
        assertThat(database.queryForList("""
                select action from audit_logs where entity_type = 'EMPLOYEE' and entity_id = ? order by id
                """, String.class, id)).containsExactly("CREATE", "UPDATE", "DELETE");
    }

    @Test
    void fifthFailureLocksTheAccountAndLoginAttemptsArePersisted() throws Exception {
        Account manager = createManager(token(new Account(adminUsername, adminPassword)));
        Account wrongPassword = new Account(manager.username(), UUID.randomUUID().toString());
        for (int attempt = 0; attempt < 4; attempt++) {
            expectRejected(wrongPassword);
        }
        assertThat(database.queryForObject("""
                select count(*) from app_users where username = ? and failed_attempts = 4 and locked_until is null
                """, Integer.class, manager.username())).isEqualTo(1);

        expectRejected(wrongPassword);
        assertThat(database.queryForObject("""
                select count(*) from app_users u
                where u.username = ? and u.failed_attempts = 5 and u.locked_until = timestampadd(
                    MINUTE, 15, (select max(logged_at) from login_logs where user_id = u.id))
                """, Integer.class, manager.username())).isEqualTo(1);
        expectRejected(manager);

        // Move the persisted deadline into the past to exercise a fresh HTTP login without waiting.
        database.update("update app_users set locked_until = utc_timestamp(6) - interval 1 second where username = ?",
                manager.username());
        assertThat(token(manager)).startsWith("Bearer ");
        assertThat(database.queryForObject("""
                select count(*) from app_users
                where username = ? and failed_attempts = 0 and locked_until is null and last_login_at is not null
                """, Integer.class, manager.username())).isEqualTo(1);

        assertThat(database.queryForList("""
                select case when success then 'SUCCESS' else failure_reason end
                from login_logs where username = ? order by id
                """, String.class, manager.username()))
                .containsExactly("BAD_PASSWORD", "BAD_PASSWORD", "BAD_PASSWORD", "BAD_PASSWORD", "BAD_PASSWORD",
                        "ACCOUNT_LOCKED", "SUCCESS");

        Account missing = new Account("missing-" + UUID.randomUUID(), wrongPassword.password());
        expectRejected(missing);
        assertThat(database.queryForObject("""
                select count(*) from login_logs
                where username = ? and user_id is null and success = false and failure_reason = 'UNKNOWN_USER'
                """, Integer.class, missing.username())).isEqualTo(1);
    }

    private Account createManager(String admin) throws Exception {
        Account manager = new Account("manager-" + UUID.randomUUID(), UUID.randomUUID().toString());
        write(post("/api/admin/users"), admin, Map.of("username", manager.username(), "fullName", "Test Manager",
                "email", manager.username() + "@example.invalid", "role", "MANAGER", "password", manager.password()))
                .andExpect(status().isCreated());
        return manager;
    }

    private String token(Account account) throws Exception {
        return "Bearer " + read(login(account).andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty()))
                .path("token").asText();
    }

    private void expectRejected(Account account) throws Exception {
        login(account).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    private ResultActions login(Account account) throws Exception {
        return write(post("/api/auth/login"), null, Map.of("username", account.username(), "password", account.password()));
    }

    private ResultActions write(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, token);
        }
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }

    private record Account(String username, String password) {}
}
