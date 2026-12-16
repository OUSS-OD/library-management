
package com.project.library.dto;

import com.project.library.entity.Author;
import java.time.LocalDate;

public record AuthorResponse(

        Long id,
        String firstName,
        String lastName,
        LocalDate birthDate,
        String biography

) {

    public static AuthorResponse from(Author author) {

        return new AuthorResponse(
                author.getId(),
                author.getFirstName(),
                author.getLastName(),
                author.getBirthDate(),
                author.getBiography()
        );
    }
}
