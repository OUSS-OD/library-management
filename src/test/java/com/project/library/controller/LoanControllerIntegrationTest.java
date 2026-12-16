package com.project.library.controller;

import com.project.library.entity.*;
import com.project.library.repository.*;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "USER")
class LoanControllerIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private EntityManager entityManager;

    private MockMvc mockMvc;

    private Book book;
    private User user;
    private LocalDateTime futureDate;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        Author author = authorRepository.save(
                new Author("Лев", "Толстой")
        );

        Category category = categoryRepository.save(
                new Category(
                        "Художественная литература",
                        "Романы"
                )
        );

        book = new Book(
                "Война и мир",
                "TEST-LOAN-ISBN",
                LocalDate.of(1869, 1, 1),
                5
        );

        book.setAuthor(author);
        book.setCategory(category);

        book = bookRepository.save(book);

        user = userRepository.save(
                new User(
                        "reader@library.test",
                        "NOT_CONFIGURED",
                        "Иван",
                        "Иванов"
                )
        );

        futureDate = LocalDateTime.now()
                .plusDays(14)
                .withNano(0);
    }

    @Test
    void createLoan_ShouldReduceAvailableCopies()
            throws Exception {

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loanJson(
                                book.getId(),
                                user.getId(),
                                futureDate)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.bookId")
                        .value(book.getId().intValue()))
                .andExpect(jsonPath("$.userId")
                        .value(user.getId().intValue()))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        assertThat(availableCopies()).isEqualTo(4);

        assertThat(loanRepository.count()).isEqualTo(1);
    }

    @Test
    void readLoans_ShouldReturnLoanAndFilteredResults()
            throws Exception {

        Loan loan = saveActiveLoan(futureDate);

        mockMvc.perform(get("/api/loans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/loans/{id}", loan.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(loan.getId().intValue()))
                .andExpect(jsonPath("$.bookTitle")
                        .value("Война и мир"));

        mockMvc.perform(
                        get("/api/loans/user/{id}", user.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(
                        get("/api/loans/book/{id}", book.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void extendLoan_ShouldUpdateDueDate()
            throws Exception {

        Loan loan = saveActiveLoan(
                LocalDateTime.now().minusDays(2)
        );

        LocalDateTime newDate = LocalDateTime.now()
                .plusDays(30)
                .withNano(0);

        mockMvc.perform(put("/api/loans/{id}", loan.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "dueDate": "%s"
                                }
                                """.formatted(newDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        entityManager.flush();
        entityManager.clear();

        Loan updatedLoan = loanRepository
                .findById(loan.getId())
                .orElseThrow();

        assertThat(updatedLoan.getDueDate()).isEqualTo(newDate);

        assertThat(availableCopies()).isEqualTo(4);
    }

    @Test
    void returnLoan_ShouldRestoreCopiesAndRejectSecondReturn()
            throws Exception {

        Loan loan = saveActiveLoan(futureDate);

        mockMvc.perform(
                        put("/api/loans/{id}/return", loan.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.returnDate").exists());

        assertThat(availableCopies()).isEqualTo(5);

        mockMvc.perform(
                        put("/api/loans/{id}/return", loan.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Loan is already returned"));

        assertThat(availableCopies()).isEqualTo(5);
    }

    @Test
    void deleteActiveLoan_ShouldRestoreAvailableCopies()
            throws Exception {

        Loan loan = saveActiveLoan(futureDate);

        mockMvc.perform(delete("/api/loans/{id}", loan.getId()))
                .andExpect(status().isNoContent());

        assertThat(availableCopies()).isEqualTo(5);

        assertThat(loanRepository.findById(loan.getId()))
                .isEmpty();
    }

    @Test
    void deleteReturnedLoan_ShouldNotIncreaseCopies()
            throws Exception {

        Loan loan = new Loan(
                book,
                user,
                LocalDateTime.now().minusDays(10),
                futureDate
        );

        loan.setStatus(LoanStatus.RETURNED);
        loan.setReturnDate(LocalDateTime.now().minusDays(1));

        loan = loanRepository.save(loan);

        mockMvc.perform(delete("/api/loans/{id}", loan.getId()))
                .andExpect(status().isNoContent());

        assertThat(availableCopies()).isEqualTo(5);
    }

    @Test
    void createLoan_WhenAlreadyBorrowed_ShouldReturnConflict()
            throws Exception {

        saveActiveLoan(futureDate);

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loanJson(
                                book.getId(),
                                user.getId(),
                                futureDate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("User already has this book"));

        assertThat(availableCopies()).isEqualTo(4);
        assertThat(loanRepository.count()).isEqualTo(1);
    }

    @Test
    void createLoan_WhenNoCopiesAvailable_ShouldReturnConflict()
            throws Exception {

        book.setAvailableCopies(0);
        bookRepository.save(book);

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loanJson(
                                book.getId(),
                                user.getId(),
                                futureDate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("No available copies"));

        assertThat(availableCopies()).isEqualTo(0);
        assertThat(loanRepository.count()).isZero();
    }

    @Test
    void createLoan_WhenDueDateIsPast_ShouldReturnBadRequest()
            throws Exception {

        LocalDateTime pastDate =
                LocalDateTime.now().minusDays(1);

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loanJson(
                                book.getId(),
                                user.getId(),
                                pastDate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dueDate").exists());

        assertThat(availableCopies()).isEqualTo(5);
        assertThat(loanRepository.count()).isZero();
    }

    @Test
    void loans_WhenResourcesDoNotExist_ShouldReturnNotFound()
            throws Exception {

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loanJson(
                                999999L,
                                user.getId(),
                                futureDate)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Book not found"));

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loanJson(
                                book.getId(),
                                999999L,
                                futureDate)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("User not found"));

        mockMvc.perform(get("/api/loans/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Loan not found"));
    }

    @Test
    void findOverdueLoans_ShouldReturnOverdueLoan()
            throws Exception {

        Loan loan = saveActiveLoan(
                LocalDateTime.now().minusDays(3)
        );

        mockMvc.perform(get("/api/loans/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(loan.getId().intValue()))
                .andExpect(jsonPath("$[0].status")
                        .value("OVERDUE"));
    }

    // TEST DATA HELPERS

    private Loan saveActiveLoan(LocalDateTime dueDate) {

        book.setAvailableCopies(4);
        bookRepository.save(book);

        return loanRepository.save(
                new Loan(
                        book,
                        user,
                        LocalDateTime.now().minusDays(20),
                        dueDate
                )
        );
    }

    private int availableCopies() {

        entityManager.flush();
        entityManager.clear();

        return bookRepository.findById(book.getId())
                .orElseThrow()
                .getAvailableCopies();
    }

    private String loanJson(
            Long bookId,
            Long userId,
            LocalDateTime dueDate) {

        return """
                {
                    "bookId": %d,
                    "userId": %d,
                    "dueDate": "%s"
                }
                """.formatted(bookId, userId, dueDate);
    }
}