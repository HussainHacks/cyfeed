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
 * GroupMember Entity
 * Join entity managing relational membership between Users and DiscussionGroups.
 * Tracks user roles (OWNER, ADMIN, MEMBER) and join timestamps.
 * 
 * @author Syed Hussain (syedhuss)
 */
@Entity
@Table(name = "group_members")
public class GroupMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Relational link to the discussion group
    @ManyToOne
    @JoinColumn(name = "group_id", nullable = false)
    @JsonIgnoreProperties({"members", "hibernateLazyInitializer", "handler"})
    private DiscussionGroup group;

    // Relational link to the member user
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnoreProperties({"password", "events", "hibernateLazyInitializer", "handler"})
    private User user;

    @Column(nullable = false)
    private String role; // "OWNER", "ADMIN", "MEMBER"

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "joined_at", nullable = false)
    private Date joinedAt;

    public GroupMember() {
        this.joinedAt = new Date();
        this.role = "MEMBER";
    }

    public GroupMember(DiscussionGroup group, User user, String role) {
        this.group = group;
        this.user = user;
        this.role = (role != null) ? role : "MEMBER";
        this.joinedAt = new Date();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DiscussionGroup getGroup() {
        return group;
    }

    public void setGroup(DiscussionGroup group) {
        this.group = group;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Date getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(Date joinedAt) {
        this.joinedAt = joinedAt;
    }
}
