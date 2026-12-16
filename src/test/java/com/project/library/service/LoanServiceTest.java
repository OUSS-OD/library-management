package com.project.library.service;

import com.project.library.dto.LoanRequest;
import com.project.library.dto.LoanResponse;
import com.project.library.dto.LoanUpdateRequest;
import com.project.library.entity.*;
import com.project.library.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private LoanService loanService;

    private Book book;
    private User user;
    private Loan loan;
    private LocalDateTime futureDate;

    @BeforeEach
    void setUp() {

        book = new Book(
                "Война и мир",
                "978-5-17-123456-7",
                LocalDate.of(1869, 1, 1),
                5
        );
        book.setId(1L);

        user = new User(
                "test@library.com",
                "NOT_CONFIGURED",
                "Иван",
                "Иванов"
        );
        user.setId(2L);

        futureDate = LocalDateTime.now().plusDays(14);

        loan = new Loan(
                book,
                user,
                LocalDateTime.now().minusDays(1),
                futureDate
        );

        loan.setId(1L);
    }

    @Test
    void findAll_ShouldReturnAllLoans() {

        when(loanRepository.findAll())
                .thenReturn(List.of(loan));

        List<LoanResponse> result = loanService.findAll();

        assertEquals(1, result.size());
        assertEquals("Война и мир", result.get(0).bookTitle());

        verify(loanRepository).findAll();
    }

    @Test
    void findById_WhenLoanExists_ShouldReturnLoan() {

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        LoanResponse result = loanService.findById(1L);

        assertEquals(1L, result.id());
        assertEquals(LoanStatus.ACTIVE, result.status());
    }

    @Test
    void findById_WhenLoanNotExists_ShouldReturnNotFound() {

        when(loanRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertError(
                HttpStatus.NOT_FOUND,
                () -> loanService.findById(999L)
        );
    }

    @Test
    void findByUserId_ShouldReturnUserLoans() {

        when(loanRepository.findByUserId(2L))
                .thenReturn(List.of(loan));

        List<LoanResponse> result =
                loanService.findByUserId(2L);

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).userId());

        verify(loanRepository).findByUserId(2L);
    }

    @Test
    void findByBookId_ShouldReturnBookLoans() {

        when(loanRepository.findByBookId(1L))
                .thenReturn(List.of(loan));

        List<LoanResponse> result =
                loanService.findByBookId(1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).bookId());

        verify(loanRepository).findByBookId(1L);
    }

    @Test
    void findOverdueLoans_ShouldReturnOverdueStatus() {

        loan.setDueDate(LocalDateTime.now().minusDays(2));

        when(loanRepository.findOverdueLoans(
                any(LocalDateTime.class)))
                .thenReturn(List.of(loan));

        List<LoanResponse> result =
                loanService.findOverdueLoans();

        assertEquals(1, result.size());
        assertEquals(
                LoanStatus.OVERDUE,
                result.get(0).status()
        );
    }

    @Test
    void create_ShouldReduceAvailableCopies() {

        mockBookAndUser();

        when(loanRepository.findByBookId(1L))
                .thenReturn(List.of());

        when(loanRepository.save(any(Loan.class)))
                .thenAnswer(invocation -> {
                    Loan savedLoan = invocation.getArgument(0);
                    savedLoan.setId(10L);
                    return savedLoan;
                });

        LoanResponse result = loanService.create(
                new LoanRequest(1L, 2L, futureDate)
        );

        assertEquals(10L, result.id());
        assertEquals(LoanStatus.ACTIVE, result.status());
        assertEquals(4, book.getAvailableCopies());
        assertEquals(futureDate, result.dueDate());

        verify(bookRepository).save(book);
        verify(loanRepository).save(any(Loan.class));
    }

    @Test
    void create_WhenBookNotExists_ShouldReturnNotFound() {

        when(bookRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertError(
                HttpStatus.NOT_FOUND,
                () -> loanService.create(
                        new LoanRequest(1L, 2L, futureDate))
        );

        verify(loanRepository, never()).save(any(Loan.class));
    }

    @Test
    void create_WhenUserNotExists_ShouldReturnNotFound() {

        when(bookRepository.findById(1L))
                .thenReturn(Optional.of(book));

        when(userRepository.findById(2L))
                .thenReturn(Optional.empty());

        assertError(
                HttpStatus.NOT_FOUND,
                () -> loanService.create(
                        new LoanRequest(1L, 2L, futureDate))
        );

        verify(loanRepository, never()).save(any(Loan.class));
    }

    @Test
    void create_WhenNoCopiesAvailable_ShouldReturnConflict() {

        book.setAvailableCopies(0);

        mockBookAndUser();

        assertError(
                HttpStatus.CONFLICT,
                () -> loanService.create(
                        new LoanRequest(1L, 2L, futureDate))
        );

        assertEquals(0, book.getAvailableCopies());

        verify(loanRepository, never()).save(any(Loan.class));
    }

    @Test
    void create_WhenAlreadyBorrowed_ShouldReturnConflict() {

        mockBookAndUser();

        when(loanRepository.findByBookId(1L))
                .thenReturn(List.of(loan));

        assertError(
                HttpStatus.CONFLICT,
                () -> loanService.create(
                        new LoanRequest(1L, 2L, futureDate))
        );

        assertEquals(5, book.getAvailableCopies());

        verify(loanRepository, never()).save(any(Loan.class));
    }

    @Test
    void create_WhenDueDateIsPast_ShouldReturnBadRequest() {

        mockBookAndUser();

        when(loanRepository.findByBookId(1L))
                .thenReturn(List.of());

        LocalDateTime pastDate =
                LocalDateTime.now().minusDays(1);

        assertError(
                HttpStatus.BAD_REQUEST,
                () -> loanService.create(
                        new LoanRequest(1L, 2L, pastDate))
        );

        assertEquals(5, book.getAvailableCopies());

        verify(loanRepository, never()).save(any(Loan.class));
    }

    @Test
    void update_ShouldExtendLoan() {

        loan.setDueDate(LocalDateTime.now().minusDays(2));
        loan.setStatus(LoanStatus.OVERDUE);

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        when(loanRepository.save(loan))
                .thenReturn(loan);

        LocalDateTime newDate =
                LocalDateTime.now().plusDays(30);

        LoanResponse result = loanService.update(
                1L,
                new LoanUpdateRequest(newDate)
        );

        assertEquals(newDate, result.dueDate());
        assertEquals(LoanStatus.ACTIVE, result.status());

        verify(loanRepository).save(loan);
    }

    @Test
    void update_WhenAlreadyReturned_ShouldReturnConflict() {

        loan.setStatus(LoanStatus.RETURNED);

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        assertError(
                HttpStatus.CONFLICT,
                () -> loanService.update(
                        1L,
                        new LoanUpdateRequest(futureDate))
        );

        verify(loanRepository, never()).save(any(Loan.class));
    }

    @Test
    void update_WhenDueDateIsPast_ShouldReturnBadRequest() {

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        LocalDateTime pastDate =
                LocalDateTime.now().minusDays(1);

        assertError(
                HttpStatus.BAD_REQUEST,
                () -> loanService.update(
                        1L,
                        new LoanUpdateRequest(pastDate))
        );

        verify(loanRepository, never()).save(any(Loan.class));
    }

    @Test
    void returnLoan_ShouldIncreaseAvailableCopies() {

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        when(loanRepository.save(loan))
                .thenReturn(loan);

        LoanResponse result = loanService.returnLoan(1L);

        assertEquals(6, book.getAvailableCopies());
        assertEquals(LoanStatus.RETURNED, result.status());
        assertNotNull(result.returnDate());

        verify(bookRepository).save(book);
        verify(loanRepository).save(loan);
    }

    @Test
    void returnLoan_WhenAlreadyReturned_ShouldReturnConflict() {

        loan.setStatus(LoanStatus.RETURNED);

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        assertError(
                HttpStatus.CONFLICT,
                () -> loanService.returnLoan(1L)
        );

        assertEquals(5, book.getAvailableCopies());

        verify(bookRepository, never()).save(any(Book.class));
        verify(loanRepository, never()).save(any(Loan.class));
    }

    @Test
    void delete_ActiveLoan_ShouldRestoreAvailableCopies() {

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        loanService.delete(1L);

        assertEquals(6, book.getAvailableCopies());

        verify(bookRepository).save(book);
        verify(loanRepository).delete(loan);
    }

    @Test
    void delete_ReturnedLoan_ShouldNotChangeAvailableCopies() {

        loan.setStatus(LoanStatus.RETURNED);

        when(loanRepository.findById(1L))
                .thenReturn(Optional.of(loan));

        loanService.delete(1L);

        assertEquals(5, book.getAvailableCopies());

        verify(bookRepository, never()).save(any(Book.class));
        verify(loanRepository).delete(loan);
    }

    private void mockBookAndUser() {

        when(bookRepository.findById(1L))
                .thenReturn(Optional.of(book));

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(user));
    }

    private void assertError(
            HttpStatus expectedStatus,
            Executable action) {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        action
                );

        assertEquals(
                expectedStatus,
                exception.getStatusCode()
        );
    }
}