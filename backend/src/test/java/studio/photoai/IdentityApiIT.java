package studio.photoai;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.Date;
import java.util.stream.Stream;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class IdentityApiIT {
    static final UUID A = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
    static final UUID B = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb");
    static final String PASSWORD = UUID.randomUUID().toString();
    static final PostgreSQLContainer<?> DB = new PostgreSQLContainer<>("postgres:17.7-alpine");
    static final RSAKey KEY;
    static final HttpServer JWKS;
    static final String ISSUER = "http://127.0.0.1:19999/auth/v1";
    static {
        try {
            KEY = new RSAKeyGenerator(2048).keyID("test-key").generate();
            JWKS = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
            JWKS.createContext("/jwks",exchange -> {
                byte[] body = new JWKSet(KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type","application/json");
                exchange.sendResponseHeaders(200,body.length);
                try(var out=exchange.getResponseBody()) {out.write(body);}
            });
            JWKS.start();
            DB.start();
            try(var admin=DriverManager.getConnection(DB.getJdbcUrl(),DB.getUsername(),DB.getPassword()); var statement=admin.createStatement()) {
                // Minimal auth schema fixture only; real GoTrue lifecycle is smoke-tested separately.
                statement.execute("create role anon; create role authenticated; create schema auth; create table auth.users(id uuid primary key)");
                try(var paths=Files.list(Path.of("../supabase/migrations"))) {
                    for(var migration:paths.filter(p->p.toString().endsWith(".sql")).sorted().toList()) {
                        statement.execute(Files.readString(migration));
                    }
                }
                statement.execute("create role test_runtime login inherit password '"+PASSWORD+"'; grant photoai_runtime to test_runtime");
                statement.execute("insert into auth.users values ('"+A+"'),('"+B+"')");
                statement.execute("insert into app.photographer_profiles(id) values ('"+A+"'),('"+B+"')");
            }
        } catch(Exception error) { throw new ExceptionInInitializerError(error); }
    }
    @DynamicPropertySource static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",DB::getJdbcUrl);
        r.add("spring.datasource.username",()->"test_runtime");
        r.add("spring.datasource.password",()->PASSWORD);
        r.add("spring.datasource.hikari.maximum-pool-size",()->1);
        r.add("photoai.auth.issuer",()->ISSUER);
        r.add("photoai.auth.jwks-uri",()->"http://127.0.0.1:"+JWKS.getAddress().getPort()+"/jwks");
        r.add("photoai.auth.audience",()->"authenticated");
        r.add("springdoc.api-docs.enabled",()->true);
    }
    @Autowired MockMvc api;
    @Autowired com.fasterxml.jackson.databind.ObjectMapper json;
    static JWTClaimsSet.Builder claims(UUID user) {
        return new JWTClaimsSet.Builder().subject(user.toString()).issuer(ISSUER).audience("authenticated")
            .issueTime(Date.from(Instant.now().minusSeconds(1))).expirationTime(Date.from(Instant.now().plusSeconds(300))).claim("role","authenticated");
    }
    static String sign(JWTClaimsSet.Builder claims,RSAKey key) throws Exception {
        var token=new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KEY.getKeyID()).build(),claims.build());
        token.sign(new RSASSASigner(key));
        return token.serialize();
    }
    String bearer(UUID user) throws Exception {return "Bearer "+sign(claims(user),KEY);}
    @Test void protectsDomainButHealthIsPublic() throws Exception {
        api.perform(get("/api/v1/photographers/me")).andExpect(status().isUnauthorized());
        api.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.details").doesNotExist());
    }
    static Stream<String> badTokens() throws Exception {
        return Stream.of(
            sign(claims(A).issuer("https://other.invalid"),KEY),
            sign(claims(A).audience("other"),KEY),
            sign(claims(A).expirationTime(Date.from(Instant.now().minusSeconds(120))),KEY),
            sign(claims(A).expirationTime(null),KEY),
            sign(claims(A).subject("not-a-uuid"),KEY),
            sign(claims(A).claim("role","service_role"),KEY),
            sign(claims(A).audience((String)null),KEY),
            sign(claims(A).issueTime(Date.from(Instant.now().plusSeconds(300))),KEY),
            sign(claims(A),new RSAKeyGenerator(2048).generate()));
    }
    @ParameterizedTest @MethodSource("badTokens")
    void rejectsAdversarialTokens(String token) throws Exception {
        api.perform(get("/api/v1/photographers/me").header("Authorization","Bearer "+token))
            .andExpect(status().isUnauthorized());
    }
    @Test void profilesAreOwnedAndDtosAreClosed() throws Exception {
        api.perform(patch("/api/v1/photographers/me").header("Authorization",bearer(A))
            .contentType("application/json").content("{\"displayName\":\"Alice\",\"businessName\":\"Studio A\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(A.toString()));
        api.perform(get("/api/v1/photographers/me").header("Authorization",bearer(B)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(B.toString()))
            .andExpect(jsonPath("$.displayName").value(""));
        api.perform(patch("/api/v1/photographers/me").header("Authorization",bearer(A))
            .contentType("application/json").content("{\"displayName\":\"Attack\",\"businessName\":\"\",\"id\":\""+B+"\"}"))
            .andExpect(status().isBadRequest());
        api.perform(patch("/api/v1/photographers/me").header("Authorization",bearer(A))
            .contentType("application/json").content("{\"displayName\":\" \",\"businessName\":\"\"}"))
            .andExpect(status().isBadRequest());
        api.perform(get("/api/v1/photographers/"+B).header("Authorization",bearer(A))).andExpect(status().isNotFound());
    }
    @Test void settingsAreIsolatedAndAudited() throws Exception {
        api.perform(patch("/api/v1/settings").header("Authorization",bearer(A)).contentType("application/json")
            .content("{\"theme\":\"LIGHT\",\"performanceProfile\":\"BALANCED\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.theme").value("LIGHT"));
        api.perform(get("/api/v1/settings").header("Authorization",bearer(B)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.theme").value("DARK"));
        api.perform(patch("/api/v1/settings").header("Authorization",bearer(A)).contentType("application/json")
            .content("{\"theme\":\"LIGHT\",\"performanceProfile\":\"BALANCED\",\"path\":\"C:/private\"}"))
            .andExpect(status().isBadRequest());
        try(var admin=DriverManager.getConnection(DB.getJdbcUrl(),DB.getUsername(),DB.getPassword());
            var statement=admin.createStatement(); var rows=statement.executeQuery("select count(*) from app.audit_logs where owner_id='"+A+"' and action='settings.updated'")) {
            rows.next(); assertThat(rows.getInt(1)).isEqualTo(1);
        }
    }
    @Test void rlsSurvivesConnectionReuseAndCannotChangeOwnership() throws Exception {
        try(var connection=DriverManager.getConnection(DB.getJdbcUrl(),"test_runtime",PASSWORD)) {
            connection.setAutoCommit(false);
            try(var statement=connection.createStatement()) {
                statement.execute("select set_config('app.owner_id','"+A+"',true)");
                try(var rows=statement.executeQuery("select id from app.photographer_profiles")) {
                    assertThat(rows.next()).isTrue(); assertThat(rows.getObject(1,UUID.class)).isEqualTo(A); assertThat(rows.next()).isFalse();
                }
                assertThat(statement.executeUpdate("update app.photographer_profiles set display_name='Cross' where id='"+B+"'")).isZero();
                connection.commit();
                try(var rows=statement.executeQuery("select count(*) from app.photographer_profiles")) {
                    rows.next(); assertThat(rows.getInt(1)).isZero();
                }
                connection.commit();
                statement.execute("select set_config('app.owner_id','"+B+"',true)");
                try(var rows=statement.executeQuery("select id from app.photographer_profiles")) {
                    assertThat(rows.next()).isTrue(); assertThat(rows.getObject(1,UUID.class)).isEqualTo(B); assertThat(rows.next()).isFalse();
                }
                connection.rollback();
                assertThatThrownBy(()->statement.execute("create table app.forbidden(id int)")).isInstanceOf(SQLException.class);
            }
        }
    }
    @Test void openApiHasBearerAndProfileContract() throws Exception {
        api.perform(get("/v3/api-docs").header("Authorization",bearer(A)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
            .andExpect(jsonPath("$.paths['/api/v1/photographers/me'].patch").exists());
    }
    private String projectBody(String name) throws Exception {
        return json.writeValueAsString(Map.of("name",name,"description","Test project","category","Corridas","eventDate","2026-12-25"));
    }
    private com.fasterxml.jackson.databind.JsonNode createProject(UUID user,String name) throws Exception {
        var result=api.perform(post("/api/v1/projects").header("Authorization",bearer(user)).contentType("application/json").content(projectBody(name)))
            .andExpect(status().isCreated()).andExpect(header().string("ETag","\"0\"")).andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }
    @Test void projectsHaveOwnedLifecycleAndOptimisticRevision() throws Exception {
        var project=createProject(A,"Night race");String id=project.get("id").asText();
        api.perform(get("/api/v1/projects/"+id).header("Authorization",bearer(B))).andExpect(status().isNotFound());
        api.perform(patch("/api/v1/projects/"+id).header("Authorization",bearer(A)).header("If-Match","\"0\"")
            .contentType("application/json").content(projectBody("Updated race")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.revision").value(1));
        api.perform(patch("/api/v1/projects/"+id).header("Authorization",bearer(A)).header("If-Match","\"0\"")
            .contentType("application/json").content(projectBody("Stale edit"))).andExpect(status().isPreconditionFailed());
        api.perform(post("/api/v1/projects/"+id+"/archive").header("Authorization",bearer(A)).header("If-Match","\"1\"")
            .contentType("application/json").content("{\"archived\":true}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"));
        var duplicate=api.perform(post("/api/v1/projects/"+id+"/duplicate").header("Authorization",bearer(A)).header("If-Match","\"2\"")
            .contentType("application/json").content("{\"name\":\"Independent copy\"}"))
            .andExpect(status().isCreated()).andReturn();
        String copyId=json.readTree(duplicate.getResponse().getContentAsString()).get("id").asText();
        assertThat(copyId).isNotEqualTo(id);
        api.perform(delete("/api/v1/projects/"+copyId).header("Authorization",bearer(A)).header("If-Match","\"0\""))
            .andExpect(status().isNoContent());
        api.perform(get("/api/v1/projects/"+copyId).header("Authorization",bearer(A))).andExpect(status().isNotFound());
        api.perform(post("/api/v1/projects/"+id+"/archive").header("Authorization",bearer(A)).header("If-Match","\"2\"")
            .contentType("application/json").content("{\"archived\":false}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
    }
    @Test void projectPagesAreStableAndDoNotExposePaths() throws Exception {
        createProject(A,"Page one");createProject(A,"Page two");
        var first=api.perform(get("/api/v1/projects?limit=1").header("Authorization",bearer(A))).andExpect(status().isOk()).andReturn();
        var firstPage=json.readTree(first.getResponse().getContentAsString());
        var second=api.perform(get("/api/v1/projects").param("limit","1").param("cursor",firstPage.get("nextCursor").asText())
            .header("Authorization",bearer(A))).andExpect(status().isOk()).andReturn();
        assertThat(json.readTree(second.getResponse().getContentAsString()).get("items").get(0).get("id").asText())
            .isNotEqualTo(firstPage.get("items").get(0).get("id").asText());
        api.perform(post("/api/v1/projects").header("Authorization",bearer(A)).contentType("application/json")
            .content("{\"name\":\"Unsafe\",\"category\":\"Test\",\"sourceRef\":\"C:/private/photos\"}"))
            .andExpect(status().isBadRequest());
        api.perform(get("/api/v1/projects?limit=1001").header("Authorization",bearer(A))).andExpect(status().isBadRequest());
    }
    @Test void workspaceMetricsAndNotificationsAreRealAndOwned() throws Exception {
        var before=api.perform(get("/api/v1/dashboard").header("Authorization",bearer(A))).andExpect(status().isOk()).andReturn();
        long count=json.readTree(before.getResponse().getContentAsString()).get("projects").asLong();
        createProject(A,"Metric project");
        api.perform(get("/api/v1/dashboard").header("Authorization",bearer(A)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.projects").value(count+1))
            .andExpect(jsonPath("$.averageProcessingSeconds").isEmpty()).andExpect(jsonPath("$.externalAiUsage").isEmpty());
        var notices=api.perform(get("/api/v1/notifications").header("Authorization",bearer(A))).andExpect(status().isOk()).andReturn();
        String notice=json.readTree(notices.getResponse().getContentAsString()).get(0).get("id").asText();
        api.perform(patch("/api/v1/notifications/"+notice).header("Authorization",bearer(B)).contentType("application/json").content("{\"read\":true}"))
            .andExpect(status().isNotFound());
        api.perform(patch("/api/v1/notifications/"+notice).header("Authorization",bearer(A)).contentType("application/json").content("{\"read\":true}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.read").value(true));
        try(var connection=DriverManager.getConnection(DB.getJdbcUrl(),"test_runtime",PASSWORD);var statement=connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.execute("select set_config('app.owner_id','"+B+"',true)");
            try(var rows=statement.executeQuery("select count(*) from app.projects where owner_id='"+A+"'")) {
                rows.next();assertThat(rows.getLong(1)).isZero();
            }
            connection.rollback();
        }
    }
    @AfterAll static void stop() {JWKS.stop(0);DB.stop();}
}

