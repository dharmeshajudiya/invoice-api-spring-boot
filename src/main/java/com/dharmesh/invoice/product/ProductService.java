package com.dharmesh.invoice.product;

import com.dharmesh.invoice.common.exception.DuplicateResourceException;
import com.dharmesh.invoice.common.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

  private final ProductRepository products;
  private final ProductMapper mapper;

  public ProductService(ProductRepository products, ProductMapper mapper) {
    this.products = products;
    this.mapper = mapper;
  }

  public Page<ProductResponse> list(Pageable pageable) {
    return products.findAll(pageable).map(mapper::toResponse);
  }

  public ProductResponse get(long id) {
    return mapper.toResponse(find(id));
  }

  /**
   * Creates a product. The SKU check gives a clear error in the common case; the database unique
   * constraint still guards against concurrent inserts.
   */
  @Transactional
  public ProductResponse create(ProductCreateRequest request) {
    if (products.existsBySku(request.sku())) {
      throw new DuplicateResourceException(
          "A product with SKU '%s' already exists".formatted(request.sku()));
    }
    return mapper.toResponse(products.save(mapper.toEntity(request)));
  }

  @Transactional
  public ProductResponse update(long id, ProductUpdateRequest request) {
    Product product = find(id);
    mapper.update(request, product);
    // Flush so the response carries the incremented version and new updatedAt.
    products.flush();
    return mapper.toResponse(product);
  }

  private Product find(long id) {
    return products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product", id));
  }
}
