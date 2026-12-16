
package com.project.library.dto;

import com.project.library.entity.Loan;
import com.project.library.entity.LoanStatus;

import java.time.LocalDateTime;

public record LoanResponse(

        Long id,
        Long bookId,
        String bookTitle,
        Long userId,
        String userName,
        LocalDateTime loanDate,
        LocalDateTime dueDate,
        LocalDateTime returnDate,
        LoanStatus status

) {

    public static LoanResponse from(Loan loan) {

        LoanStatus status = loan.getStatus();

        if (status == LoanStatus.ACTIVE
                && loan.getDueDate().isBefore(LocalDateTime.now())) {

            status = LoanStatus.OVERDUE;
        }

        return new LoanResponse(
                loan.getId(),
                loan.getBook().getId(),
                loan.getBook().getTitle(),
                loan.getUser().getId(),
                loan.getUser().getFirstName() + " "
                        + loan.getUser().getLastName(),
                loan.getLoanDate(),
                loan.getDueDate(),
                loan.getReturnDate(),
                status
        );
    }
}
