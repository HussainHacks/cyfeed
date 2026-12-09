package com.cs309.exp1.repository;

import com.cs309.exp1.model.Role;
import com.cs309.exp1.model.User;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * UserRepository
 * Spring Data JPA Repository for performing database CRUD operations on User entity in H2.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    User findByid(long id);

    default String roleOf(Long userId){
        if (userId == null) {
            return null;
        }
        User user = findByid(userId);
        return user == null ? null : user.getRole();
    }

    default boolean canManage(Long userId){
        return Role.canManage(roleOf(userId));
    }

    default boolean isAdmin(Long userId){
        return Role.Admin.equals(roleOf(userId));
    }

    @Transactional
    void deleteByid(long id);
}
