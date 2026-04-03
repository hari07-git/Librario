package com.librario.backend.service;

import com.librario.backend.dto.BookDtos;
import com.librario.backend.exception.NotFoundException;
import com.librario.backend.model.Book;
import com.librario.backend.model.Category;
import com.librario.backend.repository.BookRepository;
import com.librario.backend.repository.CategoryRepository;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;
    private final CategoryRepository categoryRepository;

    public List<BookDtos.BookResponse> listBooks(String title, String author, String category, Boolean available) {
        return bookRepository.findByTitleContainingIgnoreCaseAndAuthorContainingIgnoreCase(
                        title == null ? "" : title,
                        author == null ? "" : author
                ).stream()
                .filter(book -> category == null || book.getCategories().stream()
                        .anyMatch(cat -> cat.getName().equalsIgnoreCase(category)))
                .filter(book -> available == null || (available ? book.getAvailableCopies() > 0 : book.getAvailableCopies() == 0))
                .map(this::toResponse)
                .toList();
    }

    public BookDtos.BookResponse getBook(Long id) {
        return toResponse(findBook(id));
    }

    @Transactional
    public BookDtos.BookResponse createBook(BookDtos.BookRequest request) {
        Book book = Book.builder()
                .title(request.title())
                .author(request.author())
                .publisher(request.publisher())
                .isbn(request.isbn())
                .coverImageUrl(request.coverImageUrl())
                .publishedDate(request.publishedDate())
                .description(request.description())
                .totalCopies(request.totalCopies())
                .availableCopies(request.totalCopies())
                .lowStockThreshold(request.lowStockThreshold() == null ? 2 : request.lowStockThreshold())
                .damaged(Boolean.TRUE.equals(request.damaged()))
                .categories(resolveCategories(request.categories()))
                .build();
        return toResponse(bookRepository.save(book));
    }

    @Transactional
    public BookDtos.BookResponse updateBook(Long id, BookDtos.BookRequest request) {
        Book book = findBook(id);
        int borrowedCount = book.getTotalCopies() - book.getAvailableCopies();

        book.setTitle(request.title());
        book.setAuthor(request.author());
        book.setPublisher(request.publisher());
        book.setIsbn(request.isbn());
        book.setCoverImageUrl(request.coverImageUrl());
        book.setPublishedDate(request.publishedDate());
        book.setDescription(request.description());
        book.setTotalCopies(request.totalCopies());
        book.setAvailableCopies(Math.max(0, request.totalCopies() - borrowedCount));
        book.setLowStockThreshold(request.lowStockThreshold() == null ? book.getLowStockThreshold() : request.lowStockThreshold());
        book.setDamaged(Boolean.TRUE.equals(request.damaged()));
        book.setCategories(resolveCategories(request.categories()));
        return toResponse(book);
    }

    @Transactional
    public BookDtos.BookResponse markDamaged(Long id, boolean damaged) {
        Book book = findBook(id);
        book.setDamaged(damaged);
        return toResponse(book);
    }

    public List<BookDtos.BookAlertResponse> listAlerts() {
        List<BookDtos.BookAlertResponse> lowStockAlerts = bookRepository.findAll().stream()
                .filter(book -> !Boolean.TRUE.equals(book.getDamaged()))
                .filter(book -> book.getAvailableCopies() <= book.getLowStockThreshold())
                .map(book -> new BookDtos.BookAlertResponse(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor(),
                        book.getAvailableCopies(),
                        book.getTotalCopies(),
                        book.getLowStockThreshold(),
                        book.getDamaged(),
                        "LOW_STOCK"
                ))
                .toList();

        List<BookDtos.BookAlertResponse> damagedAlerts = bookRepository.findByDamagedTrue().stream()
                .map(book -> new BookDtos.BookAlertResponse(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor(),
                        book.getAvailableCopies(),
                        book.getTotalCopies(),
                        book.getLowStockThreshold(),
                        book.getDamaged(),
                        "DAMAGED"
                ))
                .toList();

        return java.util.stream.Stream.concat(lowStockAlerts.stream(), damagedAlerts.stream()).toList();
    }

    public void deleteBook(Long id) {
        bookRepository.delete(findBook(id));
    }

    public Book findBook(Long id) {
        return bookRepository.findWithCategoriesById(id).orElseThrow(() -> new NotFoundException("Book not found"));
    }

    private Set<Category> resolveCategories(Set<String> names) {
        if (names == null || names.isEmpty()) {
            return Set.of();
        }

        return names.stream()
                .map(String::trim)
                .filter(name -> !name.isBlank())
                .map(name -> categoryRepository.findByNameIgnoreCase(name)
                        .orElseGet(() -> categoryRepository.save(Category.builder().name(name).build())))
                .collect(Collectors.toSet());
    }

    private BookDtos.BookResponse toResponse(Book book) {
        return new BookDtos.BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getPublisher(),
                book.getIsbn(),
                book.getCoverImageUrl(),
                book.getPublishedDate(),
                book.getDescription(),
                book.getTotalCopies(),
                book.getAvailableCopies(),
                book.getLowStockThreshold(),
                book.getDamaged(),
                book.getCategories().stream().map(Category::getName).collect(Collectors.toSet()),
                book.getAvailableCopies() > 0
        );
    }
}
