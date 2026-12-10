package com.campus.CampusTechHub;

import com.campus.CampusTechHub.repository.UserRepository;
import com.campus.CampusTechHub.repository.WorkShopRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:campus_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "app.admin.name=Administrador de prueba",
        "app.admin.email=admin@example.test",
        "app.admin.password=LocalTestPassword123",
        "JWT_SECRET_BASE64=AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=",
        "JWT_ISSUER=campus-test",
        "JWT_AUDIENCE=campus-test-api",
        "JWT_TTL_SECONDS=1800"
})
class CampusTechHubApplicationTests {

    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired ObjectMapper json;
    @Autowired WorkShopRepository workshops;
    @Autowired UserRepository users;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    @Test
    void enforcesAuthenticationAndReturnsStandardErrors() throws Exception {
        mvc.perform(get("/api/workshops"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.path").value("/api/workshops"));
        mvc.perform(get("/api/workshops").header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        login("admin@example.test", "incorrecta")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales inválidas"));
        var admin = token("admin@example.test", "LocalTestPassword123");
        mvc.perform(get("/api/workshops/{id}", Long.MAX_VALUE).headers(bearer(admin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.path").value("/api/workshops/" + Long.MAX_VALUE));
        mvc.perform(post("/api/workshops").headers(bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("title")));
    }

    @Test
    void managesAWorkshopAndItsEnrollment() throws Exception {
        String admin = token("admin@example.test", "LocalTestPassword123");
        String user = participant(admin);
        mvc.perform(post("/api/users").headers(bearer(user)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        String path = createWorkshop(admin);
        mvc.perform(get("/api/workshops").queryParam("status", "PROGRAMADO")
                        .queryParam("category", "spring boot").headers(bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PROGRAMADO"));
        mvc.perform(post(path + "/enroll").headers(bearer(admin))).andExpect(status().isForbidden());
        mvc.perform(post(path + "/enroll").headers(bearer(user)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.enrolledAt").exists());
        mvc.perform(get(path).headers(bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSpots").value(0));
        mvc.perform(get("/api/enrollments/my").headers(bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].workshopId").exists());
        mvc.perform(get(path + "/enrollments").headers(bearer(user))).andExpect(status().isForbidden());
        mvc.perform(get(path + "/enrollments").headers(bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].role").value("USER"));
        mvc.perform(post(path + "/enroll").headers(bearer(user)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());

        mvc.perform(delete(path + "/enroll").headers(bearer(user))).andExpect(status().isNoContent());
        mvc.perform(get(path).headers(bearer(user))).andExpect(jsonPath("$.availableSpots").value(1));
        mvc.perform(put(path).headers(bearer(admin)).contentType(MediaType.APPLICATION_JSON).content(workshopJson()))
                .andExpect(status().isOk());
        mvc.perform(patch(path + "/status").headers(bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CANCELADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));
        mvc.perform(post(path + "/enroll").headers(bearer(user))).andExpect(status().isConflict());
    }

    @Test
    void concurrentRequestsCannotBothTakeTheLastSpot() throws Exception {
        String admin = token("admin@example.test", "LocalTestPassword123");
        String first = participant(admin);
        String second = participant(admin);
        String path = createWorkshop(admin);
        CountDownLatch ready = new CountDownLatch(2);

        try (var workers = Executors.newFixedThreadPool(2)) {
            var one = CompletableFuture.supplyAsync(() -> enrollWhenReady(path, first, ready), workers);
            var two = CompletableFuture.supplyAsync(() -> enrollWhenReady(path, second, ready), workers);
            var statuses = java.util.stream.Stream.of(one.get(15, TimeUnit.SECONDS), two.get(15, TimeUnit.SECONDS))
                    .sorted().toList();
            assertEquals(java.util.List.of(201, 409), statuses);
        }

        mvc.perform(get(path).headers(bearer(admin))).andExpect(jsonPath("$.availableSpots").value(0));
        mvc.perform(get(path + "/enrollments").headers(bearer(admin))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void exposesOpenApiAndAllowsFrontendPreflight() throws Exception {
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/auth/login'].post").exists())
                .andExpect(jsonPath("$.paths['/api/workshops/{workshopId}/enroll'].post").exists());
        mvc.perform(options("/api/workshops")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5500")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5500"));
    }

    private int enrollWhenReady(String path, String token, CountDownLatch ready) {
        ready.countDown();
        try {
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("No llegaron las dos solicitudes");
            }
            return mvc.perform(post(path + "/enroll").headers(bearer(token))).andReturn().getResponse().getStatus();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Test
    void keepsCancelledEnrollmentsWithoutOccupyingSpotsAndAllowsReenrollment() throws Exception {
        String admin = token("admin@example.test", "LocalTestPassword123");
        String user = participant(admin);
        String path = createWorkshop(admin);

        for (int cycle = 0; cycle < 2; cycle++) {
            mvc.perform(post(path + "/enroll").headers(bearer(user))).andExpect(status().isCreated());
            mvc.perform(delete(path + "/enroll").headers(bearer(user))).andExpect(status().isNoContent());
        }
        mvc.perform(delete(path + "/enroll").headers(bearer(user))).andExpect(status().isNotFound());
        mvc.perform(get(path + "/enrollments").headers(bearer(admin)))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/enrollments/my").headers(bearer(user)))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].cancelledAt").isNotEmpty())
                .andExpect(jsonPath("$[1].cancelledAt").isNotEmpty());
        mvc.perform(post(path + "/enroll").headers(bearer(user))).andExpect(status().isCreated());
        mvc.perform(get("/api/enrollments/my").headers(bearer(user)))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].cancelledAt").isEmpty());
    }

    @Test
    void closesEnrollmentAtTheScheduledTimeEvenWhileStillProgrammed() throws Exception {
        String admin = token("admin@example.test", "LocalTestPassword123");
        String registered = participant(admin);
        String newParticipant = participant(admin);
        String path = createWorkshop(admin);
        mvc.perform(post(path + "/enroll").headers(bearer(registered))).andExpect(status().isCreated());
        long workshopId = Long.parseLong(path.substring(path.lastIndexOf('/') + 1));
        var workshop = workshops.findById(workshopId).orElseThrow();
        workshop.updateDetails(workshop.getTitle(), workshop.getDescription(), workshop.getMentorName(),
                workshop.getCategory(), Instant.now().minusSeconds(1), 2);
        workshops.saveAndFlush(workshop);

        mvc.perform(post(path + "/enroll").headers(bearer(newParticipant))).andExpect(status().isConflict());
        mvc.perform(delete(path + "/enroll").headers(bearer(registered))).andExpect(status().isConflict());
        mvc.perform(get(path).headers(bearer(admin))).andExpect(jsonPath("$.availableSpots").value(1));
    }

    @Test
    void rejectsFractionalCapacityAndDoesNotReopenATerminalWorkshop() throws Exception {
        String admin = token("admin@example.test", "LocalTestPassword123");
        String path = createWorkshop(admin);
        String fractional = workshopJson().replace(":1}", ":1.5}");
        mvc.perform(post("/api/workshops").headers(bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(fractional)).andExpect(status().isBadRequest());
        mvc.perform(put(path).headers(bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(fractional)).andExpect(status().isBadRequest());
        for (String terminal : java.util.List.of("CANCELADO", "FINALIZADO")) {
            String statusPath = createWorkshop(admin) + "/status";
            changeWorkshopStatus(statusPath, admin, terminal).andExpect(status().isOk());
            changeWorkshopStatus(statusPath, admin, terminal).andExpect(status().isOk());
            changeWorkshopStatus(statusPath, admin, "PROGRAMADO").andExpect(status().isConflict());
        }
    }

    @Test
    void keepsAccountIdentityIndependentOfCaseAndReusedEmail() throws Exception {
        String admin = token("admin@example.test", "LocalTestPassword123");
        String email = UUID.randomUUID() + "@example.test";
        String password = "LocalParticipant123";
        createParticipant(admin, email.toUpperCase(java.util.Locale.ROOT), password)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.email").value(email));
        createParticipant(admin, email, password).andExpect(status().isConflict());
        String oldToken = token(email, password);
        users.delete(users.findByEmail(email).orElseThrow());
        createParticipant(admin, email, password).andExpect(status().isCreated());

        mvc.perform(get("/api/workshops").headers(bearer(oldToken))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/workshops").headers(bearer(token(email, password)))).andExpect(status().isOk());
    }

    private ResultActions createParticipant(String admin, String email, String password) throws Exception {
        return mvc.perform(post("/api/users").headers(bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("name", "Participante", "email", email,
                        "password", password, "role", "USER"))));
    }

    private ResultActions changeWorkshopStatus(String path, String admin, String state) throws Exception {
        return mvc.perform(patch(path).headers(bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("status", state))));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("email", email, "password", password))));
    }

    private String token(String email, String password) throws Exception {
        var result = login(email, password).andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer")).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("token").asString();
    }

    private String participant(String admin) throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String password = "LocalParticipant123";
        mvc.perform(post("/api/users").headers(bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("name", "Participante", "email", email,
                                "password", password, "role", "USER"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        return token(email, password);
    }

    private String createWorkshop(String admin) throws Exception {
        var result = mvc.perform(post("/api/workshops").headers(bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(workshopJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availableSpots").value(1))
                .andReturn();
        return java.net.URI.create(result.getResponse().getHeader(HttpHeaders.LOCATION)).getPath();
    }

    private String workshopJson() {
        return """
                {"title":"Taller de Spring","description":"Práctica","mentorName":"Ana",
                 "category":"Spring Boot","scheduledAt":"%s","maxCapacity":1}
                """.formatted(Instant.now().plusSeconds(3600));
    }

    private HttpHeaders bearer(String token) {
        var headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }
}
