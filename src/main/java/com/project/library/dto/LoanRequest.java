
package com.project.library.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public record LoanRequest(

        @NotNull
        @Positive
        Long bookId,

        @NotNull
        @Positive
        Long userId,

        @NotNull
        @Future
        LocalDateTime dueDate

) {
}
