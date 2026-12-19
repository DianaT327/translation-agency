package translationagency.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AccountStatusFilter extends OncePerRequestFilter {

    private final DatabaseConnection databaseConnection;

    public AccountStatusFilter(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String path = request.getServletPath();

        return path.startsWith("/css/")
                || path.startsWith("/js/")
                || path.startsWith("/images/")
                || path.equals("/login")
                || path.equals("/register")
                || path.equals("/error");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {

            if (!isAccountActive(authentication.getName())) {

                new SecurityContextLogoutHandler().logout(
                        request,
                        response,
                        authentication
                );

                response.sendRedirect(
                        request.getContextPath() + "/login?blocked"
                );

                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAccountActive(String email)
            throws ServletException {

        String sql = """
                SELECT is_active
                FROM users
                WHERE LOWER(email) = LOWER(?)
                """;

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {

                return resultSet.next()
                        && resultSet.getBoolean("is_active");
            }

        } catch (SQLException exception) {

            throw new ServletException(
                    "Ошибка проверки состояния учётной записи",
                    exception
            );
        }
    }
}
