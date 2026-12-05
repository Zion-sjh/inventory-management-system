package com.course.inventory.dto;

import com.course.inventory.common.Queries;
import jakarta.validation.constraints.*;

public final class CategoryRequests {

    private CategoryRequests() {}

    public record Write(@NotBlank @Size(max = 60) String name,
                        @Size(max = 255) String description) {
        public Write {
            name = Queries.trimmed(name);
            description = Queries.trimmed(description);
        }
    }

    public record Update(@NotBlank @Size(max = 60) String name,
                        @Size(max = 255) String description,
                        @NotNull @Min(0) @Max(1) Integer status) {
        public Update {
            name = Queries.trimmed(name);
            description = Queries.trimmed(description);
        }

        public Write fields() {
            return new Write(name, description);
        }
    }
}
