package cat.udl.eps.softarch.demo.config;

import java.util.Arrays;
import java.util.List;

import cat.udl.eps.softarch.demo.security.MeetupAssociationSecurity;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.data.repository.query.SecurityEvaluationContextExtension;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {
    /** Associations that point to a Meetup: they follow the meetup's visibility (#105). */
    private static final String[] MEETUP_ASSOCIATIONS = {
        "/invitations/*/meetup", "/participations/*/meetup", "/comments/*/meetup",
        "/reviews/*/meetup", "/chatMessages/*/meetup", "/meetups/*/previousOccurrence"
    };

    /** Catalog tables (#99): anyone reads them, only an ADMIN creates, changes or deletes entries (#114). */
    private static final String[] CATALOGS = {
        "/categories", "/categories/**", "/meetupStatuses", "/meetupStatuses/**",
        "/participationStatuses", "/participationStatuses/**", "/invitationStatuses", "/invitationStatuses/**",
        "/membershipStatuses", "/membershipStatuses/**", "/reportStatuses", "/reportStatuses/**",
        "/notificationTypes", "/notificationTypes/**"
    };

    @Value("${allowed-origins}")
    String[] allowedOrigins;

    @Bean
    protected SecurityFilterChain securityFilterChain(HttpSecurity http,
            MeetupAssociationSecurity meetupAssociationSecurity) throws Exception {
        http.authorizeHttpRequests((auth) -> auth
                // Error dispatches keep the status of the original request (e.g. 409 on POST /users)
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/ws", "/ws/**").permitAll()
                // Before the generic rules: /invitations/{id}/meetup etc. would otherwise skip the meetup's
                // visibility, because Spring Data REST reads the association without MeetupRepository.findById
                .requestMatchers(HttpMethod.GET, MEETUP_ASSOCIATIONS).access((authentication, context) ->
                        new AuthorizationDecision(isLoggedIn(authentication.get())
                                && meetupAssociationSecurity.canRead(context.getRequest())))
                .requestMatchers(HttpMethod.GET, "/identity").authenticated()
                .requestMatchers(HttpMethod.GET, "/users", "/users/search/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/users").permitAll()
                .requestMatchers(HttpMethod.POST, "/users/*").denyAll()
                .requestMatchers("/users/*/*").authenticated()              // Profile associations (e.g. interests)
                .requestMatchers(HttpMethod.GET, "/interests", "/interests/**").permitAll()
                .requestMatchers("/interests", "/interests/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, CATALOGS).permitAll()
                .requestMatchers(CATALOGS).hasRole("ADMIN")
                .requestMatchers("/invitations", "/invitations/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/meetups/search/recommended").authenticated()
                .requestMatchers("/blocks", "/blocks/**").authenticated()
                // Any user creates and lists their reports; only an ADMIN changes or deletes them (#50)
                .requestMatchers(HttpMethod.PATCH, "/reports/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/reports/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/reports/*").hasRole("ADMIN")
                .requestMatchers("/reports", "/reports/**").authenticated()
                // Notifications are created by the handlers only: users can list/read them and PATCH the read flag
                .requestMatchers(HttpMethod.GET, "/notifications", "/notifications/**").authenticated()
                .requestMatchers(HttpMethod.PATCH, "/notifications/*").authenticated()
                .requestMatchers("/notifications", "/notifications/**").denyAll()
                // Participations are only listed and searched by logged-in users (#89)
                .requestMatchers(HttpMethod.GET, "/participations", "/participations/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/*/*").authenticated()
                // Every write needs a logged-in user, at any depth; registration (POST /users) is allowed above (#88)
                .requestMatchers(HttpMethod.POST, "/**").authenticated()
                .requestMatchers(HttpMethod.PUT, "/**").authenticated()
                .requestMatchers(HttpMethod.PATCH, "/**").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/**").authenticated()
                // Searches keep the row filters of their repository; associations (/x/{id}/y) need a login (#88)
                .requestMatchers(HttpMethod.GET, "/*/search/*").permitAll()
                .requestMatchers("/*/*/*").authenticated()
                .anyRequest().permitAll())
            .csrf((csrf) -> csrf.disable())
            .sessionManagement((session) -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .cors((cors) -> cors.configurationSource(corsConfigurationSource()))
            .httpBasic((httpBasic) -> httpBasic.realmName("demo"));
        return http.build();
    }

    private static boolean isLoggedIn(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration corsConfiguration = new CorsConfiguration();
        corsConfiguration.setAllowedOriginPatterns(Arrays.asList(allowedOrigins));
        corsConfiguration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        corsConfiguration.setAllowedHeaders(List.of("*"));
        corsConfiguration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfiguration);
        return source;
    }

    @Bean
    public SecurityEvaluationContextExtension securityEvaluationContextExtension() {
        return new SecurityEvaluationContextExtension();
    }
}
