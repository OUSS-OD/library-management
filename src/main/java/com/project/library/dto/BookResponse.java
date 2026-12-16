
package com.project.library.dto;

import com.project.library.entity.Book;
import java.time.LocalDate;

public record BookResponse(

        Long id,
        String title,
        String isbn,
        LocalDate publicationDate,
        Integer availableCopies,
        Long authorId,
        String authorName,
        Long categoryId,
        String categoryName

) {

    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getIsbn(),
                book.getPublicationDate(),
                book.getAvailableCopies(),
                book.getAuthor().getId(),
                book.getAuthor().getFirstName() + " "
                        + book.getAuthor().getLastName(),
                book.getCategory().getId(),
                book.getCategory().getName()
        );
    }
}
