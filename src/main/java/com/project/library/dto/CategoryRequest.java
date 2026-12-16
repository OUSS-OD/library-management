
package com.project.library.dto;

import jakarta.validation.constraints.*;

public record CategoryRequest(

        @NotBlank
        @Size(max = 255)
        String name,

        @Size(max = 255)
        String description

) {
}
