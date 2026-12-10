package com.dharmesh.invoice;

import static org.assertj.core.api.Assertions.assertThat;

import com.dharmesh.invoice.support.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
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
  void sensitiveActuatorEndpointsAreNotExposed() {
    assertThat(mvc.get().uri("/actuator/env")).hasStatus(HttpStatus.NOT_FOUND);
  }
}
