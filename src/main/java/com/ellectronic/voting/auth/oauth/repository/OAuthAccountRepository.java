package com.ellectronic.voting.auth.oauth.repository;

import com.ellectronic.voting.auth.oauth.OAuthProvider;
import com.ellectronic.voting.auth.oauth.entity.OAuthAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OAuthAccountRepository extends JpaRepository<OAuthAccount, UUID> {

  @EntityGraph(attributePaths = {"user", "user.roles", "user.roles.permissions", "user.permissions"})
  Optional<OAuthAccount> findByProviderAndProviderSubjectId(
    OAuthProvider provider,
    String providerSubjectId
  );

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("""
    select account from OAuthAccount account
    where account.provider = :provider
      and account.providerSubjectId = :subject
    """)
  Optional<OAuthAccount> findByIdentityForUpdate(
    @Param("provider") OAuthProvider provider,
    @Param("subject") String providerSubjectId
  );

  List<OAuthAccount> findAllByUserId(UUID userId);

  long countByUserId(UUID userId);

  boolean existsByProviderAndProviderSubjectId(OAuthProvider provider, String providerSubjectId);

  void deleteByProviderAndUserId(OAuthProvider provider, UUID userId);
}
