package com.cs309.exp1.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import java.util.Date;

/**
 * DiscussionPost Entity
 * Represents a forum thread / discussion post created within a specific group.
 * 
 * Supports relational links to both the parent DiscussionGroup and the author User.
 * 
 * @author Syed Hussain (syedhuss)
 */
@Entity
@Table(name = "discussion_posts")
public class DiscussionPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "created_at", nullable = false)
    private Date createdAt;

    // Relational mapping: Belongs to one DiscussionGroup
    @ManyToOne
    @JoinColumn(name = "group_id", nullable = false)
    @JsonIgnoreProperties({"members", "creator", "hibernateLazyInitializer", "handler"})
    private DiscussionGroup group;

    // Relational mapping: Authored by one User
    @ManyToOne
    @JoinColumn(name = "author_id", nullable = false)
    @JsonIgnoreProperties({"password", "events", "hibernateLazyInitializer", "handler"})
    private User author;

    public DiscussionPost() {
        this.createdAt = new Date();
    }

    public DiscussionPost(String title, String content, DiscussionGroup group, User author) {
        this.title = title;
        this.content = content;
        this.group = group;
        this.author = author;
        this.createdAt = new Date();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public DiscussionGroup getGroup() {
        return group;
    }

    public void setGroup(DiscussionGroup group) {
        this.group = group;
    }

    public User getAuthor() {
        return author;
    }

    public void setAuthor(User author) {
        this.author = author;
    }
}
