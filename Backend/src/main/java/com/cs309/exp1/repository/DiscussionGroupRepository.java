package com.cs309.exp1.repository;

import com.cs309.exp1.model.DiscussionGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * DiscussionGroupRepository
 * Spring Data JPA repository for managing discussion groups in MySQL.
 * 
 * @author Syed Hussain (syedhuss)
 */
@Repository
public interface DiscussionGroupRepository extends JpaRepository<DiscussionGroup, Long> {

    Optional<DiscussionGroup> findByName(String name);

    List<DiscussionGroup> findByCategoryIgnoreCase(String category);

    List<DiscussionGroup> findByNameContainingIgnoreCase(String keyword);
}
