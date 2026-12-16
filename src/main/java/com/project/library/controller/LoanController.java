
package com.project.library.controller;

import com.project.library.dto.LoanRequest;
import com.project.library.dto.LoanResponse;
import com.project.library.dto.LoanUpdateRequest;
import com.project.library.service.LoanService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {

        this.loanService = loanService;
    }

    @GetMapping
    public List<LoanResponse> findAll() {

        return loanService.findAll();
    }

    @GetMapping("/{id}")
    public LoanResponse findById(
            @PathVariable("id") Long id) {

        return loanService.findById(id);
    }

    @PostMapping
    public ResponseEntity<LoanResponse> create(
            @Valid @RequestBody LoanRequest request) {

        LoanResponse response = loanService.create(request);

        return ResponseEntity
                .created(URI.create("/api/loans/" + response.id()))
                .body(response);
    }

    @PutMapping("/{id}")
    public LoanResponse update(
            @PathVariable("id") Long id,
            @Valid @RequestBody LoanUpdateRequest request) {

        return loanService.update(id, request);
    }

    @PutMapping("/{id}/return")
    public LoanResponse returnLoan(
            @PathVariable("id") Long id) {

        return loanService.returnLoan(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id) {

        loanService.delete(id);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/{userId}")
    public List<LoanResponse> findByUserId(
            @PathVariable("userId") Long userId) {

        return loanService.findByUserId(userId);
    }

    @GetMapping("/book/{bookId}")
    public List<LoanResponse> findByBookId(
            @PathVariable("bookId") Long bookId) {

        return loanService.findByBookId(bookId);
    }

    @GetMapping("/overdue")
    public List<LoanResponse> findOverdueLoans() {

        return loanService.findOverdueLoans();
    }
}