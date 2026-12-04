package edu.ysu.officeque.security;

import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.repository.UserAccountRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import java.util.List;
import java.util.Locale;

/**
 * Session-based security. Users sign in with their YSU email and password through POST /api/auth/login;
 * passwords are BCrypt hashes. CSRF protection uses the XSRF-TOKEN cookie / X-XSRF-TOKEN header pair.
 * Authorization is also re-checked inside every service method (defence in depth, NFR-03).
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public AuthenticationManager authenticationManager(AccountUserDetailsService details, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(details);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository contexts,
                                                   @Value("${officeque.sso.enabled:false}") boolean sso,
                                                   ObjectProvider<ClientRegistrationRepository> registrations,
                                                   UserAccountRepository users) throws Exception {
        http
            .securityContext(c -> c.securityContextRepository(contexts))
            .csrf(csrf -> csrf
                    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                    .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler()))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
            .headers(h -> h
                    .contentSecurityPolicy(csp -> csp.policyDirectives(
                            "default-src 'self'; img-src 'self' data: blob:; style-src 'self' 'unsafe-inline'; " +
                            "font-src 'self' data:; script-src 'self'; connect-src 'self'; frame-ancestors 'none'; form-action 'self'"))
                    .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN)))
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/", "/index.html", "/assets/**", "/*.svg", "/*.png", "/*.ico", "/error").permitAll()
                  .requestMatchers(
        "/api/auth/login",
        "/api/auth/register",
        "/api/auth/config",
        "/api/auth/otp/send"
).permitAll()
                    .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()
                    .requestMatchers("/api/admin/**").hasRole("ADMIN")
                    .requestMatchers("/api/**").authenticated()
                    .anyRequest().permitAll())
            .exceptionHandling(e -> e
                    .defaultAuthenticationEntryPointFor(new JsonEntryPoint(), request -> true)
                    .accessDeniedHandler((request, response, ex) -> {
                        response.setStatus(HttpStatus.FORBIDDEN.value());
                        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                        String msg = ex instanceof org.springframework.security.web.csrf.CsrfException
                                ? "Your session security token expired. Refresh the page and try again."
                                : "You do not have permission to do this";
                        response.getWriter().write("{\"error\":\"" + msg + "\",\"status\":403}");
                    }))
            .logout(l -> l.logoutUrl("/api/auth/logout")
                    .invalidateHttpSession(true)
                    .deleteCookies("OFFICEQUE_SESSION", "JSESSIONID")
                    .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
            .formLogin(f -> f.disable())
            .httpBasic(b -> b.disable());

        if (sso && registrations.getIfAvailable() != null) {
            // YSU Microsoft 365 sign-in: only addresses that already have an active OfficeQue account are accepted,
            // and the role comes from OfficeQue's own account table, never from the email domain alone.
            OidcUserService delegate = new OidcUserService();
            http.oauth2Login(o -> o
                    .loginPage("/#/login")
                    .defaultSuccessUrl("/#/dashboard", true)
                    .failureUrl("/#/login?sso=denied")
                    .userInfoEndpoint(u -> u.oidcUserService((OidcUserRequest req) -> {
                        OidcUser oidc = delegate.loadUser(req);
                        String email = String.valueOf(oidc.getClaims().getOrDefault("preferred_username",
                                oidc.getEmail())).toLowerCase(Locale.ROOT);
                        UserAccount account = users.findByEmailIgnoreCase(email).filter(UserAccount::isActive)
                                .orElseThrow(() -> new OAuth2AuthenticationException(new OAuth2Error("access_denied",
                                        "No active OfficeQue account for " + email, null)));
                        return new DefaultOidcUser(List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole().name())),
                                oidc.getIdToken(), oidc.getUserInfo(), "preferred_username");
                    })));
        }
        return http.build();
    }

    /** Unauthenticated API calls get a JSON 401 instead of a browser login prompt. */
    static final class JsonEntryPoint implements org.springframework.security.web.AuthenticationEntryPoint {
        @Override
        public void commence(jakarta.servlet.http.HttpServletRequest request,
                             jakarta.servlet.http.HttpServletResponse response,
                             org.springframework.security.core.AuthenticationException ex) throws java.io.IOException {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"error\":\"Please sign in to continue\",\"status\":401}");
        }
    }
}
