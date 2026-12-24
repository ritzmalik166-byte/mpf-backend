package com.mypropertyfact.estate.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.mypropertyfact.estate.models.BlogStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "blogs")
public class Blog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @NotBlank(message = "Blog title is required")
    @Size(max = 255, message = "Blog title must not exceed 255 characters")
    @Column(name = "blog_title")
    private String blogTitle;
    @Column(name = "blog_keywords", columnDefinition = "LONGTEXT")
    @NotBlank(message = "Blog keywords is required")
    private String blogKeywords;
    /** On-page H1 shown on the blog page. Optional: falls back to blogTitle (the meta title). */
    @Size(max = 255, message = "Blog H1 must not exceed 255 characters")
    @Column(name = "blog_h1")
    private String blogH1;
    @Column(name = "blog_meta_description", columnDefinition = "LONGTEXT")
    @NotBlank(message = "Blog meta description is required")
    private String blogMetaDescription;
    @NotBlank(message = "Blog description is required")
    @Column(name = "blog_description", columnDefinition = "LONGTEXT")
    private String blogDescription;

    @NotBlank(message = "Slug URL is required")
    @Size(max = 255)
    @Column(name = "slug_url", unique = true)
    private String slugUrl;

    @Size(max = 255)
    @Column(name = "blog_image")
    private String blogImage;

    @Size(max = 120, message = "Author name must not exceed 120 characters")
    @Column(name = "author_name")
    private String authorName;

    @Min(value = 0, message = "Status must be at least 0")
    @Max(value = 3, message = "Status must be at most 3")
    @Column(name = "status", nullable = false)
    private int status = BlogStatus.PUBLISHED;

    @Column(name = "scheduled_publish_at")
    private LocalDateTime scheduledPublishAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "blog_category_id")
    @JsonIgnore
    private BlogCategory blogCategory;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status < BlogStatus.INACTIVE || this.status > BlogStatus.SCHEDULED) {
            this.status = BlogStatus.PUBLISHED;
        }
    }

    @ManyToOne
    @JoinColumn(name = "city_id")
    @JsonIgnore
    private City city;

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
