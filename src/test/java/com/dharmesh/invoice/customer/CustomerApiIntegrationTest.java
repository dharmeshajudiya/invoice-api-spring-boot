package com.dharmesh.invoice.customer;

import static com.dharmesh.invoice.support.TestJwt.admin;
import static org.assertj.core.api.Assertions.assertThat;

import com.dharmesh.invoice.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Full HTTP-to-database round trip for the customer API on PostgreSQL. */
@IntegrationTest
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

    assertThat(mvc.get().uri(location).with(admin()))
        .hasStatus(HttpStatus.OK)
        .bodyJson()
        .extractingPath("$.billingAddress.countryCode")
        .isEqualTo("NL");

    MvcTestResult updated =
        mvc.put()
            .uri(location)
            .with(admin())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body("Globex International", "ap@globex.test"))
            .exchange();
    assertThat(updated).hasStatus(HttpStatus.OK);
    assertThat(updated).bodyJson().extractingPath("$.name").isEqualTo("Globex International");
    assertThat(updated).bodyJson().extractingPath("$.version").asNumber().isEqualTo(1);

    assertThat(mvc.delete().uri(location).with(admin())).hasStatus(HttpStatus.NO_CONTENT);
    assertThat(mvc.get().uri(location).with(admin())).hasStatus(HttpStatus.NOT_FOUND);
  }

  @Test
  void searchesByNameCaseInsensitivelyWithPagingAndSorting() {
    create("Initech", "a@initech.test");
    create("Initrode", "b@initrode.test");
    create("Umbrella", "c@umbrella.test");

    MvcTestResult result =
        mvc.get().uri("/api/v1/customers?name=INIT&sort=name,desc&size=1").with(admin()).exchange();

    assertThat(result).hasStatus(HttpStatus.OK);
    assertThat(result).bodyJson().extractingPath("$.content[0].name").isEqualTo("Initrode");
    assertThat(result).bodyJson().extractingPath("$.page.totalElements").asNumber().isEqualTo(2);
    assertThat(result).bodyJson().extractingPath("$.page.totalPages").asNumber().isEqualTo(2);
  }

  @Test
  void unknownSortPropertyReturns400() {
    assertThat(mvc.get().uri("/api/v1/customers?sort=doesNotExist").with(admin()))
        .hasStatus(HttpStatus.BAD_REQUEST)
        .bodyJson()
        .extractingPath("$.title")
        .isEqualTo("Invalid sort property");
  }

  private MvcTestResult create(String name, String email) {
    return mvc.post()
        .uri("/api/v1/customers")
        .with(admin())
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
