package com.course.inventory.dto;

import com.course.inventory.common.Queries;
import jakarta.validation.constraints.*;
import java.util.Locale;

public record ProductWrite(
    @NotBlank @Pattern(regexp = "[A-Z0-9_-]{1,32}") String productCode,
    @NotBlank @Size(max = 100) String name,
    @NotBlank String categoryId,
    String supplierId,
    @Size(max = 100) String specification,
    @NotBlank @Size(max = 20) String unit,
    @NotBlank @Pattern(regexp = "[0-9]{1,10}(\\.[0-9]{1,2})?") String purchasePrice,
    @NotBlank @Pattern(regexp = "[0-9]{1,10}(\\.[0-9]{1,2})?") String salePrice,
    @NotNull @PositiveOrZero Integer warningStock) {

    public ProductWrite {
        productCode = normalizeCode(productCode);
        name = Queries.trimmed(name);
        specification = Queries.trimmed(specification);
        unit = Queries.trimmed(unit);
    }

    public static String normalizeCode(String raw) {
        String code = Queries.trimmed(raw);
        return code == null ? null : code.toUpperCase(Locale.ROOT);
    }
}
