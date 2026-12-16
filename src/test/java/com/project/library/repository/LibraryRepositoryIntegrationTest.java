package com.project.library.repository;

import com.project.library.entity.*;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class LibraryRepositoryIntegrationTest {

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

    private Author author1;
    private Author author2;

    private Category fiction;
    private Category history;

    private Book book1;
    private Book book2;
    private Book book3;

    private User user1;
    private User user2;

    private Loan activeLoan;
    private Loan overdueLoan;
    private Loan returnedLoan;

    private LocalDateTime now;

    @BeforeEach
    void setUp() {

        now = LocalDateTime.now().withNano(0);

        // Authors
        author1 = authorRepository.save(
                new Author("Leo", "Tolstoy")
        );

        author2 = authorRepository.save(
                new Author("Alexander", "Pushkin")
        );

        // Categories
        fiction = categoryRepository.save(
                new Category("Fiction", "Novels")
        );

        history = categoryRepository.save(
                new Category("History", "Historical books")
        );

        // Books
        book1 = createBook(
                "War and Peace",
                "TEST-ISBN-001",
                5,
                author1,
                fiction
        );

        book2 = createBook(
                "Eugene Onegin",
                "TEST-ISBN-002",
                0,
                author2,
                fiction
        );

        book3 = createBook(
                "History Notes",
                "TEST-ISBN-003",
                2,
                author1,
                history
        );

        // Users
        user1 = userRepository.save(
                new User(
                        "alice@library.test",
                        "NOT_CONFIGURED",
                        "Alice",
                        "Brown"
                )
        );

        user2 = userRepository.save(
                new User(
                        "bob@library.test",
                        "NOT_CONFIGURED",
                        "Bob",
                        "Smith"
                )
        );

        // Active loan
        activeLoan = loanRepository.save(
                new Loan(
                        book1,
                        user1,
                        now.minusDays(2),
                        now.plusDays(12)
                )
        );

        // Overdue loan with ACTIVE stored status
        overdueLoan = loanRepository.save(
                new Loan(
                        book2,
                        user1,
                        now.minusDays(20),
                        now.minusDays(6)
                )
        );

        // Returned loan
        returnedLoan = new Loan(
                book1,
                user2,
                now.minusDays(10),
                now.plusDays(4)
        );

        returnedLoan.setStatus(LoanStatus.RETURNED);
        returnedLoan.setReturnDate(now.minusDays(1));

        returnedLoan = loanRepository.save(returnedLoan);

        // Execute SQL and clear the persistence context
        entityManager.flush();
        entityManager.clear();
    }

    // AUTHOR REPOSITORY

    @Test
    void authorRepository_ShouldSearchByName() {

        assertThat(
                authorRepository
                        .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
                                "LEO", "PUSH")
        )
                .extracting(Author::getId)
                .containsExactlyInAnyOrder(
                        author1.getId(),
                        author2.getId()
                );

        assertThat(
                authorRepository
                        .findByLastNameContainingIgnoreCase("TOL")
        )
                .extracting(Author::getId)
                .containsExactly(author1.getId());
    }

    @Test
    void authorRepository_ShouldFindAuthorsWithBooksAndCountBooks() {

        assertThat(authorRepository.findAuthorsWithBooks())
                .extracting(Author::getId)
                .containsExactlyInAnyOrder(
                        author1.getId(),
                        author2.getId()
                );

        assertThat(
                authorRepository
                        .countBooksByAuthorId(author1.getId())
        ).isEqualTo(2L);

        assertThat(
                authorRepository
                        .countBooksByAuthorId(author2.getId())
        ).isEqualTo(1L);
    }

    // CATEGORY REPOSITORY

    @Test
    void categoryRepository_ShouldFindCategoryByName() {

        assertThat(categoryRepository.findByName("Fiction"))
                .isPresent()
                .get()
                .extracting(Category::getId)
                .isEqualTo(fiction.getId());

        assertThat(categoryRepository.existsByName("Fiction"))
                .isTrue();

        assertThat(categoryRepository.existsByName("Unknown"))
                .isFalse();
    }

    @Test
    void categoryRepository_ShouldSearchIgnoringCase() {

        assertThat(
                categoryRepository
                        .findByNameContainingIgnoreCase("HIST")
        )
                .extracting(Category::getId)
                .containsExactly(history.getId());
    }

    // BOOK REPOSITORY

    @Test
    void bookRepository_ShouldFindBooksByTitleAndIsbn() {

        assertThat(
                bookRepository
                        .findByTitleContainingIgnoreCase("WAR")
        )
                .extracting(Book::getId)
                .containsExactly(book1.getId());

        assertThat(bookRepository.findByIsbn("TEST-ISBN-001"))
                .isPresent()
                .get()
                .extracting(Book::getId)
                .isEqualTo(book1.getId());

        assertThat(bookRepository.findByIsbn("UNKNOWN"))
                .isEmpty();
    }

    @Test
    void bookRepository_ShouldFilterByAuthorAndCategory() {

        assertThat(
                bookRepository.findByAuthorId(author1.getId())
        )
                .extracting(Book::getId)
                .containsExactlyInAnyOrder(
                        book1.getId(),
                        book3.getId()
                );

        assertThat(
                bookRepository.findByCategoryId(fiction.getId())
        )
                .extracting(Book::getId)
                .containsExactlyInAnyOrder(
                        book1.getId(),
                        book2.getId()
                );
    }

    @Test
    void bookRepository_ShouldFindAvailableBooks() {

        assertThat(
                bookRepository
                        .findByAvailableCopiesGreaterThan(0)
        )
                .extracting(Book::getId)
                .containsExactlyInAnyOrder(
                        book1.getId(),
                        book3.getId()
                );
    }

    @Test
    void bookRepository_ShouldFindByTitleAndAuthor() {

        assertThat(
                bookRepository
                        .findByTitleAndAuthor("WAR", "Tolstoy")
        )
                .extracting(Book::getId)
                .containsExactly(book1.getId());

        assertThat(
                bookRepository
                        .findByTitleAndAuthor("WAR", "Pushkin")
        ).isEmpty();
    }

    @Test
    void bookRepository_ShouldFindOverdueBooks() {

        assertThat(bookRepository.findOverdueBooks())
                .extracting(Book::getId)
                .containsExactly(book2.getId());
    }

    // USER REPOSITORY

    @Test
    void userRepository_ShouldFindUserByEmail() {

        assertThat(
                userRepository.findByEmail("alice@library.test")
        )
                .isPresent()
                .get()
                .extracting(User::getId)
                .isEqualTo(user1.getId());

        assertThat(
                userRepository.existsByEmail("alice@library.test")
        ).isTrue();

        assertThat(
                userRepository.existsByEmail("unknown@library.test")
        ).isFalse();
    }

    @Test
    void userRepository_ShouldSearchByNameAndFindActiveUsers() {

        assertThat(
                userRepository
                        .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
                                "ALI", "SMI")
        )
                .extracting(User::getId)
                .containsExactlyInAnyOrder(
                        user1.getId(),
                        user2.getId()
                );

        assertThat(userRepository.findUsersWithActiveLoans())
                .extracting(User::getId)
                .containsExactly(user1.getId());
    }

    // LOAN REPOSITORY

    @Test
    void loanRepository_ShouldFilterByUserAndBook() {

        assertThat(loanRepository.findByUserId(user1.getId()))
                .extracting(Loan::getId)
                .containsExactlyInAnyOrder(
                        activeLoan.getId(),
                        overdueLoan.getId()
                );

        assertThat(loanRepository.findByBookId(book1.getId()))
                .extracting(Loan::getId)
                .containsExactlyInAnyOrder(
                        activeLoan.getId(),
                        returnedLoan.getId()
                );
    }

    @Test
    void loanRepository_ShouldFilterByStatus() {

        assertThat(
                loanRepository.findByStatus(LoanStatus.ACTIVE)
        )
                .extracting(Loan::getId)
                .containsExactlyInAnyOrder(
                        activeLoan.getId(),
                        overdueLoan.getId()
                );

        assertThat(
                loanRepository.findByUserIdAndStatus(
                        user2.getId(),
                        LoanStatus.RETURNED)
        )
                .extracting(Loan::getId)
                .containsExactly(returnedLoan.getId());
    }

    @Test
    void loanRepository_ShouldFindOverdueAndActiveLoans() {

        assertThat(loanRepository.findOverdueLoans(now))
                .extracting(Loan::getId)
                .containsExactly(overdueLoan.getId());

        assertThat(
                loanRepository.findActiveLoanByBookAndUser(
                        book1.getId(), user1.getId())
        )
                .isPresent()
                .get()
                .extracting(Loan::getId)
                .isEqualTo(activeLoan.getId());

        assertThat(
                loanRepository.findActiveLoanByBookAndUser(
                        book1.getId(), user2.getId())
        ).isEmpty();
    }

    // CRUD OPERATIONS

    @Test
    void bookRepository_ShouldUpdateAndDeleteBook() {

        Long id = book3.getId();

        Book existingBook = bookRepository
                .findById(id)
                .orElseThrow();

        existingBook.setAvailableCopies(10);

        bookRepository.saveAndFlush(existingBook);
        entityManager.clear();

        Book updatedBook = bookRepository
                .findById(id)
                .orElseThrow();

        assertThat(updatedBook.getAvailableCopies())
                .isEqualTo(10);

        bookRepository.deleteById(id);
        bookRepository.flush();

        entityManager.clear();

        assertThat(bookRepository.findById(id)).isEmpty();
    }

    private Book createBook(
            String title,
            String isbn,
            int copies,
            Author author,
            Category category) {

        Book book = new Book(
                title,
                isbn,
                LocalDate.of(2020, 1, 1),
                copies
        );

        book.setAuthor(author);
        book.setCategory(category);

        return bookRepository.save(book);
    }
}