
package com.project.library.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record AuthorRequest(

        @NotBlank
        @Size(max = 255)
        String firstName,

        @NotBlank
        @Size(max = 255)
        String lastName,

        @PastOrPresent
        LocalDate birthDate,

        @Size(max = 255)
        String biography

) {
}
