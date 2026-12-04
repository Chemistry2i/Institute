package com.server.TIMS.library.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "library_catalogue_items")
public class LibraryCatalogueItem extends InstitutionScopedEntity {
    @Column(nullable = false, length = 240)
    private String title;

    @Column(nullable = false, length = 160)
    private String author;

    @Column(length = 20)
    private String isbn;

    @Column(length = 160)
    private String publisher;

    @Column(length = 100)
    private String edition;

    @Column(length = 120)
    private String subject;

    @Column(name = "publication_year")
    private Integer publicationYear;

    protected LibraryCatalogueItem() {
    }

    public LibraryCatalogueItem(String title, String author, String isbn, String publisher,
                                String subject, Integer publicationYear) {
        this(title, author, isbn, publisher, null, subject, publicationYear);
    }

    public LibraryCatalogueItem(String title, String author, String isbn, String publisher,
                                String edition, String subject, Integer publicationYear) {
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.publisher = publisher;
        this.edition = edition;
        this.subject = subject;
        this.publicationYear = publicationYear;
    }

    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getIsbn() { return isbn; }
    public String getPublisher() { return publisher; }
    public String getEdition() { return edition; }
    public String getSubject() { return subject; }
    public Integer getPublicationYear() { return publicationYear; }
}
