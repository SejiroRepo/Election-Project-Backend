package com.ellectronic.voting.config;

import com.ellectronic.voting.security.filter.JwtAuthenticationFilter;
import com.ellectronic.voting.security.filter.MaintenanceModeFilter;
import com.ellectronic.voting.security.filter.PasswordChangeRequiredFilter;
import com.ellectronic.voting.security.handler.CustomAccessDeniedHandler;
import com.ellectronic.voting.security.handler.CustomAuthenticationEntryPoint;
import com.ellectronic.voting.security.user.AccountStatusUserDetailsChecker;
import com.ellectronic.voting.auth.oauth.service.OAuthLinkStateService;
import com.ellectronic.voting.auth.oauth.web.LinkAwareOAuthAuthorizationRequestResolver;
import com.ellectronic.voting.auth.oauth.web.OAuthAuthenticationFailureHandler;
import com.ellectronic.voting.auth.oauth.web.OAuthAuthenticationSuccessHandler;
import com.ellectronic.voting.auth.oauth.web.OAuthRateLimitFilter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(FrontendProperties.class)
public class SecurityConfig {

  @Bean
  public CorsConfigurationSource corsConfigurationSource(
    FrontendProperties frontendProperties,
    Environment environment
  ) {
    boolean productionProfile = Arrays.stream(environment.getActiveProfiles())
      .anyMatch(profile -> profile.equalsIgnoreCase("prod") || profile.equalsIgnoreCase("production"));
    if (productionProfile && frontendProperties.isLoopbackOrigin()) {
      throw new IllegalStateException("FRONTEND_URL must not use a loopback origin in production.");
    }

    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOrigins(List.of(frontendProperties.url()));
    configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
    configuration.setAllowCredentials(true);
    configuration.setMaxAge(3600L);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  @Primary
  public AuthenticationManager authenticationManager(
    UserDetailsService userDetailsService,
    PasswordEncoder passwordEncoder
  ) {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
    provider.setPasswordEncoder(passwordEncoder);
    provider.setPreAuthenticationChecks(new AccountStatusUserDetailsChecker());
    provider.setHideUserNotFoundExceptions(true);
    return new ProviderManager(provider);
  }

  @Bean
  public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter filter) {
    FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  public FilterRegistrationBean<PasswordChangeRequiredFilter> passwordChangeFilterRegistration(
    PasswordChangeRequiredFilter filter
  ) {
    FilterRegistrationBean<PasswordChangeRequiredFilter> registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  public FilterRegistrationBean<MaintenanceModeFilter> maintenanceModeFilterRegistration(
    MaintenanceModeFilter filter
  ) {
    FilterRegistrationBean<MaintenanceModeFilter> registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  public FilterRegistrationBean<OAuthRateLimitFilter> oauthRateLimitFilterRegistration(
    OAuthRateLimitFilter filter
  ) {
    FilterRegistrationBean<OAuthRateLimitFilter> registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  public SecurityFilterChain securityFilterChain(
    HttpSecurity http,
    CorsConfigurationSource corsConfigurationSource,
    JwtAuthenticationFilter jwtAuthenticationFilter,
    PasswordChangeRequiredFilter passwordChangeRequiredFilter,
    MaintenanceModeFilter maintenanceModeFilter,
    OAuthRateLimitFilter oauthRateLimitFilter,
    ObjectProvider<ClientRegistrationRepository> clientRegistrationRepositories,
    OAuthLinkStateService oauthLinkStateService,
    OAuthAuthenticationSuccessHandler oauthSuccessHandler,
    OAuthAuthenticationFailureHandler oauthFailureHandler,
    CustomAuthenticationEntryPoint authenticationEntryPoint,
    CustomAccessDeniedHandler accessDeniedHandler
  ) throws Exception {

    http
      .csrf(csrf -> csrf.disable())
      .cors(cors -> cors.configurationSource(corsConfigurationSource))
      .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
      .formLogin(form -> form.disable())
      .httpBasic(basic -> basic.disable())
      .exceptionHandling(exceptions -> exceptions
        .authenticationEntryPoint(authenticationEntryPoint)
        .accessDeniedHandler(accessDeniedHandler)
      )
      .authorizeHttpRequests(auth -> auth
        .requestMatchers(HttpMethod.POST, "/api/auth/student-register").permitAll()
        .requestMatchers(HttpMethod.POST, "/api/auth/student-login").permitAll()
        .requestMatchers(HttpMethod.POST, "/api/auth/admin-login").permitAll()
        .requestMatchers(HttpMethod.POST, "/api/auth/oauth2/exchange").permitAll()
        .requestMatchers(HttpMethod.POST, "/api/auth/oauth2/complete-registration").permitAll()
        .requestMatchers("/oauth2/authorization/**", "/login/oauth2/code/**").permitAll()
        .requestMatchers(HttpMethod.POST, "/api/auth/forgot-password").permitAll()
        .requestMatchers(HttpMethod.POST, "/api/auth/reset-password").permitAll()
        .requestMatchers("/actuator/health").permitAll()
        .anyRequest().authenticated()
      )
      .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
      .addFilterBefore(oauthRateLimitFilter, JwtAuthenticationFilter.class)
      .addFilterAfter(passwordChangeRequiredFilter, JwtAuthenticationFilter.class)
      .addFilterAfter(maintenanceModeFilter, PasswordChangeRequiredFilter.class);

    ClientRegistrationRepository clientRegistrationRepository =
      clientRegistrationRepositories.getIfAvailable();
    if (clientRegistrationRepository != null) {
      OAuth2AuthorizationRequestResolver requestResolver =
        new LinkAwareOAuthAuthorizationRequestResolver(
          clientRegistrationRepository,
          oauthLinkStateService
        );
      http.oauth2Login(oauth -> oauth
        .authorizationEndpoint(endpoint -> endpoint.authorizationRequestResolver(requestResolver))
        .successHandler(oauthSuccessHandler)
        .failureHandler(oauthFailureHandler)
      );
    }

    return http.build();
  }
}