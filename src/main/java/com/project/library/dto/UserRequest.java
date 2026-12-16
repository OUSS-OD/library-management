
package com.project.library.dto;

import jakarta.validation.constraints.*;

public record UserRequest(

        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotBlank
        @Size(max = 255)
        String firstName,

        @NotBlank
        @Size(max = 255)
        String lastName

) {
}
