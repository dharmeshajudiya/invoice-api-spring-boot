package com.dharmesh.invoice.product;

import com.dharmesh.invoice.common.mapping.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(config = CentralMapperConfig.class)
public interface ProductMapper {

  ProductResponse toResponse(Product product);

  /** Overwrites every editable field of {@code product} (PUT semantics). */
  void update(ProductUpdateRequest request, @MappingTarget Product product);

  /** Built explicitly so the entity's constructor invariants always apply. */
  default Product toEntity(ProductCreateRequest request) {
    return new Product(request.sku(), request.name(), request.unitPrice(), request.taxRate());
  }
}
