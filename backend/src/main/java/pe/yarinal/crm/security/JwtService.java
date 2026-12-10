package pe.yarinal.crm.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    public JwtService(JwtEncoder jwtEncoder, JwtProperties jwtProperties) {
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = jwtProperties;
    }

    public TokenEmitido emitirAccessToken(Usuario usuario) {
        Instant ahora = Instant.now();
        Instant expiraEn = ahora.plus(jwtProperties.accessTtlMinutes(), ChronoUnit.MINUTES);

        Set<String> roles = new TreeSet<>();
        Set<String> permisos = new TreeSet<>();
        for (Rol rol : usuario.getRoles()) {
            roles.add(rol.getCodigo());
            for (Permiso permiso : rol.getPermisos()) {
                permisos.add(permiso.getCodigo());
            }
        }

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("yarinal-crm")
                .issuedAt(ahora)
                .expiresAt(expiraEn)
                .subject(usuario.getUsername())
                .claim("uid", usuario.getId())
                .claim("roles", List.copyOf(roles))
                .claim("permisos", List.copyOf(permisos))
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String valorJwt = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        long segundos = ChronoUnit.SECONDS.between(ahora, expiraEn);
        return new TokenEmitido(valorJwt, expiraEn, segundos, roles, permisos);
    }

    public AbstractAuthenticationToken convertirAAuthentication(Jwt jwt) {
        Number uidNum = jwt.getClaim("uid");
        Long usuarioId = uidNum != null ? uidNum.longValue() : null;
        String username = jwt.getSubject();

        List<String> listaRoles = jwt.getClaimAsStringList("roles");
        List<String> listaPermisos = jwt.getClaimAsStringList("permisos");

        Set<String> roles = listaRoles != null ? new LinkedHashSet<>(listaRoles) : Set.of();
        Set<String> permisos = listaPermisos != null ? new LinkedHashSet<>(listaPermisos) : Set.of();

        List<GrantedAuthority> autoridades = new ArrayList<>(roles.size() + permisos.size());
        for (String rol : roles) {
            autoridades.add(new SimpleGrantedAuthority("ROLE_" + rol));
        }
        for (String permiso : permisos) {
            autoridades.add(new SimpleGrantedAuthority(permiso));
        }

        UsuarioPrincipal principal = new UsuarioPrincipal(usuarioId, username, Set.copyOf(roles), Set.copyOf(permisos));
        return UsernamePasswordAuthenticationToken.authenticated(principal, jwt, autoridades);
    }

    public record TokenEmitido(
            String token,
            Instant expiraEn,
            long expiraEnSegundos,
            Set<String> roles,
            Set<String> permisos
    ) {
    }
}
