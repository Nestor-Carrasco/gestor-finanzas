package com.gestorfinanzas.eureka;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@org.springframework.test.context.ActiveProfiles("test")
class EurekaServerApplicationIT {

  @Autowired
  private TestRestTemplate restTemplate;

  @Test
  void testContextLoads() {
    assertThat(restTemplate)
        .as("Spring context should inject RestTemplate")
        .isNotNull();
  }

  @Test
  void testRequireAuthenticationForEurekaDashboard() {
    ResponseEntity<String> response = restTemplate.getForEntity("/", String.class);
    assertThat(response.getStatusCode())
        .as("Eureka dashboard should require authentication")
        .isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  @Test
  void testAllowAuthenticatedAccessToEurekaDashboard() {
    ResponseEntity<String> response = restTemplate
        .withBasicAuth("eureka-admin", "test-password")
        .getForEntity("/", String.class);
    assertThat(response.getStatusCode())
        .as("Eureka dashboard should be accessible with valid credentials")
        .isEqualTo(HttpStatus.OK);
  }

  @Test
  void testExposeAppsEndpointWithAuth() {
    ResponseEntity<String> response = restTemplate
        .withBasicAuth("eureka-admin", "test-password")
        .getForEntity("/eureka/apps", String.class);
    assertThat(response.getStatusCode())
        .as("Eureka apps endpoint should be accessible with valid credentials")
        .isEqualTo(HttpStatus.OK);
  }
}
