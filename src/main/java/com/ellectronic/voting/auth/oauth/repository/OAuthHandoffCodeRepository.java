package com.ellectronic.voting.auth.oauth.repository;

import com.ellectronic.voting.auth.oauth.entity.OAuthHandoffCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface OAuthHandoffCodeRepository extends JpaRepository<OAuthHandoffCode, UUID> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @EntityGraph(attributePaths = {"user", "user.roles", "user.roles.permissions", "user.permissions"})
  @Query("select code from OAuthHandoffCode code where code.tokenHash = :tokenHash")
  Optional<OAuthHandoffCode> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);
}
