package com.cs309.exp1.controller;

import com.cs309.exp1.model.DiscussionGroup;
import com.cs309.exp1.model.DiscussionPost;
import com.cs309.exp1.model.User;
import com.cs309.exp1.repository.DiscussionGroupRepository;
import com.cs309.exp1.repository.DiscussionPostRepository;
import com.cs309.exp1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DiscussionPostController
 * REST controller for creating, retrieving, editing, and deleting forum discussion posts within groups.
 * 
 * @author Syed Hussain (syedhuss)
 */
@RestController
public class DiscussionPostController {

    @Autowired
    private DiscussionPostRepository postRepository;

    @Autowired
    private DiscussionGroupRepository groupRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Create a new forum post/thread within a group.
     * POST /groups/{groupId}/posts
     * Body: { "title": "Homework 4 Help", "content": "Anyone know question 3?", "authorId": 1 }
     */
    @PostMapping("/groups/{groupId}/posts")
    public ResponseEntity<?> createPost(@PathVariable Long groupId, @RequestBody Map<String, Object> payload) {
        Optional<DiscussionGroup> groupOpt = groupRepository.findById(groupId);
        if (groupOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Group not found with id " + groupId));
        }

        String title = (String) payload.get("title");
        String content = (String) payload.get("content");

        if (title == null || title.trim().isEmpty() || content == null || content.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Both title and content are required"));
        }

        User author = null;
        if (payload.containsKey("authorId") && payload.get("authorId") != null) {
            Long authorId = Long.valueOf(payload.get("authorId").toString());
            author = userRepository.findById(authorId).orElse(null);
        }

        DiscussionPost newPost = new DiscussionPost(title.trim(), content.trim(), groupOpt.get(), author);
        DiscussionPost saved = postRepository.save(newPost);

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    /**
     * List all posts within a group, sorted chronologically with newest first.
     * GET /groups/{groupId}/posts
     */
    @GetMapping("/groups/{groupId}/posts")
    public ResponseEntity<?> getPostsByGroup(@PathVariable Long groupId) {
        if (!groupRepository.existsById(groupId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Group not found with id " + groupId));
        }
        List<DiscussionPost> posts = postRepository.findByGroupIdOrderByCreatedAtDesc(groupId);
        return ResponseEntity.ok(posts);
    }

    /**
     * Get a specific discussion post by ID.
     * GET /posts/{id}
     */
    @GetMapping("/posts/{id}")
    public ResponseEntity<?> getPostById(@PathVariable Long id) {
        Optional<DiscussionPost> post = postRepository.findById(id);
        if (post.isPresent()) {
            return ResponseEntity.ok(post.get());
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Post not found with id " + id));
    }

    /**
     * Edit a discussion post's title or content.
     * PUT /posts/{id}
     */
    @PutMapping("/posts/{id}")
    public ResponseEntity<?> updatePost(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        Optional<DiscussionPost> opt = postRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Post not found"));
        }

        DiscussionPost post = opt.get();
        if (payload.containsKey("title") && payload.get("title") != null) {
            post.setTitle((String) payload.get("title"));
        }
        if (payload.containsKey("content") && payload.get("content") != null) {
            post.setContent((String) payload.get("content"));
        }

        DiscussionPost updated = postRepository.save(post);
        return ResponseEntity.ok(updated);
    }

    /**
     * Delete a discussion post.
     * DELETE /posts/{id}
     */
    @DeleteMapping("/posts/{id}")
    public ResponseEntity<?> deletePost(@PathVariable Long id) {
        if (!postRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Post not found"));
        }
        postRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Post deleted successfully"));
    }
}
