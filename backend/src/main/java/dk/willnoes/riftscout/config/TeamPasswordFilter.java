package dk.willnoes.riftscout.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * If app.team-password is set, every request needs it (browser shows its own login box; any username works).
 * Keeps randoms out when the app is hosted publicly. Use HTTPS in front of it when hosted.
 */
@Component
public class TeamPasswordFilter extends OncePerRequestFilter {

    private final byte[] password;

    public TeamPasswordFilter(AppProperties props) {
        String pw = props.teamPassword();
        this.password = pw == null || pw.isBlank() ? null : pw.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return password == null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header != null && header.regionMatches(true, 0, "Basic ", 0, 6)) {
            try {
                String decoded = new String(Base64.getDecoder().decode(header.substring(6).trim()), StandardCharsets.UTF_8);
                int colon = decoded.indexOf(':');
                byte[] given = (colon < 0 ? "" : decoded.substring(colon + 1)).getBytes(StandardCharsets.UTF_8);
                if (MessageDigest.isEqual(given, password)) {
                    chain.doFilter(req, res);
                    return;
                }
            } catch (IllegalArgumentException ignored) {
                // malformed header -> fall through to 401
            }
        }
        res.setHeader("WWW-Authenticate", "Basic realm=\"TeamManager\", charset=\"UTF-8\"");
        res.sendError(HttpServletResponse.SC_UNAUTHORIZED);
    }
}
