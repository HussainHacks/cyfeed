package com.cs309.exp1.model;

import jakarta.persistence.*;

/**
 * CyFeed User Entity
 * Represents a user/student profile stored in the H2 database via JPA.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String email;
    private String password;
    private String major;
    private String bio;
    @Column(length = 100)
    private String role = Role.Student;

    public User() {
    }

    public User(String name, String email, String password, String major, String bio) {
        this(name, email, password, major, bio, Role.Student);
    }

    public User(String name, String email, String password, String major, String bio, String role) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.major = major;
        this.bio = bio;
        this.role = (role != null && Role.isValid(role)) ? role : Role.Student;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getMajor() {
        return major;
    }

    public void setMajor(String major) {
        this.major = major;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getRole() {
        return role == null ? Role.Student : role;
    }

    public void setRole(String role) {
        this.role = (role != null && Role.isValid(role)) ? role : Role.Student;
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", major='" + major + '\'' +
                ", bio='" + bio + '\'' +
                '}';
    }
}
