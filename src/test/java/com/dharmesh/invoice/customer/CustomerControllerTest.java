package com.dharmesh.invoice.customer;

import static com.dharmesh.invoice.support.TestJwt.accountant;
import static com.dharmesh.invoice.support.TestJwt.admin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.dharmesh.invoice.common.exception.ResourceNotFoundException;
import com.dharmesh.invoice.support.WebMvcSliceTest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcSliceTest(CustomerController.class)
class CustomerControllerTest {

  private static final String VALID_BODY =
      """
      {
        "name": "Acme B.V.",
        "email": "billing@acme.test",
        "taxId": "NL123",
        "billingAddress": {
          "line1": "Damrak 1", "city": "Amsterdam", "postalCode": "1012 LG", "countryCode": "NL"
        },
        "currency": "EUR"
      }
      """;

  @Autowired private MockMvcTester mvc;
  @MockitoBean private CustomerService service;

  @Test
  void createReturns201WithLocationAndBody() {
    when(service.create(any())).thenReturn(CustomerFixtures.response(42));

    var result =
        mvc.post()
            .uri("/api/v1/customers")
            .with(accountant())
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_BODY)
            .exchange();

    assertThat(result)
        .hasStatus(HttpStatus.CREATED)
        .hasHeader("Location", "http://localhost/api/v1/customers/42");
    assertThat(result).bodyJson().extractingPath("$.id").asNumber().isEqualTo(42);
    assertThat(result).bodyJson().extractingPath("$.currency").isEqualTo("EUR");
  }

  @Test
  void createWithInvalidFieldsReturnsProblemDetailListingEachViolation() {
    String body =
        """
        {
          "name": " ",
          "email": "not-an-email",
          "billingAddress": { "line1": "Damrak 1", "city": "Amsterdam", "countryCode": "XX" },
          "currency": "EURO"
        }
        """;

    var result =
        mvc.post()
            .uri("/api/v1/customers")
            .with(accountant())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body)
            .exchange();

    assertThat(result)
        .hasStatus(HttpStatus.BAD_REQUEST)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Validation failed");
    assertThat(result)
        .bodyJson()
        .extractingPath("$.errors[*].field")
        .asArray()
        .containsExactlyInAnyOrder("billingAddress.countryCode", "currency", "email", "name");
    verifyNoInteractions(service);
  }

  @Test
  void createWithMissingAddressReturns400() {
    String body =
        """
        { "name": "Acme", "email": "a@acme.test", "currency": "EUR" }
        """;

    assertThat(
            mvc.post()
                .uri("/api/v1/customers")
                .with(accountant())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .hasStatus(HttpStatus.BAD_REQUEST)
        .bodyJson()
        .extractingPath("$.errors[0].field")
        .isEqualTo("billingAddress");
  }

  @Test
  void malformedJsonReturns400ProblemDetail() {
    assertThat(
            mvc.post()
                .uri("/api/v1/customers")
                .with(accountant())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ not json"))
        .hasStatus(HttpStatus.BAD_REQUEST)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
  }

  @Test
  void getUnknownCustomerReturns404ProblemDetail() {
    when(service.get(99)).thenThrow(new ResourceNotFoundException("Customer", 99));

    var result = mvc.get().uri("/api/v1/customers/99").with(accountant()).exchange();

    assertThat(result)
        .hasStatus(HttpStatus.NOT_FOUND)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    assertThat(result).bodyJson().extractingPath("$.status").asNumber().isEqualTo(404);
    assertThat(result)
        .bodyJson()
        .extractingPath("$.detail")
        .isEqualTo("Customer with id 99 was not found");
    assertThat(result).bodyJson().extractingPath("$.instance").isEqualTo("/api/v1/customers/99");
  }

  @Test
  void listReturnsStablePageEnvelopeWithDefaultSortByName() {
    Pageable expected = PageRequest.of(0, 20, Sort.by("name"));
    when(service.search(isNull(), eq(expected)))
        .thenReturn(new PageImpl<>(List.of(CustomerFixtures.response(1)), expected, 1));

    var result = mvc.get().uri("/api/v1/customers").with(accountant()).exchange();

    assertThat(result).hasStatus(HttpStatus.OK);
    assertThat(result).bodyJson().extractingPath("$.content[0].name").isEqualTo("Acme B.V.");
    assertThat(result).bodyJson().extractingPath("$.page.totalElements").asNumber().isEqualTo(1);
    assertThat(result).bodyJson().extractingPath("$.page.size").asNumber().isEqualTo(20);
  }

  @Test
  void listPassesSearchTermAndCapsPageSize() {
    when(service.search(eq("acme"), any())).thenReturn(new PageImpl<>(List.of()));

    assertThat(
            mvc.get()
                .uri("/api/v1/customers?name=acme&size=1000&sort=email,desc")
                .with(accountant()))
        .hasStatus(HttpStatus.OK);

    ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
    verify(service).search(eq("acme"), pageable.capture());
    assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
    assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "email"));
  }

  @Test
  void updateReturns200() {
    when(service.update(eq(42L), any())).thenReturn(CustomerFixtures.response(42));

    assertThat(
            mvc.put()
                .uri("/api/v1/customers/42")
                .with(accountant())
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
        .hasStatus(HttpStatus.OK);
  }

  @Test
  void deleteReturns204() {
    assertThat(mvc.delete().uri("/api/v1/customers/42").with(admin()))
        .hasStatus(HttpStatus.NO_CONTENT);
    verify(service).delete(42);
  }

  @Test
  void deleteUnknownCustomerReturns404() {
    doThrow(new ResourceNotFoundException("Customer", 42)).when(service).delete(42);

    assertThat(mvc.delete().uri("/api/v1/customers/42").with(admin()))
        .hasStatus(HttpStatus.NOT_FOUND);
  }

  @Test
  void nonNumericIdReturns400() {
    assertThat(mvc.get().uri("/api/v1/customers/abc").with(accountant()))
        .hasStatus(HttpStatus.BAD_REQUEST);
  }

  @Test
  void requestWithoutTokenReturns401ProblemDetailWithBearerChallenge() {
    var result = mvc.get().uri("/api/v1/customers").exchange();

    assertThat(result)
        .hasStatus(HttpStatus.UNAUTHORIZED)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    // RFC 6750 challenge; Spring Security also appends RFC 9728 resource metadata.
    assertThat(result.getResponse().getHeader("WWW-Authenticate")).startsWith("Bearer");
    assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Unauthorized");
    verifyNoInteractions(service);
  }

  @Test
  void malformedTokenReturns401() {
    assertThat(
            mvc.get().uri("/api/v1/customers").header("Authorization", "Bearer not-a-real-token"))
        .hasStatus(HttpStatus.UNAUTHORIZED)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
  }

  @Test
  void accountantCannotDeleteCustomers() {
    var result = mvc.delete().uri("/api/v1/customers/42").with(accountant()).exchange();

    assertThat(result)
        .hasStatus(HttpStatus.FORBIDDEN)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Forbidden");
    verifyNoInteractions(service);
  }
}
