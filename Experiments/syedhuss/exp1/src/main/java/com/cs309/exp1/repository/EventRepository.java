package com.cs309.exp1.repository;

import com.cs309.exp1.model.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * EventRepository
 * Spring Data JPA Repository for performing database CRUD operations on Event entity in H2.
 */
@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
}
