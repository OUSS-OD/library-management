package com.project.library.controller;

import com.project.library.entity.*;
import com.project.library.repository.*;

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
class LibraryControllerIntegrationTest {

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

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    // AUTHOR CONTROLLER

    @Test
    void authors_CreateAndRead_ShouldReturnAuthor()
            throws Exception {

        mockMvc.perform(post("/api/authors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(authorJson("Лев", "Толстой")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.firstName").value("Лев"))
                .andExpect(jsonPath("$.lastName").value("Толстой"));

        Author author = authorRepository.findAll().get(0);

        mockMvc.perform(get("/api/authors/{id}", author.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(author.getId().intValue()));

        mockMvc.perform(get("/api/authors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void authors_UpdateAndDelete_ShouldSucceed()
            throws Exception {

        Author author = saveAuthor();

        mockMvc.perform(put("/api/authors/{id}", author.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(authorJson("Лев", "Тестовый")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName")
                        .value("Тестовый"));

        mockMvc.perform(delete("/api/authors/{id}", author.getId()))
                .andExpect(status().isNoContent());

        assertThat(authorRepository.findById(author.getId()))
                .isEmpty();
    }

    @Test
    void authors_SearchAndCountBooks_ShouldReturnResults()
            throws Exception {

        Author author = saveAuthor();
        Category category = saveCategory();

        saveBook(author, category);

        mockMvc.perform(get("/api/authors/search")
                        .param("name", "толстой"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].lastName")
                        .value("Толстой"));

        mockMvc.perform(get("/api/authors/with-books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(
                        get("/api/authors/{id}/book-count",
                                author.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(1));
    }

    @Test
    void authors_InvalidAndMissing_ShouldReturnErrors()
            throws Exception {

        mockMvc.perform(post("/api/authors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(authorJson("", "Толстой")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists());

        mockMvc.perform(get("/api/authors/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Author not found"));
    }

    @Test
    void authors_DeleteWithBooks_ShouldReturnConflict()
            throws Exception {

        Author author = saveAuthor();

        saveBook(author, saveCategory());

        mockMvc.perform(delete("/api/authors/{id}", author.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Author has associated books"));
    }

    // CATEGORY CONTROLLER

    @Test
    void categories_CreateAndRead_ShouldReturnCategory()
            throws Exception {

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(categoryJson("История")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("История"));

        Category category = categoryRepository
                .findByName("История")
                .orElseThrow();

        mockMvc.perform(
                        get("/api/categories/{id}", category.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("История"));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void categories_UpdateAndDelete_ShouldSucceed()
            throws Exception {

        Category category = saveCategory();

        mockMvc.perform(
                        put("/api/categories/{id}", category.getId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(categoryJson("Наука")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Наука"));

        mockMvc.perform(
                        delete("/api/categories/{id}", category.getId()))
                .andExpect(status().isNoContent());

        assertThat(categoryRepository.findById(category.getId()))
                .isEmpty();
    }

    @Test
    void categories_Search_ShouldReturnMatchingCategory()
            throws Exception {

        saveCategory();

        mockMvc.perform(get("/api/categories/search")
                        .param("name", "художественная"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name")
                        .value("Художественная литература"));
    }

    @Test
    void categories_DuplicateInvalidAndMissing_ShouldReturnErrors()
            throws Exception {

        saveCategory();

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(categoryJson("Художественная литература")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Category already exists"));

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(categoryJson("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());

        mockMvc.perform(get("/api/categories/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Category not found"));
    }

    @Test
    void categories_DeleteWithBooks_ShouldReturnConflict()
            throws Exception {

        Category category = saveCategory();

        saveBook(saveAuthor(), category);

        mockMvc.perform(
                        delete("/api/categories/{id}", category.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Category has associated books"));
    }

    // USER CONTROLLER

    @Test
    void users_CreateAndRead_ShouldNotExposePassword()
            throws Exception {

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(
                                "READER@LIBRARY.TEST",
                                "Иван")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.email")
                        .value("reader@library.test"))
                .andExpect(jsonPath("$.password").doesNotExist());

        User user = userRepository
                .findByEmail("reader@library.test")
                .orElseThrow();

        assertThat(user.getPassword())
                .isEqualTo("NOT_CONFIGURED");

        mockMvc.perform(get("/api/users/{id}", user.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void users_UpdateAndDelete_ShouldSucceed()
            throws Exception {

        User user = saveUser();

        mockMvc.perform(put("/api/users/{id}", user.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(
                                "updated@library.test",
                                "Пётр")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email")
                        .value("updated@library.test"))
                .andExpect(jsonPath("$.firstName").value("Пётр"))
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(delete("/api/users/{id}", user.getId()))
                .andExpect(status().isNoContent());

        assertThat(userRepository.findById(user.getId()))
                .isEmpty();
    }

    @Test
    void users_SearchByNameAndEmail_ShouldReturnUser()
            throws Exception {

        saveUser();

        mockMvc.perform(get("/api/users/search")
                        .param("name", "иван"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].firstName").value("Иван"));

        mockMvc.perform(
                        get("/api/users/email/{email}",
                                "READER@LIBRARY.TEST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email")
                        .value("reader@library.test"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void users_DuplicateInvalidAndMissing_ShouldReturnErrors()
            throws Exception {

        saveUser();

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(
                                "reader@library.test",
                                "Иван")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Email already exists"));

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(
                                "invalid-email",
                                "Иван")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        mockMvc.perform(get("/api/users/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("User not found"));
    }

    @Test
    void users_FindWithActiveLoans_ShouldReturnUser()
            throws Exception {

        User user = saveUser();

        saveLoan(user);

        mockMvc.perform(get("/api/users/active-loans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(user.getId().intValue()))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void users_DeleteWithLoans_ShouldReturnConflict()
            throws Exception {

        User user = saveUser();

        saveLoan(user);

        mockMvc.perform(delete("/api/users/{id}", user.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("User has loan records"));

        assertThat(userRepository.findById(user.getId()))
                .isPresent();
    }

    // TEST DATA HELPERS

    private Author saveAuthor() {

        return authorRepository.save(
                new Author("Лев", "Толстой")
        );
    }

    private Category saveCategory() {

        return categoryRepository.save(
                new Category(
                        "Художественная литература",
                        "Романы"
                )
        );
    }

    private User saveUser() {

        return userRepository.save(
                new User(
                        "reader@library.test",
                        "NOT_CONFIGURED",
                        "Иван",
                        "Иванов"
                )
        );
    }

    private Book saveBook(
            Author author,
            Category category) {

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

    private void saveLoan(User user) {

        Book book = saveBook(
                saveAuthor(),
                saveCategory()
        );

        loanRepository.save(
                new Loan(
                        book,
                        user,
                        LocalDateTime.now().minusDays(2),
                        LocalDateTime.now().plusDays(12)
                )
        );
    }

    private String authorJson(
            String firstName,
            String lastName) {

        return """
                {
                    "firstName": "%s",
                    "lastName": "%s",
                    "birthDate": "1828-09-09",
                    "biography": "Тестовая биография"
                }
                """.formatted(firstName, lastName);
    }

    private String categoryJson(String name) {

        return """
                {
                    "name": "%s",
                    "description": "Тестовое описание"
                }
                """.formatted(name);
    }

    private String userJson(
            String email,
            String firstName) {

        return """
                {
                    "email": "%s",
                    "firstName": "%s",
                    "lastName": "Иванов"
                }
                """.formatted(email, firstName);
    }
}