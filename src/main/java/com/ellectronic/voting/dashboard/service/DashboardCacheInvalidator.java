package com.ellectronic.voting.dashboard.service;

import com.ellectronic.voting.config.DashboardCacheConfig;
import com.ellectronic.voting.dashboard.event.DashboardCacheChangedEvent;
import com.ellectronic.voting.notification.event.AudienceAnnouncementEvent;
import com.ellectronic.voting.notification.event.ElectionAnnouncementEvent;
import com.ellectronic.voting.notification.event.NotificationRequestedEvent;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class DashboardCacheInvalidator {

  private final CacheManager cacheManager;

  public DashboardCacheInvalidator(CacheManager cacheManager) {
    this.cacheManager = cacheManager;
  }

  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void invalidateAudit(DashboardCacheChangedEvent event) {
    evictAdmin();
    if (event.affectedStudentId() != null) {
      evictStudent(event.affectedStudentId());
    }
    if (event.clearStudentCaches()) {
      clearStudents();
    }
  }

  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void invalidateDirect(NotificationRequestedEvent event) {
    evictAdmin();
    evictStudent(event.recipientId());
  }

  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void invalidateElection(ElectionAnnouncementEvent event) {
    evictAdmin();
    clearStudents();
  }

  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void invalidateAnnouncement(AudienceAnnouncementEvent event) {
    evictAdmin();
    clearStudents();
  }

  private void evictAdmin() {
    var cache = cacheManager.getCache(DashboardCacheConfig.ADMIN_DASHBOARD_CACHE);
    if (cache != null) {
      cache.evict("shared");
    }
  }

  private void evictStudent(java.util.UUID studentId) {
    var cache = cacheManager.getCache(DashboardCacheConfig.STUDENT_DASHBOARD_CACHE);
    if (cache != null) {
      cache.evict(studentId);
    }
  }

  private void clearStudents() {
    var cache = cacheManager.getCache(DashboardCacheConfig.STUDENT_DASHBOARD_CACHE);
    if (cache != null) {
      cache.clear();
    }
  }
}
