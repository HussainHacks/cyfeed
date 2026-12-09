package com.cs309.exp1.repository;

import com.cs309.exp1.model.Event;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * EventRepository
 * Spring Data JPA Repository for performing database CRUD operations on Event entity in H2.
 */
@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    java.util.Optional<Event> lockById(@Param("id") Long id);

    Event findByid(long id);

    List<Event> findByStartTimeBetweenAndStartNotifiedFalseAndCancelledFalse(LocalDateTime from, LocalDateTime to);

    @Transactional
    void deleteByid(long id);

    @Query("SELECT e FROM Event e WHERE e.org.id = :id ORDER BY e.startTime ASC")
    List<Event> findByOrgIdOrderByStartTimeAsc(@Param("id") Long id);

}
