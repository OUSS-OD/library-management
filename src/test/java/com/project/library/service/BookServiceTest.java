package com.project.library.service;

import com.project.library.entity.Author;
import com.project.library.entity.Book;
import com.project.library.entity.Category;
import com.project.library.repository.BookRepository;
import com.project.library.service.impl.BookServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookServiceImpl bookService;

    private Book testBook;

    @BeforeEach
    void setUp() {

        Author author = new Author("Лев", "Толстой");
        author.setId(1L);

        Category category = new Category(
                "Художественная литература",
                "Романы"
        );
        category.setId(1L);

        testBook = new Book(
                "Война и мир",
                "978-5-17-123456-7",
                LocalDate.of(1869, 1, 1),
                5
        );

        testBook.setId(1L);
        testBook.setAuthor(author);
        testBook.setCategory(category);
    }

    @Test
    void findAll_ShouldReturnAllBooks() {

        when(bookRepository.findAll())
                .thenReturn(List.of(testBook));

        List<Book> result = bookService.findAll();

        assertEquals(1, result.size());
        assertEquals("Война и мир", result.get(0).getTitle());

        verify(bookRepository).findAll();
    }

    @Test
    void findById_WhenBookExists_ShouldReturnBook() {

        when(bookRepository.findById(1L))
                .thenReturn(Optional.of(testBook));

        Optional<Book> result = bookService.findById(1L);

        assertTrue(result.isPresent());
        assertEquals("Война и мир", result.get().getTitle());

        verify(bookRepository).findById(1L);
    }

    @Test
    void findById_WhenBookNotExists_ShouldReturnEmpty() {

        when(bookRepository.findById(999L))
                .thenReturn(Optional.empty());

        Optional<Book> result = bookService.findById(999L);

        assertTrue(result.isEmpty());

        verify(bookRepository).findById(999L);
    }

    @Test
    void save_ShouldReturnSavedBook() {

        when(bookRepository.save(testBook))
                .thenReturn(testBook);

        Book result = bookService.save(testBook);

        assertEquals("Война и мир", result.getTitle());

        verify(bookRepository).save(testBook);
    }

    @Test
    void deleteById_ShouldCallRepository() {

        bookService.deleteById(1L);

        verify(bookRepository).deleteById(1L);
    }

    @Test
    void findByTitleContaining_ShouldReturnMatchingBooks() {

        when(bookRepository.findByTitleContainingIgnoreCase("война"))
                .thenReturn(List.of(testBook));

        List<Book> result =
                bookService.findByTitleContaining("война");

        assertEquals(1, result.size());
        assertEquals("Война и мир", result.get(0).getTitle());

        verify(bookRepository)
                .findByTitleContainingIgnoreCase("война");
    }

    @Test
    void findByAuthorId_ShouldReturnBooksByAuthor() {

        when(bookRepository.findByAuthorId(1L))
                .thenReturn(List.of(testBook));

        List<Book> result = bookService.findByAuthorId(1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getAuthor().getId());

        verify(bookRepository).findByAuthorId(1L);
    }

    @Test
    void findAvailableBooks_ShouldReturnAvailableBooks() {

        when(bookRepository.findByAvailableCopiesGreaterThan(0))
                .thenReturn(List.of(testBook));

        List<Book> result = bookService.findAvailableBooks();

        assertEquals(1, result.size());
        assertTrue(result.get(0).getAvailableCopies() > 0);

        verify(bookRepository)
                .findByAvailableCopiesGreaterThan(0);
    }

    @Test
    void findByIsbn_WhenBookExists_ShouldReturnBook() {

        String isbn = "978-5-17-123456-7";

        when(bookRepository.findByIsbn(isbn))
                .thenReturn(Optional.of(testBook));

        Optional<Book> result = bookService.findByIsbn(isbn);

        assertTrue(result.isPresent());
        assertEquals(isbn, result.get().getIsbn());

        verify(bookRepository).findByIsbn(isbn);
    }

    @Test
    void findByIsbn_WhenBookNotExists_ShouldReturnEmpty() {

        String isbn = "unknown-isbn";

        when(bookRepository.findByIsbn(isbn))
                .thenReturn(Optional.empty());

        Optional<Book> result = bookService.findByIsbn(isbn);

        assertTrue(result.isEmpty());

        verify(bookRepository).findByIsbn(isbn);
    }

    @Test
    void findOverdueBooks_ShouldReturnOverdueBooks() {

        when(bookRepository.findOverdueBooks())
                .thenReturn(List.of(testBook));

        List<Book> result = bookService.findOverdueBooks();

        assertEquals(1, result.size());
        assertEquals(testBook.getId(), result.get(0).getId());

        verify(bookRepository).findOverdueBooks();
    }
}