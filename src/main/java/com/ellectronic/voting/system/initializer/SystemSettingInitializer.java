package com.ellectronic.voting.system.initializer;

import com.ellectronic.voting.system.entity.SystemSetting;
import com.ellectronic.voting.system.enums.SystemSettingKey;
import com.ellectronic.voting.system.repository.SystemSettingRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
@Order(3)
public class SystemSettingInitializer implements CommandLineRunner {

  private final SystemSettingRepository systemSettingRepository;
  private final Clock clock;

  public SystemSettingInitializer(SystemSettingRepository systemSettingRepository, Clock clock) {
    this.systemSettingRepository = systemSettingRepository;
    this.clock = clock;
  }

  @Override
  @Transactional
  public void run(String... args) {
    LocalDateTime now = LocalDateTime.now(clock);
    for (SystemSettingKey key : SystemSettingKey.values()) {
      if (!systemSettingRepository.existsBySettingKey(key.name())) {
        systemSettingRepository.save(new SystemSetting(
          key.name(),
          key.defaultValue(),
          key.description(),
          null,
          now
        ));
      }
    }
  }
}
