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
class ConfigServerEncryptionIT {

  @Autowired
  private TestRestTemplate restTemplate;

  @Test
  void testEncryptValue() {
    ResponseEntity<String> response = restTemplate
        .withBasicAuth("config-client", "test-password")
        .postForEntity("/encrypt", "my-secret-value", String.class);
    assertThat(response.getStatusCode())
        .as("Encrypt endpoint should return 200")
        .isEqualTo(HttpStatus.OK);
    assertThat(response.getBody())
        .as("Encrypted value should not be blank")
        .isNotBlank();
    assertThat(response.getBody())
        .as("Encrypted value should differ from original")
        .isNotEqualTo("my-secret-value");
  }

  @Test
  void testDecryptValue() {
    ResponseEntity<String> encryptResponse = restTemplate
        .withBasicAuth("config-client", "test-password")
        .postForEntity("/encrypt", "my-secret-value", String.class);
    String encrypted = encryptResponse.getBody();

    ResponseEntity<String> decryptResponse = restTemplate
        .withBasicAuth("config-client", "test-password")
        .postForEntity("/decrypt", encrypted, String.class);
    assertThat(decryptResponse.getStatusCode())
        .as("Decrypt endpoint should return 200")
        .isEqualTo(HttpStatus.OK);
    assertThat(decryptResponse.getBody())
        .as("Decrypted value should match original")
        .isEqualTo("my-secret-value");
  }

  @Test
  void testRequireAuthForEncrypt() {
    ResponseEntity<String> response = restTemplate
        .postForEntity("/encrypt", "my-secret-value", String.class);
    assertThat(response.getStatusCode())
        .as("Encrypt endpoint should require authentication")
        .isEqualTo(HttpStatus.UNAUTHORIZED);
  }
}
