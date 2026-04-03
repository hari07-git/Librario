package com.librario.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.Set;

public final class BookDtos {

    private BookDtos() {
    }

    public record BookRequest(
            @NotBlank String title,
            @NotBlank String author,
            String publisher,
            String isbn,
            String coverImageUrl,
            LocalDate publishedDate,
            String description,
            @NotNull @Min(1) Integer totalCopies,
            Integer lowStockThreshold,
            Boolean damaged,
            Set<String> categories
    ) {
    }

    public record BookResponse(
            Long id,
            String title,
            String author,
            String publisher,
            String isbn,
            String coverImageUrl,
            LocalDate publishedDate,
            String description,
            Integer totalCopies,
            Integer availableCopies,
            Integer lowStockThreshold,
            Boolean damaged,
            Set<String> categories,
            boolean available
    ) {
    }

    public record BookAlertResponse(
            Long id,
            String title,
            String author,
            Integer availableCopies,
            Integer totalCopies,
            Integer lowStockThreshold,
            Boolean damaged,
            String alertType
    ) {
    }
}
