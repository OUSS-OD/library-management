
package com.project.library.controller;

import com.project.library.dto.BookRequest;
import com.project.library.dto.BookResponse;
import com.project.library.entity.Author;
import com.project.library.entity.Book;
import com.project.library.entity.Category;
import com.project.library.repository.AuthorRepository;
import com.project.library.repository.CategoryRepository;
import com.project.library.repository.LoanRepository;
import com.project.library.service.BookService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final LoanRepository loanRepository;

    public BookController(
            BookService bookService,
            AuthorRepository authorRepository,
            CategoryRepository categoryRepository,
            LoanRepository loanRepository) {

        this.bookService = bookService;
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
        this.loanRepository = loanRepository;
    }

    @GetMapping
    public List<BookResponse> findAll() {
        return bookService.findAll()
                .stream()
                .map(BookResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public BookResponse findById(@PathVariable("id") Long id) {
        return BookResponse.from(getBook(id));
    }

    @PostMapping
    public ResponseEntity<BookResponse> create(
            @Valid @RequestBody BookRequest request) {

        checkIsbn(request.isbn(), null);

        Book book = new Book();
        applyRequest(book, request);

        BookResponse response =
                BookResponse.from(bookService.save(book));

        return ResponseEntity
                .created(URI.create("/api/books/" + response.id()))
                .body(response);
    }

    @PutMapping("/{id}")
    public BookResponse update(
            @PathVariable("id") Long id,
            @Valid @RequestBody BookRequest request) {

        Book book = getBook(id);

        checkIsbn(request.isbn(), id);
        applyRequest(book, request);

        return BookResponse.from(bookService.save(book));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id) {

        getBook(id);

        if (!loanRepository.findByBookId(id).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Book has loan records");
        }

        bookService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public List<BookResponse> search(
            @RequestParam("title") String title) {

        return bookService.findByTitleContaining(title)
                .stream()
                .map(BookResponse::from)
                .toList();
    }

    @GetMapping("/author/{authorId}")
    public List<BookResponse> findByAuthor(
            @PathVariable("authorId") Long authorId) {

        return bookService.findByAuthorId(authorId)
                .stream()
                .map(BookResponse::from)
                .toList();
    }

    @GetMapping("/available")
    public List<BookResponse> findAvailable() {
        return bookService.findAvailableBooks()
                .stream()
                .map(BookResponse::from)
                .toList();
    }

    @GetMapping("/isbn/{isbn}")
    public BookResponse findByIsbn(
            @PathVariable("isbn") String isbn) {

        return bookService.findByIsbn(isbn)
                .map(BookResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Book not found"));
    }

    @GetMapping("/overdue")
    public List<BookResponse> findOverdue() {
        return bookService.findOverdueBooks()
                .stream()
                .map(BookResponse::from)
                .toList();
    }

    private Book getBook(Long id) {
        return bookService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Book not found"));
    }

    private void checkIsbn(String isbn, Long currentId) {

        bookService.findByIsbn(isbn).ifPresent(existing -> {

            if (!existing.getId().equals(currentId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "ISBN already exists");
            }
        });
    }

    private void applyRequest(Book book, BookRequest request) {

        Author author = authorRepository
                .findById(request.authorId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Author not found"));

        Category category = categoryRepository
                .findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category not found"));

        book.setTitle(request.title());
        book.setIsbn(request.isbn());
        book.setPublicationDate(request.publicationDate());
        book.setAvailableCopies(request.availableCopies());
        book.setAuthor(author);
        book.setCategory(category);
    }
}
