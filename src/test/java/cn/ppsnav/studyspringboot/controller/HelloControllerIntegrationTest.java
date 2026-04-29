package cn.ppsnav.studyspringboot.controller;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class HelloControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Test
    public void testSayHello() {
        RestClient restClient = RestClient.create();
        ResponseEntity<String> response = restClient.get()
                .uri("http://localhost:" + port + "/api/hello")
                .retrieve()
                .toEntity(String.class);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("Hello, World!", response.getBody());
    }
}
