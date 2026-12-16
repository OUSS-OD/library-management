
package com.project.library.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record BookRequest(

        @NotBlank
        @Size(max = 255)
        String title,

        @NotBlank
        @Size(max = 255)
        String isbn,

        @NotNull
        LocalDate publicationDate,

        @NotNull
        @PositiveOrZero
        Integer availableCopies,

        @NotNull
        @Positive
        Long authorId,

        @NotNull
        @Positive
        Long categoryId

) {
}
