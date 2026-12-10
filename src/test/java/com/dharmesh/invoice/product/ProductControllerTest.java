package com.dharmesh.invoice.product;

import static com.dharmesh.invoice.support.TestJwt.accountant;
import static com.dharmesh.invoice.support.TestJwt.admin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.dharmesh.invoice.common.exception.DuplicateResourceException;
import com.dharmesh.invoice.support.WebMvcSliceTest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcSliceTest(ProductController.class)
class ProductControllerTest {

  private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
  private static final ProductResponse WIDGET =
      new ProductResponse(
          7L, "WID-1", "Widget", new BigDecimal("19.99"), new BigDecimal("21.00"), 0, NOW, NOW);

  @Autowired private MockMvcTester mvc;
  @MockitoBean private ProductService service;

  @Test
  void createReturns201() {
    when(service.create(any())).thenReturn(WIDGET);

    var result =
        mvc.post()
            .uri("/api/v1/products")
            .with(admin())
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"sku": "WID-1", "name": "Widget", "unitPrice": 19.99, "taxRate": 21}
                """)
            .exchange();

    assertThat(result)
        .hasStatus(HttpStatus.CREATED)
        .hasHeader("Location", "http://localhost/api/v1/products/7");
    assertThat(result).bodyJson().extractingPath("$.unitPrice").asNumber().isEqualTo(19.99);
  }

  @Test
  void createRejectsInvalidAmountsAndSku() {
    var result =
        mvc.post()
            .uri("/api/v1/products")
            .with(admin())
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"sku": "bad sku!", "name": "Widget", "unitPrice": 1.999, "taxRate": 100.5}
                """)
            .exchange();

    assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
    assertThat(result)
        .bodyJson()
        .extractingPath("$.errors[*].field")
        .asArray()
        .contains("sku", "unitPrice", "taxRate");
    verifyNoInteractions(service);
  }

  @Test
  void createRejectsNegativePrice() {
    assertThat(
            mvc.post()
                .uri("/api/v1/products")
                .with(admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"sku": "WID-1", "name": "Widget", "unitPrice": -1, "taxRate": 0}
                    """))
        .hasStatus(HttpStatus.BAD_REQUEST)
        .bodyJson()
        .extractingPath("$.errors[0].field")
        .isEqualTo("unitPrice");
  }

  @Test
  void duplicateSkuReturns409ProblemDetail() {
    when(service.create(any()))
        .thenThrow(new DuplicateResourceException("A product with SKU 'WID-1' already exists"));

    var result =
        mvc.post()
            .uri("/api/v1/products")
            .with(admin())
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"sku": "WID-1", "name": "Widget", "unitPrice": 1, "taxRate": 0}
                """)
            .exchange();

    assertThat(result)
        .hasStatus(HttpStatus.CONFLICT)
        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Duplicate resource");
  }

  @Test
  void updateIgnoresSkuInBody() {
    when(service.update(eq(7L), any())).thenReturn(WIDGET);

    assertThat(
            mvc.put()
                .uri("/api/v1/products/7")
                .with(admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"sku": "OTHER", "name": "Widget", "unitPrice": 19.99, "taxRate": 21}
                    """))
        .hasStatus(HttpStatus.OK)
        .bodyJson()
        .extractingPath("$.sku")
        .isEqualTo("WID-1");
  }

  @Test
  void listReturnsPage() {
    when(service.list(any())).thenReturn(new PageImpl<>(List.of(WIDGET)));

    assertThat(mvc.get().uri("/api/v1/products").with(accountant()))
        .hasStatus(HttpStatus.OK)
        .bodyJson()
        .extractingPath("$.content[0].sku")
        .isEqualTo("WID-1");
  }

  @Test
  void accountantCanReadButNotChangeTheCatalog() {
    assertThat(
            mvc.post()
                .uri("/api/v1/products")
                .with(accountant())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"sku": "WID-1", "name": "Widget", "unitPrice": 1, "taxRate": 0}
                    """))
        .hasStatus(HttpStatus.FORBIDDEN);
    assertThat(
            mvc.put()
                .uri("/api/v1/products/7")
                .with(accountant())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"name": "Widget", "unitPrice": 1, "taxRate": 0}
                    """))
        .hasStatus(HttpStatus.FORBIDDEN);
    verifyNoInteractions(service);
  }

  @Test
  void anonymousCannotListProducts() {
    assertThat(mvc.get().uri("/api/v1/products")).hasStatus(HttpStatus.UNAUTHORIZED);
  }
}
