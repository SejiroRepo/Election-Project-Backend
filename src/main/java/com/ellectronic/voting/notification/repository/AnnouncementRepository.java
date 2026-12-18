package com.ellectronic.voting.notification.repository;

import com.ellectronic.voting.notification.entity.Announcement;
import com.ellectronic.voting.notification.enums.AnnouncementRecipientType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {

  @EntityGraph(attributePaths = {"election", "createdBy"})
  @Query("""
    select a
    from Announcement a
    where (:recipientType is null or a.recipientType = :recipientType)
      and (:electionId is null or a.election.id = :electionId)
    """)
  Page<Announcement> findHistory(
    @Param("recipientType") AnnouncementRecipientType recipientType,
    @Param("electionId") UUID electionId,
    Pageable pageable
  );
}
