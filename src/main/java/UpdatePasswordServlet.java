import utils.Util;
import java.io.IOException;
import java.sql.*;

import utils.DbConfig;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/UpdatePasswordServlet")
public class UpdatePasswordServlet extends HttpServlet {
	/**
	 * Servlet that updates user's password after verifying username and old password.
	 */
	private static final long serialVersionUID = 1L;
	private static final String DB_URL = DbConfig.URL;
    private static final String DB_USER = DbConfig.USER;
    private static final String DB_PASS = DbConfig.PASSWORD;

    private static final String SERVER_ERROR =
            "Something went wrong on our side. Try again in a minute.";
    private static final String WRONG_CREDENTIALS =
            "The username or current password is wrong. Check them and try again.";

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        String username = request.getParameter("username");
        String oldPassword = request.getParameter("oldPassword");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        // same rules as the form; the browser check can be skipped, this one can't
        String problem = validate(username, oldPassword, newPassword, confirmPassword);
        if (problem != null) {
            sendResponse(request, response, problem, "error");
            return;
        }
        username = username.trim();

        String throttleKey = "password|" + username.toLowerCase() + "|" + request.getRemoteAddr();
        if (Util.isLocked(throttleKey)) {
            sendResponse(request, response,
                    "Too many wrong attempts. Wait " + Util.LOCK_MINUTES + " minutes and try again.", "error");
            return;
        }

        String message;
        String messageType;

        try {
            Class.forName("org.mariadb.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {

                Integer userId = null;
                String stored = null;
                try (PreparedStatement find = conn.prepareStatement("SELECT id, upasshash FROM users WHERE uname = ?")) {
                    find.setString(1, username);
                    try (ResultSet rs = find.executeQuery()) {
                        if (rs.next()) {
                            userId = rs.getInt("id");
                            stored = rs.getString("upasshash");
                        }
                    }
                }

                if (userId == null || !Util.verifyPassword(oldPassword, stored)) {
                    if (userId == null) Util.hashPassword(oldPassword);   // same delay either way
                    Util.recordFailure(throttleKey);
                    message = WRONG_CREDENTIALS;
                    messageType = "error";
                } else {
                    try (PreparedStatement update = conn.prepareStatement("UPDATE users SET upasshash = ? WHERE id = ?")) {
                        update.setString(1, Util.hashPassword(newPassword));
                        update.setInt(2, userId);
                        update.executeUpdate();
                    }
                    Util.clearFailures(throttleKey);
                    message = "You can now log in with your new password.";
                    messageType = "success";
                }
            }
        } catch (Exception e) {
            log("Could not update password", e);
            message = SERVER_ERROR;
            messageType = "error";
        }

        sendResponse(request, response, message, messageType);
    }

    /** Returns a message for the user, or null when everything is fine. */
    private static String validate(String username, String oldPassword,
                                   String newPassword, String confirmPassword) {
        if (isBlank(username) || isBlank(oldPassword) || isBlank(newPassword) || isBlank(confirmPassword)) {
            return "Fill in all fields and try again.";
        }
        if (newPassword.trim().equals(oldPassword.trim())) {
            return "The new password must differ from the current one.";
        }
        return Util.newPasswordProblem(newPassword, confirmPassword);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private void sendResponse(HttpServletRequest request, HttpServletResponse response,
                              String message, String type) throws IOException {
        request.setAttribute("message", message);
        request.setAttribute("messageType", type);
        try {
            RequestDispatcher dispatcher = request.getRequestDispatcher("passwordUpdateResult.jsp");
            dispatcher.forward(request, response);
        } catch (ServletException e) {
            log("Could not show password result page", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }
}
