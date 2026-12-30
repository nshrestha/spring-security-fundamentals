package com.souvaniksaha.spring_security_fundamentals;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SpringSecurityFundamentalsApplicationTests {
	@LocalServerPort
	int port;

	@Test
	void documentationRequiresBasicAuthentication() throws Exception {
		HttpClient client = HttpClient.newHttpClient();
		URI docsUri = URI.create("http://localhost:" + port + "/v3/api-docs");
		HttpResponse<String> anonymous = client.send(HttpRequest.newBuilder(docsUri).build(),
				HttpResponse.BodyHandlers.ofString());
		assertEquals(401, anonymous.statusCode());

		String credentials = Base64.getEncoder().encodeToString("learner:change-me".getBytes(StandardCharsets.UTF_8));
		HttpResponse<String> docs = client.send(HttpRequest.newBuilder(docsUri)
				.header("Authorization", "Basic " + credentials).build(), HttpResponse.BodyHandlers.ofString());
		assertEquals(200, docs.statusCode());
		assertTrue(docs.body().contains("\"basicAuth\""));
	}
}
