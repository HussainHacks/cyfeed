package com.cs309.exp1.repository;

import com.cs309.exp1.model.DiscussionPost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * DiscussionPostRepository
 * Spring Data JPA repository for discussion forum posts.
 * 
 * @author Syed Hussain (syedhuss)
 */
@Repository
public interface DiscussionPostRepository extends JpaRepository<DiscussionPost, Long> {

    List<DiscussionPost> findByGroupIdOrderByCreatedAtDesc(Long groupId);

    List<DiscussionPost> findByAuthorId(Long authorId);
}
