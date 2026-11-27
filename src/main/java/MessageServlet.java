import java.io.IOException;
import java.sql.*;

import utils.DbConfig;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/MessageServlet")
public class MessageServlet extends HttpServlet {
	/**
	 * Servlet for posting new messages
	 */
    private static final long serialVersionUID = 1L;

    private static final String DB_URL = DbConfig.URL;
    private static final String DB_USER = DbConfig.USER;
    private static final String DB_PASS = DbConfig.PASSWORD;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect("login.html");
            return;
        }

        int userId = (int) session.getAttribute("userId");
        String messageText = request.getParameter("message");
        boolean fromTopicPage = "viewTopic".equals(request.getParameter("source"));

        int topicId;
        try {
            topicId = Integer.parseInt(request.getParameter("topic_id"));
        } catch (NumberFormatException e) {
            response.sendRedirect("forum.jsp?status=error");
            return;
        }

        // the form already checks this; this catches requests sent around it
        if (messageText == null || messageText.trim().isEmpty()) {
            redirectBack(response, fromTopicPage, topicId, "error", -1);
            return;
        }

        int messageCount = 0;

        try {
            Class.forName("org.mariadb.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {

                // insert message
                try (PreparedStatement insertStmt = conn.prepareStatement(
                        "INSERT INTO messages (topic_id, user_id, msg, date_sent) VALUES (?, ?, ?, NOW())")) {
                    insertStmt.setInt(1, topicId);
                    insertStmt.setInt(2, userId);
                    insertStmt.setString(3, messageText);
                    insertStmt.executeUpdate();
                }

                // count messages in the topic (shown on the main page)
                try (PreparedStatement countStmt = conn.prepareStatement(
                        "SELECT COUNT(*) FROM messages WHERE topic_id = ?")) {
                    countStmt.setInt(1, topicId);
                    try (ResultSet rs = countStmt.executeQuery()) {
                        if (rs.next()) {
                            messageCount = rs.getInt(1);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log("Could not save message for topic " + topicId, e);
            redirectBack(response, fromTopicPage, topicId, "error", -1);
            return;
        }

        redirectBack(response, fromTopicPage, topicId, "success", messageCount);
    }

    /** Back to the page the form was sent from; the topic page keeps its topic_id. */
    private static void redirectBack(HttpServletResponse response, boolean fromTopicPage,
                                     int topicId, String status, int count) throws IOException {
        if (fromTopicPage) {
            response.sendRedirect("viewTopic.jsp?topic_id=" + topicId + "&status=" + status);
        } else {
            response.sendRedirect("forum.jsp?status=" + status + (count >= 0 ? "&count=" + count : ""));
        }
    }
}
