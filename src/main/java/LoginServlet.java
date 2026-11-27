import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import utils.DbConfig;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import utils.Util;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {
	/**
	 * Servlet for user login
	 */
    private static final long serialVersionUID = 1L;

    private static final String DB_URL = DbConfig.URL;
    private static final String DB_USER = DbConfig.USER;
    private static final String DB_PASS = DbConfig.PASSWORD;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        String username = request.getParameter("username");
        String password = request.getParameter("password");

        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            redirectWithError(response, "Enter your username and password.");
            return;
        }
        username = username.trim();

        String throttleKey = "login|" + username.toLowerCase() + "|" + request.getRemoteAddr();
        if (Util.isLocked(throttleKey)) {
            redirectWithError(response, "Too many wrong attempts. Wait " + Util.LOCK_MINUTES + " minutes and try again.");
            return;
        }

        try {
            Class.forName("org.mariadb.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
                 PreparedStatement stmt = conn.prepareStatement("SELECT id, upasshash, recovery_hash FROM users WHERE uname = ?")) {

                stmt.setString(1, username);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        Util.hashPassword(password);   // same delay as a real check, so the answer doesn't reveal which usernames exist
                        Util.recordFailure(throttleKey);
                        redirectWithError(response, "Wrong username or password.");
                        return;
                    }

                    int userId = rs.getInt("id");
                    String stored = rs.getString("upasshash");

                    if (!Util.verifyPassword(password, stored)) {
                        Util.recordFailure(throttleKey);
                        redirectWithError(response, "Wrong username or password.");
                        return;
                    }

                    Util.clearFailures(throttleKey);

                    // upgrade old SHA-256 hashes on a successful login
                    if (Util.needsRehash(stored)) {
                        try (PreparedStatement up = conn.prepareStatement("UPDATE users SET upasshash = ? WHERE id = ?")) {
                            up.setString(1, Util.hashPassword(password));
                            up.setInt(2, userId);
                            up.executeUpdate();
                        } catch (Exception e) {
                            log("Could not upgrade password hash for user " + userId, e);   // login still works
                        }
                    }

                    // new session id after login (protects against session fixation)
                    HttpSession old = request.getSession(false);
                    if (old != null) old.invalidate();
                    HttpSession session = request.getSession(true);
                    session.setAttribute("userId", userId);

                    // no recovery code yet: create one and show it once
                    if (rs.getString("recovery_hash") == null) {
                        String code = Util.generateRecoveryCode();
                        try (PreparedStatement up = conn.prepareStatement("UPDATE users SET recovery_hash = ? WHERE id = ?")) {
                            up.setString(1, Util.hashRecoveryCode(code));
                            up.setInt(2, userId);
                            up.executeUpdate();
                            session.setAttribute("recoveryCode", code);
                            session.setAttribute("recoveryNext", "forum.jsp");
                            response.sendRedirect("recoveryCode.jsp");
                            return;
                        } catch (Exception e) {
                            log("Could not create recovery code for user " + userId, e);   // login still works
                        }
                    }

                    response.sendRedirect("forum.jsp");
                }
            }
        } catch (Exception e) {
            log("Login failed because of a server error", e);
            redirectWithError(response, "Something went wrong on our side. Try again in a minute.");
        }
    }

    private void redirectWithError(HttpServletResponse response, String errorMessage) throws IOException {
        String encodedMessage = URLEncoder.encode(errorMessage, StandardCharsets.UTF_8);
        response.sendRedirect("login.html?error=" + encodedMessage);
    }
}
