package com.dj.ems;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.dj.ems.entity.DocumentType;
import com.dj.ems.service.DocumentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1",
        "spring.datasource.url=${EMS_PHASE3_TEST_DB_URL}",
        "ems.documents.upload-directory=${EMS_PHASE3_TEST_UPLOAD_DIR}"
})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "EMS_PHASE3_TEST_DB_URL", matches = ".+")
@EnabledIfEnvironmentVariable(named = "EMS_PHASE3_TEST_UPLOAD_DIR", matches = ".+")
class PayrollAndDocumentsTests {
    private static final byte[] PDF_BYTES = "%PDF-1.4\n%%EOF\n".getBytes(US_ASCII);
    private static final Map<String, Object> INITIAL_SALARY = Map.of(
            "effectiveFrom", "2025-01-01", "basic", "50000.25", "hra", "10000",
            "deductions", "5000.10", "reason", "JOINING");

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private JdbcTemplate database;
    @Autowired private PlatformTransactionManager transactions;
    @Autowired private DocumentService documents;
    @LocalServerPort private int port;
    @Value("${ems.documents.upload-directory}") private String uploadDirectory;
    @Value("${ems.auth.admin-username}") private String adminUsername;
    @Value("${ems.auth.admin-password}") private String adminPassword;

    private String admin;
    private String manager;
    private String unique;

    @BeforeEach
    void authenticate() throws Exception {
        unique = UUID.randomUUID().toString();
        admin = login(adminUsername, adminPassword);
        String username = "manager-" + unique;
        String password = UUID.randomUUID().toString();
        write(post("/api/admin/users"), admin, Map.of("username", username, "fullName", "Test Manager",
                "email", username + "@example.invalid", "role", "MANAGER", "password", password))
                .andExpect(status().isCreated());
        manager = login(username, password);
    }

    @Test
    void salaryHistoryIsAppendOnlyAndMonthlyPayslipKeepsItsSnapshot() throws Exception {
        long employee = createEmployee(INITIAL_SALARY);
        String history = "/api/employees/" + employee + "/salary-history";
        String payslips = "/api/employees/" + employee + "/payslips";

        mvc.perform(get(history).header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.history.length()").value(1))
                .andExpect(jsonPath("$.current.net").value(55000.15));

        Map<String, Integer> january = Map.of("year", 2025, "month", 1);
        long payslip = read(write(post(payslips), manager, january).andExpect(status().isCreated())).path("id").asLong();
        write(post(payslips), manager, january).andExpect(status().isConflict());
        write(post(payslips), manager, Map.of("year", 2024, "month", 12)).andExpect(status().isConflict());

        Map<String, Object> revision = Map.of("effectiveFrom", "2025-01-15", "basic", "60000.25",
                "hra", "2000", "deductions", "1000.05", "reason", "PROMOTION");
        write(post(history), manager, revision).andExpect(status().isCreated())
                .andExpect(jsonPath("$.gross").value(62000.25)).andExpect(jsonPath("$.net").value(61000.20));
        write(post(history), manager, revision).andExpect(status().isConflict());
        write(post(history), manager, Map.of("effectiveFrom", "2025-01-16", "basic", 100,
                "deductions", 101, "reason", "OTHER")).andExpect(status().isBadRequest());
        write(post(history), manager, Map.of("effectiveFrom", "2099-01-01", "basic", 70000, "reason", "INCREMENT"))
                .andExpect(status().isCreated());

        mvc.perform(get(history).header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(jsonPath("$.history.length()").value(3))
                .andExpect(jsonPath("$.current.effectiveFrom").value("2025-01-15"));
        mvc.perform(get(payslips).header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(jsonPath("$[0].netPay").value(55000.15));
        write(post(payslips), manager, Map.of("year", 2025, "month", 2)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.netPay").value(61000.20));

        var paid = write(patch("/api/payslips/{id}/status", payslip), manager, Map.of("status", "PAID"));
        paid.andExpect(status().isOk()).andExpect(jsonPath("$.paidOn").isNotEmpty());
        write(patch("/api/payslips/{id}/status", payslip), manager, Map.of("status", "ON_HOLD"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.paidOn").isEmpty())
                .andExpect(jsonPath("$.netPay").value(55000.15));
    }

    @Test
    void documentValidationStorageStreamingAndPermissionsWorkTogether() throws Exception {
        long employee = createEmployee(null);
        String endpoint = "/api/employees/" + employee + "/documents";

        upload(endpoint, "example.exe", "application/pdf", PDF_BYTES).andExpect(status().isUnsupportedMediaType());
        upload(endpoint, "example.pdf", "image/png", PDF_BYTES).andExpect(status().isUnsupportedMediaType());
        upload(endpoint, "example.pdf", "application/pdf", "other content".getBytes(US_ASCII))
                .andExpect(status().isUnsupportedMediaType());
        upload(endpoint, "large.pdf", "application/pdf", new byte[5 * 1024 * 1024 + 1])
                .andExpect(status().isContentTooLarge());
        checkHttpUploadLimit(endpoint);

        Path rolledBackFile = new TransactionTemplate(transactions).execute(transaction -> {
            var document = documents.upload(employee, new MockMultipartFile(
                    "file", "rollback.pdf", "application/pdf", PDF_BYTES), DocumentType.RESUME, adminUsername, null);
            Path file = storedFile(document.id());
            assertThat(file).exists();
            transaction.setRollbackOnly();
            return file;
        });
        assertThat(rolledBackFile).doesNotExist();

        var uploaded = upload(endpoint, "..\\identity.pdf", "application/pdf", PDF_BYTES)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.originalFileName").value("identity.pdf"))
                .andExpect(jsonPath("$.storedFileName").doesNotExist());
        long id = read(uploaded).path("id").asLong();
        Path storedFile = storedFile(id);
        String storedName = storedFile.getFileName().toString();
        assertThat(UUID.fromString(storedName).toString()).isEqualTo(storedName);
        assertThat(Files.readAllBytes(storedFile)).containsExactly(PDF_BYTES);

        String document = "/api/documents/" + id;
        mvc.perform(get(document + "/download").header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(PDF_BYTES))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")));
        mvc.perform(patch(document + "/verify").header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(status().isOk()).andExpect(jsonPath("$.verified").value(true));
        mvc.perform(get(endpoint).header(HttpHeaders.AUTHORIZATION, manager))
                .andExpect(jsonPath("$[0].verified").value(true));
        mvc.perform(delete(document).header(HttpHeaders.AUTHORIZATION, manager)).andExpect(status().isForbidden());
        mvc.perform(delete(document).header(HttpHeaders.AUTHORIZATION, admin)).andExpect(status().isNoContent());
        assertThat(storedFile).doesNotExist();
        mvc.perform(get(document + "/download").header(HttpHeaders.AUTHORIZATION, admin)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/audit-logs").param("entityType", "DOCUMENT")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.content[?(@.entityId == " + id + ")].action",
                        containsInAnyOrder("DOC_UPLOAD", "DOC_VERIFY", "DOC_DELETE")));
    }

    private void checkHttpUploadLimit(String endpoint) throws Exception {
        String boundary = "ems-test-boundary";
        String header = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"large.pdf\""
                + "\r\nContent-Type: application/pdf\r\n\r\n";
        var body = HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofString(header),
                HttpRequest.BodyPublishers.ofByteArray(new byte[5 * 1024 * 1024 + 1]),
                HttpRequest.BodyPublishers.ofString("\r\n--" + boundary + "--\r\n"));
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + endpoint + "?docType=RESUME"))
                .header(HttpHeaders.AUTHORIZATION, manager)
                .header(HttpHeaders.CONTENT_TYPE, "multipart/form-data; boundary=" + boundary)
                .POST(body).build();
        try (var client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(413);
            assertThat(json.readTree(response.body()).path("message").asText()).isEqualTo("File must be 5 MB or smaller");
        }
    }

    private Path storedFile(long id) {
        String storedName = database.queryForObject(
                "select stored_file_name from employee_documents where id = ?", String.class, id);
        return Path.of(uploadDirectory, storedName);
    }

    private long createEmployee(Map<String, Object> initialSalary) throws Exception {
        var body = new HashMap<String, Object>();
        body.put("firstName", "Asha");
        body.put("lastName", "Patil");
        body.put("designation", "Engineer");
        body.put("workEmail", unique + "@example.invalid");
        body.put("dateOfJoining", "2025-01-01");
        body.put("dateOfBirth", "1995-01-01");
        body.put("phone", "+919876543210");
        if (initialSalary != null) {
            body.put("initialSalary", initialSalary);
        }
        return read(write(post("/api/employees"), manager, body).andExpect(status().isCreated())).path("id").asLong();
    }

    private String login(String username, String password) throws Exception {
        return "Bearer " + read(write(post("/api/auth/login"), null, Map.of("username", username, "password", password))
                .andExpect(status().isOk())).path("token").asText();
    }

    private ResultActions write(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, token);
        }
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private ResultActions upload(String endpoint, String name, String type, byte[] bytes) throws Exception {
        return mvc.perform(multipart(endpoint).file(new MockMultipartFile("file", name, type, bytes))
                .param("docType", "RESUME").header(HttpHeaders.AUTHORIZATION, manager));
    }

    private JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }
}
