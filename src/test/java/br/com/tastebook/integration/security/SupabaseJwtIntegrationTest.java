package br.com.tastebook.integration.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.tastebook.support.IntegrationTest;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
@AutoConfigureMockMvc
class SupabaseJwtIntegrationTest {

    private static final String JWKS_PATH = "/auth/v1/.well-known/jwks.json";
    private static final ECKey SUPABASE_KEY = newEs256Key("supabase-key");
    private static final HttpServer JWKS_SERVER = startJwksServer();
    private static final String ISSUER = baseUrl() + "/auth/v1";

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void supabaseJwtProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> ISSUER);
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", () -> baseUrl() + JWKS_PATH);
    }

    @AfterAll
    static void stopJwksServer() {
        JWKS_SERVER.stop(0);
    }

    @Test
    void es256TokenSignedBySupabaseKeyIsAccepted() throws Exception {
        callProtectedRoute(token(SUPABASE_KEY, ISSUER, "authenticated"))
                .andExpect(status().isOk());
    }

    @Test
    void tokenWithWrongAudienceIsRejected() throws Exception {
        callProtectedRoute(token(SUPABASE_KEY, ISSUER, "anon"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFromAnotherIssuerIsRejected() throws Exception {
        callProtectedRoute(token(SUPABASE_KEY, "https://outro.supabase.co/auth/v1", "authenticated"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedByUnknownKeyIsRejected() throws Exception {
        callProtectedRoute(token(newEs256Key("supabase-key"), ISSUER, "authenticated"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions callProtectedRoute(String token) throws Exception {
        return mockMvc.perform(get("/api/profiles/username-availability")
                .param("username", "livre")
                .header("Authorization", "Bearer " + token));
    }

    private static String token(ECKey key, String issuer, String audience) throws JOSEException {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject(UUID.randomUUID().toString())
                .audience(audience)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(300)))
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.ES256).keyID(key.getKeyID()).build(), claims);
        jwt.sign(new ECDSASigner(key));
        return jwt.serialize();
    }

    private static ECKey newEs256Key(String keyId) {
        try {
            return new ECKeyGenerator(Curve.P_256).keyID(keyId).generate();
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static HttpServer startJwksServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            byte[] body = new JWKSet(SUPABASE_KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            server.createContext(JWKS_PATH, exchange -> {
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String baseUrl() {
        return "http://127.0.0.1:" + JWKS_SERVER.getAddress().getPort();
    }

}
