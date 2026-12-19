package com.ellectronic.voting.system.dto;

import com.ellectronic.voting.common.dto.UserSummaryResponse;
import com.ellectronic.voting.system.entity.SystemSetting;
import com.ellectronic.voting.system.enums.SystemSettingKey;

import java.time.LocalDateTime;
import java.util.UUID;

public record SystemSettingResponse(
  UUID id,
  String key,
  String value,
  String valueType,
  String description,
  UserSummaryResponse updatedBy,
  LocalDateTime createdAt,
  LocalDateTime updatedAt
) {

  public static SystemSettingResponse from(SystemSetting setting, SystemSettingKey keyDefinition) {
    return new SystemSettingResponse(
      setting.getId(),
      setting.getSettingKey(),
      setting.getSettingValue(),
      keyDefinition.valueType().name(),
      setting.getDescription(),
      UserSummaryResponse.from(setting.getUpdatedBy()),
      setting.getCreatedAt(),
      setting.getUpdatedAt()
    );
  }
}
