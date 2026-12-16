
package com.project.library.controller;

import com.project.library.dto.CategoryRequest;
import com.project.library.dto.CategoryResponse;
import com.project.library.entity.Category;
import com.project.library.repository.BookRepository;
import com.project.library.repository.CategoryRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;

    public CategoryController(
            CategoryRepository categoryRepository,
            BookRepository bookRepository) {

        this.categoryRepository = categoryRepository;
        this.bookRepository = bookRepository;
    }

    @GetMapping
    public List<CategoryResponse> findAll() {

        return categoryRepository.findAll()
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public CategoryResponse findById(
            @PathVariable("id") Long id) {

        return CategoryResponse.from(getCategory(id));
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> create(
            @Valid @RequestBody CategoryRequest request) {

        checkName(request.name(), null);

        Category category = new Category(
                request.name(),
                request.description());

        CategoryResponse response =
                CategoryResponse.from(
                        categoryRepository.save(category));

        return ResponseEntity
                .created(URI.create("/api/categories/" + response.id()))
                .body(response);
    }

    @PutMapping("/{id}")
    public CategoryResponse update(
            @PathVariable("id") Long id,
            @Valid @RequestBody CategoryRequest request) {

        Category category = getCategory(id);

        checkName(request.name(), id);

        category.setName(request.name());
        category.setDescription(request.description());

        return CategoryResponse.from(
                categoryRepository.save(category));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id) {

        getCategory(id);

        if (!bookRepository.findByCategoryId(id).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Category has associated books");
        }

        categoryRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public List<CategoryResponse> search(
            @RequestParam("name") String name) {

        return categoryRepository
                .findByNameContainingIgnoreCase(name)
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    private Category getCategory(Long id) {

        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category not found"));
    }

    private void checkName(String name, Long currentId) {

        categoryRepository.findByName(name)
                .ifPresent(existing -> {

                    if (!existing.getId().equals(currentId)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Category already exists");
                    }
                });
    }
}
