package com.ellectronic.voting.auth.oauth.service;

import com.ellectronic.voting.auth.oauth.OAuthProvider;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class OAuthLinkStateService {

  private static final String PENDING_LINK_ATTRIBUTE = "oauth.pending-link";
  private static final String LINK_STATES_ATTRIBUTE = "oauth.link-states";
  private static final long LINK_WINDOW_MINUTES = 5;

  private final Clock clock;

  public OAuthLinkStateService(Clock clock) {
    this.clock = clock;
  }

  public void begin(HttpServletRequest request, OAuthProvider provider, UUID userId) {
    request.getSession(true).setAttribute(
      PENDING_LINK_ATTRIBUTE,
      new PendingLink(provider, userId, LocalDateTime.now(clock))
    );
  }

  public void bindAuthorizationState(
    HttpServletRequest request,
    OAuthProvider provider,
    String state
  ) {
    HttpSession session = request.getSession(false);
    if (session == null) {
      return;
    }

    Object marker = session.getAttribute(PENDING_LINK_ATTRIBUTE);
    if (!(marker instanceof PendingLink pendingLink)) {
      return;
    }
    if (pendingLink.provider() != provider
      || !pendingLink.createdAt().plusMinutes(LINK_WINDOW_MINUTES).isAfter(LocalDateTime.now(clock))) {
      session.removeAttribute(PENDING_LINK_ATTRIBUTE);
      return;
    }

    @SuppressWarnings("unchecked")
    Map<String, BoundLink> linkStates = (Map<String, BoundLink>) session.getAttribute(LINK_STATES_ATTRIBUTE);
    if (linkStates == null) {
      linkStates = new HashMap<>();
      session.setAttribute(LINK_STATES_ATTRIBUTE, linkStates);
    }
    linkStates.put(state, new BoundLink(provider, pendingLink.userId(), pendingLink.createdAt()));
    session.removeAttribute(PENDING_LINK_ATTRIBUTE);
  }

  public Optional<UUID> consume(HttpServletRequest request, String state, OAuthProvider provider) {
    HttpSession session = request.getSession(false);
    if (session == null || state == null) {
      return Optional.empty();
    }

    Object value = session.getAttribute(LINK_STATES_ATTRIBUTE);
    if (!(value instanceof Map<?, ?> linkStates)) {
      return Optional.empty();
    }

    Object link = linkStates.remove(state);
    if (linkStates.isEmpty()) {
      session.removeAttribute(LINK_STATES_ATTRIBUTE);
    }
    if (!(link instanceof BoundLink boundLink)
      || boundLink.provider() != provider
      || !boundLink.createdAt().plusMinutes(LINK_WINDOW_MINUTES).isAfter(LocalDateTime.now(clock))) {
      return Optional.empty();
    }
    return Optional.of(boundLink.userId());
  }

  private record PendingLink(OAuthProvider provider, UUID userId, LocalDateTime createdAt) {
  }

  private record BoundLink(OAuthProvider provider, UUID userId, LocalDateTime createdAt) {
  }
}
