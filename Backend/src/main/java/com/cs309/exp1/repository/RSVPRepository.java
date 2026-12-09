package com.cs309.exp1.repository;

import com.cs309.exp1.model.RSVP;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
public interface RSVPRepository extends JpaRepository<RSVP, Long> {

    List<RSVP> findByUserIdOrderByCreatedAtAsc(Long userId);

    java.util.Optional<RSVP> findByEventIdAndUserId(Long eventId, Long userId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RSVP r WHERE r.id = :id")
    java.util.Optional<RSVP> lockById(@Param("id") Long id);

    boolean existsByEventIdAndUserId(Long eventId, Long userId);

    @Query("SELECT COUNT(r) FROM RSVP r WHERE r.eventId = :eventId")
    long countByEvent(@Param("eventId") Long eventId);

    long countByEventId(Long eventId);

    List<RSVP> findByEventIdOrderByCreatedAtAsc(Long eventId);

    @Transactional
    void deleteByEventIdAndUserId(Long eventId, Long userId);

    @Transactional
    void deleteByEventId(Long eventId);

    @Transactional
    void deleteByUserId(Long userId);
}
