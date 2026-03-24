package com.gestorfinanzas.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
  webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
  properties = {
    "spring.profiles.active=native,test",
    "spring.cloud.config.server.native.search-locations=classpath:/configurations",
    "encrypt.key=test-encrypt-key-minimum-32-characters"
  }
)
class ConfigServerApplicationIT {

  @Autowired
  private TestRestTemplate restTemplate;

  @Test
  void testContextLoads() {
    assertThat(restTemplate)
        .as("Spring context should inject RestTemplate")
        .isNotNull();
  }

  @Test
  void testRequireAuthenticationForConfig() {
    ResponseEntity<String> response = restTemplate
        .getForEntity("/application/default", String.class);
    assertThat(response.getStatusCode())
        .as("Config endpoint should require authentication")
        .isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  @Test
  void testAllowAuthenticatedAccessToConfig() {
    ResponseEntity<String> response = restTemplate
        .withBasicAuth("config-client", "test-password")
        .getForEntity("/application/default", String.class);
    assertThat(response.getStatusCode())
        .as("Config endpoint should be accessible with valid credentials")
        .isEqualTo(HttpStatus.OK);
  }
}
