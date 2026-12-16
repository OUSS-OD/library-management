
package com.project.library.config;

import com.project.library.entity.*;
import com.project.library.repository.*;
import com.project.library.service.BookService;
import com.project.library.service.UserService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
@ConditionalOnProperty(
        name = "library.demo-data.enabled",
        havingValue = "true"
)
public class DataLoader implements CommandLineRunner {

    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final LoanRepository loanRepository;
    private final BookService bookService;
    private final UserService userService;

    public DataLoader(
            AuthorRepository authorRepository,
            CategoryRepository categoryRepository,
            BookRepository bookRepository,
            UserRepository userRepository,
            LoanRepository loanRepository,
            BookService bookService,
            UserService userService) {

        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.loanRepository = loanRepository;
        this.bookService = bookService;
        this.userService = userService;
    }

    @Override
    @Transactional
    public void run(String... args) {

        // Do not insert duplicate data
        if (authorRepository.count() > 0
                || categoryRepository.count() > 0
                || bookRepository.count() > 0
                || userRepository.count() > 0
                || loanRepository.count() > 0) {

            System.out.println("Database already contains data.");
            return;
        }

        // Categories
        Category fiction = categoryRepository.save(
                new Category("Художественная литература",
                        "Романы, повести, рассказы"));

        categoryRepository.save(
                new Category("Научная литература",
                        "Учебники и научные труды"));

        categoryRepository.save(
                new Category("История",
                        "Исторические книги"));

        // Authors
        Author tolstoy = new Author("Лев", "Толстой");
        tolstoy.setBirthDate(LocalDate.of(1828, 9, 9));
        tolstoy.setBiography("Русский писатель и мыслитель");
        authorRepository.save(tolstoy);

        Author pushkin = new Author("Александр", "Пушкин");
        pushkin.setBirthDate(LocalDate.of(1799, 6, 6));
        pushkin.setBiography("Русский поэт и писатель");
        authorRepository.save(pushkin);

        // Books
        Book warAndPeace = new Book(
                "Война и мир",
                "978-5-17-123456-7",
                LocalDate.of(1869, 1, 1),
                5);

        warAndPeace.setAuthor(tolstoy);
        warAndPeace.setCategory(fiction);
        bookService.save(warAndPeace);

        Book eugeneOnegin = new Book(
                "Евгений Онегин",
                "978-5-17-123457-4",
                LocalDate.of(1833, 1, 1),
                3);

        eugeneOnegin.setAuthor(pushkin);
        eugeneOnegin.setCategory(fiction);
        bookService.save(eugeneOnegin);

        // Demonstration users
        User admin = new User(
                "admin@library.example",
                "NOT_CONFIGURED",
                "Администратор",
                "Системы");

        userService.save(admin);

        User reader = new User(
                "reader@library.example",
                "NOT_CONFIGURED",
                "Иван",
                "Иванов");

        userService.save(reader);

        // Active and overdue loans
        LocalDateTime now = LocalDateTime.now();

        Loan activeLoan = new Loan(
                warAndPeace,
                reader,
                now.minusDays(2),
                now.plusDays(12));

        loanRepository.save(activeLoan);

        Loan overdueLoan = new Loan(
                eugeneOnegin,
                reader,
                now.minusDays(20),
                now.minusDays(6));

        loanRepository.save(overdueLoan);

        // Verify database operations
        System.out.println("============================");
        System.out.println("Sample data loaded successfully!");
        System.out.println("Authors: " + authorRepository.count());
        System.out.println("Categories: " + categoryRepository.count());
        System.out.println("Books: " + bookService.findAll().size());
        System.out.println("Users: " + userService.findAll().size());
        System.out.println("Loans: " + loanRepository.count());
        System.out.println("Available books: "
                + bookService.findAvailableBooks().size());
        System.out.println("Overdue books: "
                + bookService.findOverdueBooks().size());
        System.out.println("============================");
    }
}
