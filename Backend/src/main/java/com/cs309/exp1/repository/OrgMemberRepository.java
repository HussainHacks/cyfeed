package com.cs309.exp1.repository;

import com.cs309.exp1.model.OrgMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrgMemberRepository extends JpaRepository<OrgMember, Long> {

    List<OrgMember> findByOrgIdOrderByJoinedAtAsc(Long orgId);

    List <OrgMember> findByUserId(Long Id);

    Optional<OrgMember> findByOrgIdAndUserId(Long orgId, Long userId);

    boolean existsByOrgIdAndRole(Long orgId, String role);

}