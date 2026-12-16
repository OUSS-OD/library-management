package com.project.library.controller;

import com.project.library.entity.*;
import com.project.library.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.context.support.WithAnonymousUser;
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
class BookControllerIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LoanRepository loanRepository;

    private MockMvc mockMvc;

    private Author author;
    private Category category;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        author = authorRepository.save(
                new Author("Лев", "Толстой")
        );

        category = categoryRepository.save(
                new Category(
                        "Художественная литература",
                        "Романы"
                )
        );
    }

    @Test
    void getAllBooks_ShouldReturnEmptyList() throws Exception {

        mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void createBook_ShouldReturnCreatedBook() throws Exception {

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookJson(
                                "Война и мир",
                                "TEST-ISBN-001",
                                5)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.title")
                        .value("Война и мир"))
                .andExpect(jsonPath("$.isbn")
                        .value("TEST-ISBN-001"))
                .andExpect(jsonPath("$.availableCopies")
                        .value(5));

        assertThat(bookRepository.findByIsbn("TEST-ISBN-001"))
                .isPresent();
    }

    @Test
    void getBookById_WhenBookExists_ShouldReturnBook()
            throws Exception {

        Book book = saveBook();

        mockMvc.perform(get("/api/books/{id}", book.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(book.getId().intValue()))
                .andExpect(jsonPath("$.title")
                        .value("Война и мир"))
                .andExpect(jsonPath("$.authorName")
                        .value("Лев Толстой"));
    }

    @Test
    void getBookById_WhenBookNotExists_ShouldReturnNotFound()
            throws Exception {

        mockMvc.perform(get("/api/books/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Book not found"))
                .andExpect(jsonPath("$.path")
                        .value("/api/books/999999"));
    }

    @Test
    void searchBooks_ShouldReturnMatchingBooks()
            throws Exception {

        saveBook();

        mockMvc.perform(get("/api/books/search")
                        .param("title", "война"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title")
                        .value("Война и мир"));
    }

    @Test
    void updateBook_ShouldReturnUpdatedBook() throws Exception {

        Book book = saveBook();

        mockMvc.perform(put("/api/books/{id}", book.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookJson(
                                "Война и мир — новое издание",
                                "TEST-ISBN-001",
                                10)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title")
                        .value("Война и мир — новое издание"))
                .andExpect(jsonPath("$.availableCopies")
                        .value(10));

        Book updated = bookRepository
                .findById(book.getId())
                .orElseThrow();

        assertThat(updated.getAvailableCopies())
                .isEqualTo(10);
    }

    @Test
    void deleteBook_ShouldReturnNoContent() throws Exception {

        Book book = saveBook();

        mockMvc.perform(delete("/api/books/{id}", book.getId()))
                .andExpect(status().isNoContent());

        bookRepository.flush();

        assertThat(bookRepository.findById(book.getId()))
                .isEmpty();
    }

    @Test
    void createBook_WhenInvalidData_ShouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookJson(
                                "",
                                "TEST-ISBN-002",
                                -5)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.availableCopies")
                        .exists());
    }

    @Test
    void createBook_WhenDuplicateIsbn_ShouldReturnConflict()
            throws Exception {

        saveBook();

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookJson(
                                "Другая книга",
                                "TEST-ISBN-001",
                                3)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("ISBN already exists"));
    }

    @Test
    void findBooksByAuthorAvailableAndIsbn_ShouldReturnBook()
            throws Exception {

        Book book = saveBook();

        mockMvc.perform(
                        get("/api/books/author/{id}", author.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(book.getId().intValue()));

        mockMvc.perform(get("/api/books/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].availableCopies")
                        .value(5));

        mockMvc.perform(
                        get("/api/books/isbn/{isbn}", book.getIsbn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(book.getId().intValue()));
    }

    @Test
    void findOverdueBooks_ShouldReturnOverdueBook()
            throws Exception {

        Book book = saveBook();

        saveOverdueLoan(book);

        mockMvc.perform(get("/api/books/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(book.getId().intValue()));
    }

    @Test
    void deleteBook_WhenBookHasLoan_ShouldReturnConflict()
            throws Exception {

        Book book = saveBook();

        saveOverdueLoan(book);

        mockMvc.perform(delete("/api/books/{id}", book.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Book has loan records"));

        assertThat(bookRepository.findById(book.getId()))
                .isPresent();
    }

    @Test
    @WithAnonymousUser
    void getBooks_WithoutAuthentication_ShouldReturnUnauthorized()
            throws Exception {

        mockMvc.perform(get("/api/books"))
                .andExpect(status().isUnauthorized());
    }

    private Book saveBook() {

        Book book = new Book(
                "Война и мир",
                "TEST-ISBN-001",
                LocalDate.of(1869, 1, 1),
                5
        );

        book.setAuthor(author);
        book.setCategory(category);

        return bookRepository.save(book);
    }

    private void saveOverdueLoan(Book book) {

        User user = userRepository.save(
                new User(
                        "reader@library.test",
                        "NOT_CONFIGURED",
                        "Иван",
                        "Иванов"
                )
        );

        loanRepository.save(
                new Loan(
                        book,
                        user,
                        LocalDateTime.now().minusDays(20),
                        LocalDateTime.now().minusDays(6)
                )
        );
    }

    private String bookJson(
            String title,
            String isbn,
            int copies) {

        return """
                {
                    "title": "%s",
                    "isbn": "%s",
                    "publicationDate": "1869-01-01",
                    "availableCopies": %d,
                    "authorId": %d,
                    "categoryId": %d
                }
                """.formatted(
                title,
                isbn,
                copies,
                author.getId(),
                category.getId()
        );
    }
}