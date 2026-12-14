package com.ellectronic.voting.election.repository;

import com.ellectronic.voting.election.entity.ElectionCategory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ElectionCategoryRepository extends JpaRepository<ElectionCategory, UUID> {

  boolean existsByName(String name);

  @EntityGraph(attributePaths = "createdBy")
  List<ElectionCategory> findAllByOrderByNameAsc();
}