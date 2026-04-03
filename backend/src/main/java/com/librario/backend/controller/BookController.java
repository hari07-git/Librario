package com.librario.backend.controller;

import com.librario.backend.dto.BookDtos;
import com.librario.backend.service.BookService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    @GetMapping
    public List<BookDtos.BookResponse> listBooks(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean available
    ) {
        return bookService.listBooks(title, author, category, available);
    }

    @GetMapping("/{id}")
    public BookDtos.BookResponse getBook(@PathVariable Long id) {
        return bookService.getBook(id);
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public List<BookDtos.BookAlertResponse> alerts() {
        return bookService.listAlerts();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BookDtos.BookResponse createBook(@Valid @RequestBody BookDtos.BookRequest request) {
        return bookService.createBook(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BookDtos.BookResponse updateBook(@PathVariable Long id, @Valid @RequestBody BookDtos.BookRequest request) {
        return bookService.updateBook(id, request);
    }

    @PostMapping("/{id}/damage")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BookDtos.BookResponse markDamaged(@PathVariable Long id) {
        return bookService.markDamaged(id, true);
    }

    @PostMapping("/{id}/restore")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BookDtos.BookResponse restoreBook(@PathVariable Long id) {
        return bookService.markDamaged(id, false);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public void deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
    }
}
