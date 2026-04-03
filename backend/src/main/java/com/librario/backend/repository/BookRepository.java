package com.librario.backend.repository;

import com.librario.backend.model.Book;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<Book, Long> {

    @EntityGraph(attributePaths = "categories")
    List<Book> findByTitleContainingIgnoreCaseAndAuthorContainingIgnoreCase(String title, String author);

    @EntityGraph(attributePaths = "categories")
    Optional<Book> findWithCategoriesById(Long id);

    @EntityGraph(attributePaths = "categories")
    List<Book> findByDamagedTrue();
}
