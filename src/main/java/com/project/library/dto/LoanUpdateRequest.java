
package com.project.library.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record LoanUpdateRequest(

        @NotNull
        @Future
        LocalDateTime dueDate

) {
}
