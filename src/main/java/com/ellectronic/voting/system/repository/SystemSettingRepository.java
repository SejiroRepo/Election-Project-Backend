package com.ellectronic.voting.system.repository;

import com.ellectronic.voting.system.entity.SystemSetting;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SystemSettingRepository extends JpaRepository<SystemSetting, UUID> {

  @EntityGraph(attributePaths = "updatedBy")
  Optional<SystemSetting> findBySettingKey(String settingKey);

  @EntityGraph(attributePaths = "updatedBy")
  List<SystemSetting> findAllByOrderBySettingKeyAsc();

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT s FROM SystemSetting s WHERE s.settingKey = :settingKey")
  Optional<SystemSetting> findBySettingKeyForUpdate(@Param("settingKey") String settingKey);

  boolean existsBySettingKey(String settingKey);
}
