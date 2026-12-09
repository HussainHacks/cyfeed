package com.cs309.exp1.controller;

import com.cs309.exp1.model.DiscussionGroup;
import com.cs309.exp1.model.GroupMember;
import com.cs309.exp1.model.User;
import com.cs309.exp1.repository.DiscussionGroupRepository;
import com.cs309.exp1.repository.GroupMemberRepository;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DiscussionGroupController
 * REST controller for managing discussion groups, membership registration, and member queries.
 * 
 * @author Syed Hussain (syedhuss)
 */
@RestController
@RequestMapping("/groups")
public class DiscussionGroupController {

    @Autowired
    private DiscussionGroupRepository groupRepository;

    @Autowired
    private GroupMemberRepository memberRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * List all discussion groups, with optional search and category filters.
     * GET /groups
     * GET /groups?category=Academics
     * GET /groups?search=Science
     */
    @GetMapping
    public ResponseEntity<List<DiscussionGroup>> getAllGroups(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search) {

        if (category != null && !category.trim().isEmpty()) {
            return ResponseEntity.ok(groupRepository.findByCategoryIgnoreCase(category.trim()));
        }
        if (search != null && !search.trim().isEmpty()) {
            return ResponseEntity.ok(groupRepository.findByNameContainingIgnoreCase(search.trim()));
        }
        return ResponseEntity.ok(groupRepository.findAll());
    }

    /**
     * Get details of a single discussion group by ID.
     * GET /groups/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getGroupById(@PathVariable Long id) {
        Optional<DiscussionGroup> group = groupRepository.findById(id);
        if (group.isPresent()) {
            return ResponseEntity.ok(group.get());
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "Discussion group not found with id " + id));
    }

    /**
     * Create a new discussion group and automatically assign creator as OWNER.
     * POST /groups
     * Body: { "name": "CS 309 Study", "description": "Group for project prep", "category": "Academics", "creatorId": 1 }
     */
    @PostMapping
    public ResponseEntity<?> createGroup(@RequestBody Map<String, Object> payload) {
        String name = (String) payload.get("name");
        String description = (String) payload.get("description");
        String category = (String) payload.get("category");

        if (name == null || name.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Group name is required"));
        }

        if (groupRepository.findByName(name.trim()).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Group name already exists"));
        }

        User creator = null;
        if (payload.containsKey("creatorId") && payload.get("creatorId") != null) {
            Long creatorId = Long.valueOf(payload.get("creatorId").toString());
            creator = userRepository.findById(creatorId).orElse(null);
        }

        DiscussionGroup newGroup = new DiscussionGroup(name.trim(), description, (category != null ? category : "General"), creator);
        DiscussionGroup savedGroup = groupRepository.save(newGroup);

        // Automatically assign creator as OWNER in group_members table
        if (creator != null) {
            GroupMember ownerMembership = new GroupMember(savedGroup, creator, "OWNER");
            memberRepository.save(ownerMembership);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(savedGroup);
    }

    /**
     * Update an existing group's information.
     * PUT /groups/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateGroup(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        Optional<DiscussionGroup> opt = groupRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Group not found"));
        }

        DiscussionGroup group = opt.get();
        if (payload.containsKey("name") && payload.get("name") != null) {
            group.setName((String) payload.get("name"));
        }
        if (payload.containsKey("description")) {
            group.setDescription((String) payload.get("description"));
        }
        if (payload.containsKey("category") && payload.get("category") != null) {
            group.setCategory((String) payload.get("category"));
        }

        DiscussionGroup updated = groupRepository.save(group);
        return ResponseEntity.ok(updated);
    }

    /**
     * Delete a discussion group.
     * DELETE /groups/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteGroup(@PathVariable Long id) {
        if (!groupRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Group not found"));
        }
        groupRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Discussion group deleted successfully"));
    }

    /**
     * Join a discussion group.
     * POST /groups/{groupId}/join/{userId}
     */
    @PostMapping("/{groupId}/join/{userId}")
    public ResponseEntity<?> joinGroup(@PathVariable Long groupId, @PathVariable Long userId) {
        Optional<DiscussionGroup> groupOpt = groupRepository.findById(groupId);
        if (groupOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Group not found"));
        }
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }

        if (memberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            return ResponseEntity.badRequest().body(Map.of("message", "User is already a member of this group"));
        }

        GroupMember membership = new GroupMember(groupOpt.get(), userOpt.get(), "MEMBER");
        GroupMember saved = memberRepository.save(membership);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Successfully joined group",
                "groupId", groupId,
                "userId", userId,
                "role", saved.getRole()
        ));
    }

    /**
     * Leave a discussion group.
     * DELETE /groups/{groupId}/leave/{userId}
     */
    @DeleteMapping("/{groupId}/leave/{userId}")
    public ResponseEntity<?> leaveGroup(@PathVariable Long groupId, @PathVariable Long userId) {
        if (!memberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            return ResponseEntity.badRequest().body(Map.of("error", "User is not a member of this group"));
        }

        memberRepository.deleteByGroupIdAndUserId(groupId, userId);
        return ResponseEntity.ok(Map.of("message", "Successfully left group"));
    }

    /**
     * List all members of a discussion group.
     * GET /groups/{groupId}/members
     */
    @GetMapping("/{groupId}/members")
    public ResponseEntity<?> getGroupMembers(@PathVariable Long groupId) {
        if (!groupRepository.existsById(groupId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Group not found"));
        }
        List<GroupMember> members = memberRepository.findByGroupId(groupId);
        return ResponseEntity.ok(members);
    }

    /**
     * List all discussion groups joined by a specific user.
     * GET /groups/user/{userId}
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserGroups(@PathVariable Long userId) {
        List<GroupMember> memberships = memberRepository.findByUserId(userId);
        List<DiscussionGroup> groups = new ArrayList<>();
        for (GroupMember m : memberships) {
            if (m.getGroup() != null) {
                groups.add(m.getGroup());
            }
        }
        return ResponseEntity.ok(groups);
    }
}
