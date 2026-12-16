
package com.project.library.controller;

import com.project.library.dto.AuthorRequest;
import com.project.library.dto.AuthorResponse;
import com.project.library.entity.Author;
import com.project.library.repository.AuthorRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/authors")
public class AuthorController {

    private final AuthorRepository authorRepository;

    public AuthorController(AuthorRepository authorRepository) {
        this.authorRepository = authorRepository;
    }

    @GetMapping
    public List<AuthorResponse> findAll() {

        return authorRepository.findAll()
                .stream()
                .map(AuthorResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public AuthorResponse findById(
            @PathVariable("id") Long id) {

        return AuthorResponse.from(getAuthor(id));
    }

    @PostMapping
    public ResponseEntity<AuthorResponse> create(
            @Valid @RequestBody AuthorRequest request) {

        Author author = new Author();
        applyRequest(author, request);

        AuthorResponse response =
                AuthorResponse.from(authorRepository.save(author));

        return ResponseEntity
                .created(URI.create("/api/authors/" + response.id()))
                .body(response);
    }

    @PutMapping("/{id}")
    public AuthorResponse update(
            @PathVariable("id") Long id,
            @Valid @RequestBody AuthorRequest request) {

        Author author = getAuthor(id);
        applyRequest(author, request);

        return AuthorResponse.from(
                authorRepository.save(author));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id) {

        getAuthor(id);

        if (authorRepository.countBooksByAuthorId(id) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Author has associated books");
        }

        authorRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public List<AuthorResponse> search(
            @RequestParam("name") String name) {

        return authorRepository
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
                        name, name)
                .stream()
                .map(AuthorResponse::from)
                .toList();
    }

    @GetMapping("/with-books")
    public List<AuthorResponse> findAuthorsWithBooks() {

        return authorRepository.findAuthorsWithBooks()
                .stream()
                .map(AuthorResponse::from)
                .toList();
    }

    @GetMapping("/{id}/book-count")
    public Long countBooks(@PathVariable("id") Long id) {

        getAuthor(id);
        return authorRepository.countBooksByAuthorId(id);
    }

    private Author getAuthor(Long id) {

        return authorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Author not found"));
    }

    private void applyRequest(
            Author author, AuthorRequest request) {

        author.setFirstName(request.firstName());
        author.setLastName(request.lastName());
        author.setBirthDate(request.birthDate());
        author.setBiography(request.biography());
    }
}
