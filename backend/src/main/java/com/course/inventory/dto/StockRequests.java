package com.course.inventory.dto;

import com.course.inventory.common.Queries;
import jakarta.validation.constraints.*;

public final class StockRequests {

    private static final String UUID_V4 =
        "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-4[0-9a-fA-F]{3}-[89aAbB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}";

    private StockRequests() {}

    public record In(@NotBlank String productId, @NotBlank String supplierId,
                     @NotNull @Positive Integer quantity, @Size(max = 255) String remark,
                     @NotBlank @Pattern(regexp = UUID_V4) String requestId) {
        public In {
            remark = Queries.trimmed(remark);
        }
    }

    public record Out(@NotBlank String productId, @NotNull @Positive Integer quantity,
                      @NotBlank @Size(max = 100) String reason, @Size(max = 255) String remark,
                      @NotBlank @Pattern(regexp = UUID_V4) String requestId) {
        public Out {
            reason = Queries.trimmed(reason);
            remark = Queries.trimmed(remark);
        }
    }
}
