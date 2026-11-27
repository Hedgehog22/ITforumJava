import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import utils.DbConfig;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import utils.Util;

@WebServlet("/ResetPasswordServlet")
public class ResetPasswordServlet extends HttpServlet {
	/**
	 * Servlet that sets a new password for a user who forgot the old one.
	 * Identity is checked with the user's recovery code; after a reset the
	 * code is replaced with a new one, shown once on recoveryCode.jsp.
	 */
    private static final long serialVersionUID = 1L;

    private static final String DB_URL = DbConfig.URL;
    private static final String DB_USER = DbConfig.USER;
    private static final String DB_PASS = DbConfig.PASSWORD;

    private static final String WRONG_CODE =
            "The username or recovery code is wrong. Check them and try again.";

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");

        String username = request.getParameter("username");
        String code = request.getParameter("recoveryCode");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        if (isBlank(username) || isBlank(code) || isBlank(newPassword) || isBlank(confirmPassword)) {
            redirectWithError(response, "Fill in all fields and try again.");
            return;
        }
        String problem = Util.newPasswordProblem(newPassword, confirmPassword);
        if (problem != null) {
            redirectWithError(response, problem);
            return;
        }
        username = username.trim();

        String throttleKey = "reset|" + username.toLowerCase() + "|" + request.getRemoteAddr();
        if (Util.isLocked(throttleKey)) {
            redirectWithError(response, "Too many wrong attempts. Wait " + Util.LOCK_MINUTES + " minutes and try again.");
            return;
        }

        try {
            Class.forName("org.mariadb.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {

                Integer userId = null;
                String storedCode = null;
                try (PreparedStatement find = conn.prepareStatement("SELECT id, recovery_hash FROM users WHERE uname = ?")) {
                    find.setString(1, username);
                    try (ResultSet rs = find.executeQuery()) {
                        if (rs.next()) {
                            userId = rs.getInt("id");
                            storedCode = rs.getString("recovery_hash");
                        }
                    }
                }

                if (userId == null || !Util.verifyRecoveryCode(code, storedCode)) {
                    if (storedCode == null) Util.hashPassword(code);   // same delay either way
                    Util.recordFailure(throttleKey);
                    redirectWithError(response, WRONG_CODE);
                    return;
                }

                // new password + new recovery code (the used one stops working)
                String newCode = Util.generateRecoveryCode();
                try (PreparedStatement update = conn.prepareStatement(
                        "UPDATE users SET upasshash = ?, recovery_hash = ? WHERE id = ?")) {
                    update.setString(1, Util.hashPassword(newPassword));
                    update.setString(2, Util.hashRecoveryCode(newCode));
                    update.setInt(3, userId);
                    update.executeUpdate();
                }
                Util.clearFailures(throttleKey);

                // show the new code once, then send the user to log in
                HttpSession old = request.getSession(false);
                if (old != null) old.invalidate();
                HttpSession session = request.getSession(true);
                session.setAttribute("recoveryCode", newCode);
                session.setAttribute("recoveryNext", "login.html");
                session.setAttribute("recoveryAfterReset", Boolean.TRUE);
                response.sendRedirect("recoveryCode.jsp");
            }
        } catch (Exception e) {
            log("Could not reset password", e);
            redirectWithError(response, "Something went wrong on our side. Try again in a minute.");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private void redirectWithError(HttpServletResponse response, String message) throws IOException {
        response.sendRedirect("forgot-password.html?error=" + URLEncoder.encode(message, StandardCharsets.UTF_8));
    }
}
