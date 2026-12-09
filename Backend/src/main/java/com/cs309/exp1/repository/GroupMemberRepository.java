package com.cs309.exp1.repository;

import com.cs309.exp1.model.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * GroupMemberRepository
 * Spring Data JPA repository managing group membership relationships.
 * 
 * @author Syed Hussain (syedhuss)
 */
@Repository
public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    List<GroupMember> findByGroupId(Long groupId);

    List<GroupMember> findByUserId(Long userId);

    Optional<GroupMember> findByGroupIdAndUserId(Long groupId, Long userId);

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);

    @Transactional
    void deleteByGroupIdAndUserId(Long groupId, Long userId);
}
