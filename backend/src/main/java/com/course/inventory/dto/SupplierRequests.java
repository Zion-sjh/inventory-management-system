package com.course.inventory.dto;

import com.course.inventory.common.Queries;
import jakarta.validation.constraints.*;

public final class SupplierRequests {

    private SupplierRequests() {}

    public record Write(@NotBlank @Size(max = 100) String name,
                        @Size(max = 50) String contactPerson,
                        @Size(max = 30) @Pattern(regexp = "[0-9+() -]+") String phone,
                        @Size(max = 255) String address,
                        @Size(max = 255) String remark) {
        public Write {
            name = Queries.trimmed(name);
            contactPerson = Queries.trimmed(contactPerson);
            phone = Queries.trimmed(phone);
            address = Queries.trimmed(address);
            remark = Queries.trimmed(remark);
        }
    }
}
