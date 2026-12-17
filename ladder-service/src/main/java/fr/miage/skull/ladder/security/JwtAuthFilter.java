package fr.miage.skull.ladder.security;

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
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filtre HTTP interceptant l'en-tête {@code Authorization: Bearer <jwt>} pour
 * authentifier l'appelant (joueur ou service technique {@code SERVICE}) dans le
 * contexte de sécurité Spring.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;

    /**
     * Construit le filtre avec le service de validation des jetons JWT.
     *
     * @param jwtService service chargé de vérifier et parser les jetons JWT
     */
    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    /**
     * Extrait et valide le jeton JWT éventuel sur la requête entrante, puis alimente
     * le {@link SecurityContextHolder} avec l'identité et les rôles ({@code ROLE_*})
     * correspondants.
     *
     * @param request  requête HTTP entrante
     * @param response réponse HTTP sortante
     * @param chain    chaîne de filtres de sécurité
     * @throws ServletException en cas d'erreur de traitement servlet
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header != null && header.startsWith(PREFIX)) {
            String token = header.substring(PREFIX.length());

            try {
                Claims claims = jwtService.parse(token);

                Number rawId = claims.get("id", Number.class);
                Long id = rawId != null ? rawId.longValue() : null;

                @SuppressWarnings("unchecked")
                List<String> roles = claims.get("roles", List.class);
                List<String> safeRoles = roles != null ? roles : List.of();

                String pseudo = claims.get("pseudo", String.class);
                AuthPlayer player = new AuthPlayer(id, claims.getSubject(), pseudo, safeRoles);

                List<GrantedAuthority> authorities = safeRoles.stream()
                        .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                        .toList();

                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(player, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authToken);

            } catch (JwtException | IllegalArgumentException | ClassCastException e) {
                SecurityContextHolder.clearContext();
            }
        }

        chain.doFilter(request, response);
    }
}
