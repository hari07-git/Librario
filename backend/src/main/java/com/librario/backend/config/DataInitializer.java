package com.librario.backend.config;

import com.librario.backend.model.Book;
import com.librario.backend.model.Category;
import com.librario.backend.model.BorrowRecord;
import com.librario.backend.model.Member;
import com.librario.backend.model.MembershipPlan;
import com.librario.backend.model.Role;
import com.librario.backend.model.RoleName;
import com.librario.backend.model.User;
import com.librario.backend.repository.BookRepository;
import com.librario.backend.repository.BorrowRecordRepository;
import com.librario.backend.repository.CategoryRepository;
import com.librario.backend.repository.MemberRepository;
import com.librario.backend.repository.MembershipPlanRepository;
import com.librario.backend.repository.RoleRepository;
import com.librario.backend.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final MembershipPlanRepository membershipPlanRepository;
    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        Role adminRole = ensureRole(RoleName.ROLE_ADMIN);
        Role librarianRole = ensureRole(RoleName.ROLE_LIBRARIAN);
        Role memberRole = ensureRole(RoleName.ROLE_MEMBER);

        userRepository.findByEmailIgnoreCase("admin@librario.com")
                .ifPresentOrElse(existingAdmin -> {
                    existingAdmin.setFullName("System Admin");
                    existingAdmin.setPhone("9999999999");
                    existingAdmin.setBio("Oversees catalog, memberships, and librarian operations.");
                    existingAdmin.setAvatarUrl("https://api.dicebear.com/9.x/thumbs/svg?seed=admin");
                    existingAdmin.setEmailVerified(true);
                    existingAdmin.setApprovalPending(false);
                    existingAdmin.setActive(true);
                    Set<Role> roles = new HashSet<>(existingAdmin.getRoles());
                    roles.add(adminRole);
                    roles.add(librarianRole);
                    existingAdmin.setRoles(roles);
                }, () -> userRepository.save(User.builder()
                    .fullName("System Admin")
                    .email("admin@librario.com")
                    .password(passwordEncoder.encode("Admin@123"))
                    .phone("9999999999")
                    .bio("Oversees catalog, memberships, and librarian operations.")
                    .avatarUrl("https://api.dicebear.com/9.x/thumbs/svg?seed=admin")
                    .emailVerified(true)
                    .approvalPending(false)
                    .active(true)
                    .roles(Set.of(adminRole, librarianRole))
                    .build()));

        MembershipPlan standardPlan = membershipPlanRepository.findAll().stream()
                .filter(plan -> "Standard".equalsIgnoreCase(plan.getName()))
                .findFirst()
                .orElseGet(() -> membershipPlanRepository.save(MembershipPlan.builder()
                    .name("Standard")
                    .durationInDays(365)
                    .maxBorrowDays(14)
                    .maxActiveBorrows(2)
                    .fee(BigDecimal.valueOf(499))
                    .build()));

        MembershipPlan premiumPlan = membershipPlanRepository.findAll().stream()
                .filter(plan -> "Premium".equalsIgnoreCase(plan.getName()))
                .findFirst()
                .orElseGet(() -> membershipPlanRepository.save(MembershipPlan.builder()
                    .name("Premium")
                    .durationInDays(365)
                    .maxBorrowDays(21)
                    .maxActiveBorrows(5)
                    .fee(BigDecimal.valueOf(999))
                    .build()));

        MembershipPlan researchPlan = membershipPlanRepository.findAll().stream()
                .filter(plan -> "Research".equalsIgnoreCase(plan.getName()))
                .findFirst()
                .orElseGet(() -> membershipPlanRepository.save(MembershipPlan.builder()
                        .name("Research")
                        .durationInDays(365)
                        .maxBorrowDays(30)
                        .maxActiveBorrows(8)
                        .fee(BigDecimal.valueOf(1499))
                        .build()));

        seedBooks();
        seedMembers(standardPlan, premiumPlan, researchPlan);
        seedDemoOverdueBorrowing(memberRole, standardPlan);
    }

    private Role ensureRole(RoleName roleName) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(Role.builder().name(roleName).build()));
    }

    private void seedBooks() {
        Category fiction = ensureCategory("Fiction");
        Category technology = ensureCategory("Technology");
        Category history = ensureCategory("History");
        Category science = ensureCategory("Science");
        Category selfHelp = ensureCategory("Self Help");

        saveOrUpdateBook(Book.builder()
                .title("Atomic Habits")
                .author("James Clear")
                .publisher("Avery")
                .isbn("9780735211292")
                .coverImageUrl(openLibraryCover("9780735211292"))
                .publishedDate(LocalDate.of(2018, 10, 16))
                .description("Practical strategies for habit building and behavior change.")
                .totalCopies(6)
                .availableCopies(6)
                .categories(Set.of(selfHelp))
                .build());

        saveOrUpdateBook(Book.builder()
                .title("Clean Code")
                .author("Robert C. Martin")
                .publisher("Prentice Hall")
                .isbn("9780132350884")
                .coverImageUrl(openLibraryCover("9780132350884"))
                .publishedDate(LocalDate.of(2008, 8, 1))
                .description("Classic software craftsmanship guide for readable, maintainable code.")
                .totalCopies(4)
                .availableCopies(4)
                .categories(Set.of(technology))
                .build());

        saveOrUpdateBook(Book.builder()
                .title("The Alchemist")
                .author("Paulo Coelho")
                .publisher("HarperOne")
                .isbn("9780062315007")
                .coverImageUrl(openLibraryCover("9780062315007"))
                .publishedDate(LocalDate.of(1993, 5, 1))
                .description("A philosophical novel about purpose, risk, and personal legend.")
                .totalCopies(5)
                .availableCopies(5)
                .categories(Set.of(fiction))
                .build());

        saveOrUpdateBook(Book.builder()
                .title("A Brief History of Time")
                .author("Stephen Hawking")
                .publisher("Bantam")
                .isbn("9780553380163")
                .coverImageUrl(openLibraryCover("9780553380163"))
                .publishedDate(LocalDate.of(1998, 9, 1))
                .description("Accessible cosmology and black hole science for general readers.")
                .totalCopies(3)
                .availableCopies(3)
                .categories(Set.of(science, history))
                .build());

        saveOrUpdateBook(Book.builder()
                .title("The Pragmatic Programmer")
                .author("Andrew Hunt, David Thomas")
                .publisher("Addison-Wesley")
                .isbn("9780135957059")
                .coverImageUrl(openLibraryCover("9780135957059"))
                .publishedDate(LocalDate.of(2019, 9, 13))
                .description("Practical engineering habits and decision-making for developers.")
                .totalCopies(4)
                .availableCopies(4)
                .categories(Set.of(technology))
                .build());
    }

    private void saveOrUpdateBook(Book incoming) {
        List<Book> existingBooks = bookRepository.findAll();
        Book existing = existingBooks.stream()
                .filter(book -> book.getTitle().equalsIgnoreCase(incoming.getTitle()))
                .findFirst()
                .orElse(null);

        if (existing == null) {
            bookRepository.save(incoming);
            return;
        }

        int borrowedCount = Math.max(0, existing.getTotalCopies() - existing.getAvailableCopies());
        existing.setAuthor(incoming.getAuthor());
        existing.setPublisher(incoming.getPublisher());
        existing.setIsbn(incoming.getIsbn());
        existing.setCoverImageUrl(incoming.getCoverImageUrl());
        existing.setPublishedDate(incoming.getPublishedDate());
        existing.setDescription(incoming.getDescription());
        existing.setTotalCopies(incoming.getTotalCopies());
        existing.setAvailableCopies(Math.max(0, incoming.getTotalCopies() - borrowedCount));
        existing.setCategories(incoming.getCategories());
    }

    private String openLibraryCover(String isbn) {
        return "https://covers.openlibrary.org/b/isbn/" + isbn + "-L.jpg";
    }

    private void seedMembers(MembershipPlan standardPlan, MembershipPlan premiumPlan, MembershipPlan researchPlan) {
        if (memberRepository.count() > 0) {
            return;
        }

        memberRepository.save(Member.builder()
                .fullName("Aarav Mehta")
                .email("aarav.mehta@example.com")
                .phone("9876543210")
                .joinDate(LocalDate.now().minusDays(40))
                .expiryDate(LocalDate.now().minusDays(40).plusDays(standardPlan.getDurationInDays()))
                .active(true)
                .membershipPlan(standardPlan)
                .build());

        memberRepository.save(Member.builder()
                .fullName("Diya Sharma")
                .email("diya.sharma@example.com")
                .phone("9988776655")
                .joinDate(LocalDate.now().minusDays(70))
                .expiryDate(LocalDate.now().minusDays(70).plusDays(premiumPlan.getDurationInDays()))
                .active(true)
                .membershipPlan(premiumPlan)
                .build());

        memberRepository.save(Member.builder()
                .fullName("Rohan Iyer")
                .email("rohan.iyer@example.com")
                .phone("9123456780")
                .joinDate(LocalDate.now().minusDays(15))
                .expiryDate(LocalDate.now().minusDays(15).plusDays(researchPlan.getDurationInDays()))
                .active(true)
                .membershipPlan(researchPlan)
                .build());
    }

    private void seedDemoOverdueBorrowing(Role memberRole, MembershipPlan standardPlan) {
        User demoUser = userRepository.findByEmailIgnoreCase("member@librario.com")
                .map(existing -> {
                    existing.setFullName("Demo Member");
                    existing.setPhone("8888888888");
                    existing.setBio("Demo account to showcase overdue fines and payment.");
                    existing.setAvatarUrl("https://api.dicebear.com/9.x/adventurer/svg?seed=overdue-member");
                    existing.setEmailVerified(true);
                    existing.setApprovalPending(false);
                    existing.setActive(true);
                    Set<Role> roles = new HashSet<>(existing.getRoles());
                    roles.add(memberRole);
                    existing.setRoles(roles);
                    return existing;
                })
                .orElseGet(() -> userRepository.save(User.builder()
                        .fullName("Demo Member")
                        .email("member@librario.com")
                        .password(passwordEncoder.encode("Member@123"))
                        .phone("8888888888")
                        .bio("Demo account to showcase overdue fines and payment.")
                        .avatarUrl("https://api.dicebear.com/9.x/adventurer/svg?seed=overdue-member")
                        .emailVerified(true)
                        .approvalPending(false)
                        .active(true)
                        .roles(Set.of(memberRole))
                        .build()));

        Member demoMember = memberRepository.findByEmailIgnoreCase("member@librario.com")
                .map(existing -> {
                    existing.setFullName("Demo Member");
                    existing.setPhone("8888888888");
                    existing.setUser(demoUser);
                    existing.setMembershipPlan(standardPlan);
                    existing.setJoinDate(LocalDate.now().minusDays(10));
                    existing.setExpiryDate(LocalDate.now().plusDays(standardPlan.getDurationInDays()));
                    existing.setActive(true);
                    return existing;
                })
                .orElseGet(() -> memberRepository.save(Member.builder()
                        .fullName("Demo Member")
                        .email("member@librario.com")
                        .phone("8888888888")
                        .joinDate(LocalDate.now().minusDays(10))
                        .expiryDate(LocalDate.now().plusDays(standardPlan.getDurationInDays()))
                        .active(true)
                        .user(demoUser)
                        .membershipPlan(standardPlan)
                        .build()));

        Book overdueBook = bookRepository.findAll().stream()
                .filter(book -> "Atomic Habits".equalsIgnoreCase(book.getTitle()))
                .findFirst()
                .orElse(null);
        if (overdueBook == null) {
            return;
        }

        if (borrowRecordRepository.existsByMemberIdAndBookIdAndReturnedFalse(demoMember.getId(), overdueBook.getId())) {
            return;
        }

        if (overdueBook.getAvailableCopies() > 0) {
            overdueBook.setAvailableCopies(overdueBook.getAvailableCopies() - 1);
        }

        LocalDate issueDate = LocalDate.now().minusDays(20);
        LocalDate dueDate = LocalDate.now().minusDays(6);

        borrowRecordRepository.save(BorrowRecord.builder()
                .member(demoMember)
                .book(overdueBook)
                .issueDate(issueDate)
                .dueDate(dueDate)
                .penalty(BigDecimal.ZERO)
                .returned(false)
                .build());
    }

    private Category ensureCategory(String name) {
        return categoryRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> categoryRepository.save(Category.builder().name(name).build()));
    }
}
