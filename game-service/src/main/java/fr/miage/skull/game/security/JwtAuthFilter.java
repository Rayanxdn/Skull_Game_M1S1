package fr.miage.skull.game.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final AccountStatusChecker accountChecker;

    public JwtAuthFilter(JwtService jwtService, AccountStatusChecker accountChecker) {
        this.jwtService = jwtService;
        this.accountChecker = accountChecker;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header != null && header.startsWith(PREFIX)) {
            String token = header.substring(PREFIX.length());
            AuthPlayer player = null;
            List<GrantedAuthority> authorities = List.of();

            try {
                Claims claims = jwtService.parse(token);

                Long id = ((Number) claims.get("id")).longValue();
                List<String> roles = claims.get("roles", List.class);
                String pseudo = claims.get("pseudo", String.class);
                player = new AuthPlayer(id, claims.getSubject(), pseudo, roles);

                // "USER" devient l'autorité ROLE_USER, comme dans le player-service
                authorities = roles.stream()
                        .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                        .toList();

            } catch (JwtException | IllegalArgumentException | ClassCastException | NullPointerException e) {
                // jeton falsifié, expiré ou incomplet : on n'authentifie personne,
                // la requête sera refusée plus loin avec un 401
                player = null;
                SecurityContextHolder.clearContext();
            }

            if (player != null) {
                // Jeton valide : on vérifie aussi que le compte n'a pas été banni depuis sa création
                AccountStatusChecker.Status status = accountChecker.check(token, player.id());
                if (status == AccountStatusChecker.Status.REJECTED) {
                    SecurityContextHolder.clearContext();
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Ce compte est banni ou n'existe plus.");
                    return;
                }
                if (status == AccountStatusChecker.Status.UNAVAILABLE) {
                    SecurityContextHolder.clearContext();
                    response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                            "Vérification du compte impossible, réessayez dans un instant.");
                    return;
                }
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(player, null, authorities));
            }
        }

        chain.doFilter(request, response);
    }
}
