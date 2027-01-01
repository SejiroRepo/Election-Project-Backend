package com.ellectronic.voting.auth.oauth.repository;

import com.ellectronic.voting.auth.oauth.entity.OAuthRegistrationTicket;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;
import java.time.LocalDateTime;

public interface OAuthRegistrationTicketRepository extends JpaRepository<OAuthRegistrationTicket, UUID> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select ticket from OAuthRegistrationTicket ticket where ticket.tokenHash = :tokenHash")
  Optional<OAuthRegistrationTicket> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

  @Modifying
  @Query("""
    update OAuthRegistrationTicket ticket
    set ticket.consumedAt = :now
    where ticket.user.id = :userId
      and ticket.consumedAt is null
      and ticket.expiresAt > :now
    """)
  int invalidateActiveForUser(@Param("userId") UUID userId, @Param("now") LocalDateTime now);
}
