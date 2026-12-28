package com.ellectronic.voting.system.service;

import com.ellectronic.voting.audit.service.AdminAuditService;
import com.ellectronic.voting.auth.entity.User;
import com.ellectronic.voting.common.enums.AuditAction;
import com.ellectronic.voting.common.enums.AuditOutcome;
import com.ellectronic.voting.common.exception.BusinessRuleException;
import com.ellectronic.voting.common.exception.ResourceNotFoundException;
import com.ellectronic.voting.security.service.CurrentUserService;
import com.ellectronic.voting.system.dto.SystemSettingResponse;
import com.ellectronic.voting.system.dto.UpdateSystemSettingRequest;
import com.ellectronic.voting.system.entity.SystemSetting;
import com.ellectronic.voting.system.enums.SystemSettingKey;
import com.ellectronic.voting.system.repository.SystemSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SystemSettingService {

  private final SystemSettingRepository settingRepository;
  private final CurrentUserService currentUserService;
  private final AdminAuditService adminAuditService;
  private final Clock clock;

  public SystemSettingService(
    SystemSettingRepository settingRepository,
    CurrentUserService currentUserService,
    AdminAuditService adminAuditService,
    Clock clock
  ) {
    this.settingRepository = settingRepository;
    this.currentUserService = currentUserService;
    this.adminAuditService = adminAuditService;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<SystemSettingResponse> listAll() {
    Map<String, SystemSetting> persistedByKey = new LinkedHashMap<>();
    for (SystemSetting setting : settingRepository.findAllByOrderBySettingKeyAsc()) {
      persistedByKey.put(setting.getSettingKey(), setting);
    }

    List<SystemSettingResponse> responses = new ArrayList<>();
    for (SystemSettingKey key : SystemSettingKey.values()) {
      SystemSetting persisted = persistedByKey.get(key.name());
      if (persisted != null) {
        responses.add(SystemSettingResponse.from(persisted, key));
      } else {
        responses.add(defaultResponse(key));
      }
    }
    responses.sort(Comparator.comparing(SystemSettingResponse::key));
    return responses;
  }

  @Transactional(readOnly = true)
  public SystemSettingResponse getByKey(String rawKey) {
    SystemSettingKey key = SystemSettingKey.fromKey(rawKey)
      .orElseThrow(() -> new ResourceNotFoundException("System setting was not found."));

    return settingRepository.findBySettingKey(key.name())
      .map(setting -> SystemSettingResponse.from(setting, key))
      .orElseGet(() -> defaultResponse(key));
  }

  @Transactional
  public SystemSettingResponse update(String rawKey, UpdateSystemSettingRequest request) {
    SystemSettingKey key = SystemSettingKey.fromKey(rawKey)
      .orElseThrow(() -> new BusinessRuleException("Unsupported or restricted system setting key."));

    String normalizedValue = key.validateAndNormalize(request == null ? null : request.value());
    User administrator = currentUserService.requireAuthenticatedUser();
    LocalDateTime now = LocalDateTime.now(clock);

    SystemSetting setting = settingRepository.findBySettingKeyForUpdate(key.name())
      .orElseGet(() -> new SystemSetting(key.name(), key.defaultValue(), key.description(), administrator, now));
    setting.updateValue(normalizedValue, administrator, now);

    SystemSetting saved = settingRepository.saveAndFlush(setting);

    if (adminAuditService != null) {
      adminAuditService.record(
        administrator,
        AuditAction.SYSTEM_SETTING_UPDATE,
        "SYSTEM_SETTING",
        saved.getId(),
        null,
        AuditOutcome.SUCCESS,
        "key=" + key.name() + ", value=" + normalizedValue 
      );
    }

    return SystemSettingResponse.from(saved, key);
  }

  @Transactional(readOnly = true)
  public boolean isMaintenanceModeEnabled() {
    return getBoolean(SystemSettingKey.MAINTENANCE_MODE);
  }

  @Transactional(readOnly = true)
  public String getMaintenanceMessage() {
    return getString(SystemSettingKey.MAINTENANCE_MESSAGE);
  }

  @Transactional(readOnly = true)
  public boolean isStudentRegistrationEnabled() {
    return getBoolean(SystemSettingKey.STUDENT_REGISTRATION_ENABLED);
  }

  @Transactional(readOnly = true)
  public boolean isContestantApplicationsEnabled() {
    return getBoolean(SystemSettingKey.CONTESTANT_APPLICATIONS_ENABLED);
  }

  @Transactional(readOnly = true)
  public boolean isElectionAnnouncementsEnabled() {
    return getBoolean(SystemSettingKey.ELECTION_ANNOUNCEMENTS_ENABLED);
  }

  private boolean getBoolean(SystemSettingKey key) {
    String value = getString(key);
    return Boolean.parseBoolean(value);
  }

  private String getString(SystemSettingKey key) {
    return settingRepository.findBySettingKey(key.name())
      .map(SystemSetting::getSettingValue)
      .filter(value -> !value.isBlank())
      .orElse(key.defaultValue());
  }

  private SystemSettingResponse defaultResponse(SystemSettingKey key) {
    return new SystemSettingResponse(
      null,
      key.name(),
      key.defaultValue(),
      key.valueType().name(),
      key.description(),
      null,
      null,
      null
    );
  }
}
