package com.dharmesh.invoice;

import static com.dharmesh.invoice.support.TestJwt.accountant;
import static com.dharmesh.invoice.support.TestJwt.admin;
import static org.assertj.core.api.Assertions.assertThat;

import com.dharmesh.invoice.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@IntegrationTest
class InvoiceApiApplicationTests {

  @Autowired private MockMvcTester mvc;

  @Test
  void healthEndpointReportsUp() {
    assertThat(mvc.get().uri("/actuator/health"))
        .hasStatus(HttpStatus.OK)
        .bodyJson()
        .extractingPath("$.status")
        .isEqualTo("UP");
  }

  @Test
  void sensitiveActuatorEndpointsAreNotExposedEvenToAdmins() {
    assertThat(mvc.get().uri("/actuator/env").with(admin())).hasStatus(HttpStatus.NOT_FOUND);
  }

  @Test
  void metricsRequireAdminRole() {
    assertThat(mvc.get().uri("/actuator/metrics")).hasStatus(HttpStatus.UNAUTHORIZED);
    assertThat(mvc.get().uri("/actuator/metrics").with(accountant()))
        .hasStatus(HttpStatus.FORBIDDEN);
    assertThat(mvc.get().uri("/actuator/metrics").with(admin())).hasStatus(HttpStatus.OK);
  }

  @Test
  void openApiDocumentAndSwaggerUiArePublic() {
    assertThat(mvc.get().uri("/v3/api-docs"))
        .hasStatus(HttpStatus.OK)
        .bodyJson()
        .extractingPath("$.components.securitySchemes.bearerAuth.scheme")
        .isEqualTo("bearer");
    assertThat(mvc.get().uri("/swagger-ui/index.html")).hasStatus(HttpStatus.OK);
  }
}
