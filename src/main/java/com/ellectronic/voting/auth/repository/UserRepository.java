package com.ellectronic.voting.auth.repository;

import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AccountStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<User> findByMatricNumber(String matricNumber);

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findWithAuthoritiesById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByMatricNumber(String matricNumber);

    boolean existsByEmail(String email);

    @Query("""
      select count(distinct u)
      from User u
      join u.roles r
      where u.accountStatus = com.ellectronic.voting.common.enums.AccountStatus.ACTIVE
        and r.name = com.ellectronic.voting.common.enums.RoleName.STUDENT
      """)
    long countEligibleStudents();

    @Query("""
      select distinct u
      from User u
      join u.roles r
      where u.accountStatus = com.ellectronic.voting.common.enums.AccountStatus.ACTIVE
        and r.name = :roleName
      """)
    java.util.List<User> findActiveUsersByRole(
      @Param("roleName") com.ellectronic.voting.common.enums.RoleName roleName
    );

    @Query("""
      select distinct u
      from User u
      join u.roles r
      where u.accountStatus = com.ellectronic.voting.common.enums.AccountStatus.ACTIVE
      """)
    java.util.List<User> findActiveUsers();

    @Query("""
      select count(distinct u)
      from User u
      join u.roles r
      where r.name = com.ellectronic.voting.common.enums.RoleName.STUDENT
      """)
    long countStudents();

    @Query("""
      select count(distinct u)
      from User u
      join u.roles r
      where r.name = com.ellectronic.voting.common.enums.RoleName.STUDENT
        and u.accountStatus = :accountStatus
      """)
    long countStudentsByStatus(@Param("accountStatus") AccountStatus accountStatus);
}
