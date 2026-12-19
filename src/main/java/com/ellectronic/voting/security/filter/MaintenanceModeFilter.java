package com.ellectronic.voting.security.filter;

import com.ellectronic.voting.common.enums.RoleName;
import com.ellectronic.voting.security.handler.SecurityErrorWriter;
import com.ellectronic.voting.security.user.AppUserDetails;
import com.ellectronic.voting.system.service.SystemSettingService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class MaintenanceModeFilter extends OncePerRequestFilter {

  private final SystemSettingService systemSettingService;

  public MaintenanceModeFilter(SystemSettingService systemSettingService) {
    this.systemSettingService = systemSettingService;
  }

  @Override
  protected void doFilterInternal(
    HttpServletRequest request,
    HttpServletResponse response,
    FilterChain filterChain
  ) throws ServletException, IOException {

    if (!systemSettingService.isMaintenanceModeEnabled()) {
      filterChain.doFilter(request, response);
      return;
    }

    if (isExemptEndpoint(request) || isAuthenticatedAdministrator()) {
      filterChain.doFilter(request, response);
      return;
    }

    SecurityErrorWriter.write(
      response,
      HttpStatus.SERVICE_UNAVAILABLE,
      systemSettingService.getMaintenanceMessage()
    );
  }

  private boolean isExemptEndpoint(HttpServletRequest request) {
    String path = resolvePath(request);
    if ("/actuator/health".equals(path) || path.startsWith("/actuator/health/")) {
      return true;
    }
    if (HttpMethod.POST.matches(request.getMethod())) {
      return "/api/auth/admin-login".equals(path)
        || "/api/auth/forgot-password".equals(path)
        || "/api/auth/reset-password".equals(path);
    }
    return HttpMethod.PUT.matches(request.getMethod())
      && "/api/auth/change-password".equals(path);
  }

  private String resolvePath(HttpServletRequest request) {
    String servletPath = request.getServletPath();
    if (servletPath != null && !servletPath.isEmpty()) {
      return servletPath;
    }
    String requestUri = request.getRequestURI();
    String contextPath = request.getContextPath();
    if (requestUri != null && contextPath != null && !contextPath.isEmpty() && requestUri.startsWith(contextPath)) {
      return requestUri.substring(contextPath.length());
    }
    return requestUri == null ? "" : requestUri;
  }

  private boolean isAuthenticatedAdministrator() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null
      || !authentication.isAuthenticated()
      || authentication instanceof AnonymousAuthenticationToken) {
      return false;
    }
    if (authentication.getPrincipal() instanceof AppUserDetails principal) {
      return principal.hasAnyRole(RoleName.ADMIN, RoleName.SUPER_ADMIN);
    }
    return authentication.getAuthorities().stream()
      .map(authority -> authority.getAuthority())
      .anyMatch(auth -> "ROLE_ADMIN".equals(auth) || "ROLE_SUPER_ADMIN".equals(auth));
  }
}
