package com.ellectronic.voting.dashboard.event;

import java.util.UUID;

public record DashboardCacheChangedEvent(
  UUID affectedStudentId,
  boolean clearStudentCaches
) {
}
