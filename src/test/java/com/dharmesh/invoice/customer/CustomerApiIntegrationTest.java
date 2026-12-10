package com.dharmesh.invoice.customer;

import static org.assertj.core.api.Assertions.assertThat;

import com.dharmesh.invoice.support.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Full HTTP-to-database round trip for the customer API on PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CustomerApiIntegrationTest {

  @Autowired private MockMvcTester mvc;
  @Autowired private CustomerRepository repository;

  @BeforeEach
  void cleanDatabase() {
    repository.deleteAll();
  }

  @Test
  void customerCrudLifecycle() {
    MvcTestResult created = create("Globex Corporation", "ap@globex.test");
    assertThat(created).hasStatus(HttpStatus.CREATED);
    String location = created.getResponse().getHeader("Location");
    assertThat(location).isNotNull();

    assertThat(mvc.get().uri(location))
        .hasStatus(HttpStatus.OK)
        .bodyJson()
        .extractingPath("$.billingAddress.countryCode")
        .isEqualTo("NL");

    MvcTestResult updated =
        mvc.put()
            .uri(location)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body("Globex International", "ap@globex.test"))
            .exchange();
    assertThat(updated).hasStatus(HttpStatus.OK);
    assertThat(updated).bodyJson().extractingPath("$.name").isEqualTo("Globex International");
    assertThat(updated).bodyJson().extractingPath("$.version").asNumber().isEqualTo(1);

    assertThat(mvc.delete().uri(location)).hasStatus(HttpStatus.NO_CONTENT);
    assertThat(mvc.get().uri(location)).hasStatus(HttpStatus.NOT_FOUND);
  }

  @Test
  void searchesByNameCaseInsensitivelyWithPagingAndSorting() {
    create("Initech", "a@initech.test");
    create("Initrode", "b@initrode.test");
    create("Umbrella", "c@umbrella.test");

    MvcTestResult result =
        mvc.get().uri("/api/v1/customers?name=INIT&sort=name,desc&size=1").exchange();

    assertThat(result).hasStatus(HttpStatus.OK);
    assertThat(result).bodyJson().extractingPath("$.content[0].name").isEqualTo("Initrode");
    assertThat(result).bodyJson().extractingPath("$.page.totalElements").asNumber().isEqualTo(2);
    assertThat(result).bodyJson().extractingPath("$.page.totalPages").asNumber().isEqualTo(2);
  }

  @Test
  void unknownSortPropertyReturns400() {
    assertThat(mvc.get().uri("/api/v1/customers?sort=doesNotExist"))
        .hasStatus(HttpStatus.BAD_REQUEST)
        .bodyJson()
        .extractingPath("$.title")
        .isEqualTo("Invalid sort property");
  }

  private MvcTestResult create(String name, String email) {
    return mvc.post()
        .uri("/api/v1/customers")
        .contentType(MediaType.APPLICATION_JSON)
        .content(body(name, email))
        .exchange();
  }

  private static String body(String name, String email) {
    return """
    {
      "name": "%s",
      "email": "%s",
      "billingAddress": { "line1": "Damrak 1", "city": "Amsterdam", "countryCode": "NL" },
      "currency": "EUR"
    }
    """
        .formatted(name, email);
  }
}
