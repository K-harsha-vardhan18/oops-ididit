package com.emergency.dispatch.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Uses a real server, because compression happens there, and stand-in pages from src/test/resources/test-pages. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = "spring.web.resources.static-locations=classpath:/test-pages/")
@ExtendWith(OutputCaptureExtension.class)
class PagesTest {

    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final String TOKEN = "k3J-x_Yz0123456789abc-";

    @LocalServerPort private int port;

    @ParameterizedTest
    @ValueSource(strings = {"/", "/index.html", "/r/" + TOKEN, "/v/" + TOKEN, "/a/" + TOKEN, "/r/" + TOKEN + "?lang=hi",
            "/accident", "/dispatcher", "/dispatcher/", "/dispatcher/incidents/1", "/dispatcher/sms",
            "/admin/volunteers", "/apiary"})
    void pageAddressesOpenDirectly(String path) throws Exception {
        HttpResponse<String> reply = get(path);
        assertEquals(200, reply.statusCode());
        assertTrue(reply.body().contains("Test page"));
        assertTrue(header(reply, "Content-Type").startsWith("text/html"));
        assertEquals("no-cache", header(reply, "Cache-Control"));
        assertEquals("strict-origin", header(reply, "Referrer-Policy"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api", "/api/", "/api/nothing", "/api/nothing/here.js", "/api/reporter/" + TOKEN,
            "/assets", "/assets/", "/assets/old-abc123.js", "/assets/no-extension", "/audio/missing.mp3",
            "/audio/missing", "/missing.png", "/r/missing.js", "/robots.txt"})
    void unknownApiPathsAndMissingFilesAreNotPages(String path) throws Exception {
        HttpResponse<String> reply = get(path);
        assertEquals(404, reply.statusCode());
        assertEquals(404, new ObjectMapper().readTree(reply.body()).get("status").asInt());
        assertEquals("strict-origin", header(reply, "Referrer-Policy"));
        assertFalse(header(reply, "Cache-Control").contains("immutable"));
    }

    @Test
    void filesWithAHashInTheirNameAreKeptAndOthersAreChecked() throws Exception {
        HttpResponse<String> script = get("/assets/app-abc123.js");
        assertEquals(200, script.statusCode());
        assertEquals("max-age=31536000, public, immutable", header(script, "Cache-Control"));
        for (String path : new String[]{"/sw.js", "/audio/test.mp3"}) {
            HttpResponse<String> reply = get(path);
            assertEquals(200, reply.statusCode(), path);
            assertEquals("no-cache", header(reply, "Cache-Control"), path);
            assertFalse(reply.body().contains("Test page"), path);
        }
        assertEquals("text/javascript", header(get("/sw.js"), "Content-Type"));
        assertEquals("text/plain;charset=UTF-8", header(get("/licences.txt"), "Content-Type"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/assets/app-abc123.js", "/assets/app-abc123.css", "/api/public/map"})
    void scriptsStylesAndDataAreCompressed(String path) throws Exception {
        assertEquals("gzip", header(send(request(path).header("Accept-Encoding", "gzip")), "Content-Encoding"));
        assertEquals("", header(get(path), "Content-Encoding"));
    }

    @Test
    void onlyReadingAPageIsAllowed() throws Exception {
        assertEquals(405, send(request("/accident").POST(HttpRequest.BodyPublishers.noBody())).statusCode());
        assertEquals(404, send(request("/api/nothing").POST(HttpRequest.BodyPublishers.noBody())).statusCode());
    }

    @Test
    void tokensInAddressesAreNotLogged(CapturedOutput output) throws Exception {
        get("/r/" + TOKEN);
        get("/r/" + TOKEN + ".js");
        get("/api/reporter/" + TOKEN);
        get("/api/nothing/" + TOKEN);
        send(request("/api/nothing/" + TOKEN).header("Accept", "audio/mpeg"));
        send(request("/r/" + TOKEN).POST(HttpRequest.BodyPublishers.noBody()));
        assertFalse(output.getAll().contains(TOKEN));
    }

    private HttpResponse<String> get(String path) throws Exception {
        return send(request(path));
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private static HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String header(HttpResponse<String> reply, String name) {
        return reply.headers().firstValue(name).orElse("");
    }
}
