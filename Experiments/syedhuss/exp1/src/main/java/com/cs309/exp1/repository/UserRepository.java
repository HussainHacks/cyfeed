package com.cs309.exp1.repository;

import com.cs309.exp1.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * UserRepository
 * Spring Data JPA Repository for performing database CRUD operations on User entity in H2.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
}
