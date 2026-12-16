
package com.project.library.service;

import com.project.library.dto.LoanRequest;
import com.project.library.dto.LoanResponse;
import com.project.library.dto.LoanUpdateRequest;
import com.project.library.entity.*;
import com.project.library.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class LoanService {

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    public LoanService(
            LoanRepository loanRepository,
            BookRepository bookRepository,
            UserRepository userRepository) {

        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
    }

    public List<LoanResponse> findAll() {

        return loanRepository.findAll()
                .stream()
                .map(LoanResponse::from)
                .toList();
    }

    public LoanResponse findById(Long id) {
        return LoanResponse.from(getLoan(id));
    }

    public List<LoanResponse> findByUserId(Long userId) {

        return loanRepository.findByUserId(userId)
                .stream()
                .map(LoanResponse::from)
                .toList();
    }

    public List<LoanResponse> findByBookId(Long bookId) {

        return loanRepository.findByBookId(bookId)
                .stream()
                .map(LoanResponse::from)
                .toList();
    }

    public List<LoanResponse> findOverdueLoans() {

        return loanRepository
                .findOverdueLoans(LocalDateTime.now())
                .stream()
                .map(LoanResponse::from)
                .toList();
    }

    public LoanResponse create(LoanRequest request) {

        Book book = bookRepository
                .findById(request.bookId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Book not found"));

        User user = userRepository
                .findById(request.userId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));

        if (book.getAvailableCopies() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No available copies");
        }

        boolean alreadyBorrowed = loanRepository
                .findByBookId(book.getId())
                .stream()
                .anyMatch(loan ->
                        loan.getUser().getId().equals(user.getId())
                                && loan.getStatus() != LoanStatus.RETURNED);

        if (alreadyBorrowed) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User already has this book");
        }

        LocalDateTime now = LocalDateTime.now();

        if (!request.dueDate().isAfter(now)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Due date must be in the future");
        }

        book.setAvailableCopies(
                book.getAvailableCopies() - 1);

        bookRepository.save(book);

        Loan loan = new Loan(
                book,
                user,
                now,
                request.dueDate());

        return LoanResponse.from(
                loanRepository.save(loan));
    }

    public LoanResponse update(
            Long id, LoanUpdateRequest request) {

        Loan loan = getLoan(id);

        if (loan.getStatus() == LoanStatus.RETURNED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Loan is already returned");
        }

        if (!request.dueDate().isAfter(LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Due date must be in the future");
        }

        loan.setDueDate(request.dueDate());
        loan.setStatus(LoanStatus.ACTIVE);

        return LoanResponse.from(
                loanRepository.save(loan));
    }

    public LoanResponse returnLoan(Long id) {

        Loan loan = getLoan(id);

        if (loan.getStatus() == LoanStatus.RETURNED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Loan is already returned");
        }

        Book book = loan.getBook();

        book.setAvailableCopies(
                book.getAvailableCopies() + 1);

        bookRepository.save(book);

        loan.setStatus(LoanStatus.RETURNED);
        loan.setReturnDate(LocalDateTime.now());

        return LoanResponse.from(
                loanRepository.save(loan));
    }

    public void delete(Long id) {

        Loan loan = getLoan(id);

        if (loan.getStatus() != LoanStatus.RETURNED) {

            Book book = loan.getBook();

            book.setAvailableCopies(
                    book.getAvailableCopies() + 1);

            bookRepository.save(book);
        }

        loanRepository.delete(loan);
    }

    private Loan getLoan(Long id) {

        return loanRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Loan not found"));
    }
}
