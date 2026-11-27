import utils.ServletUtil;
import utils.Topic;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import utils.DbConfig;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.HashMap;
import java.util.Map;

@WebServlet("/TopicService")
public class TopicService extends HttpServlet {
	/**
	 * Servlet that creates new topics
	 */
	private static final long serialVersionUID = 1L;

	/** MariaDB / MySQL error code for a duplicate unique key */
	private static final int DUPLICATE_KEY = 1062;

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {

        Map<String, Object> result = new HashMap<>();

        // only logged-in users can create topics
        if (request.getSession(false) == null || request.getSession(false).getAttribute("userId") == null) {
            send(result, response, false, "Your session has expired. Log in again to create a topic.");
            return;
        }

        // get JSON from request
        Topic topic;
        try {
            topic = ServletUtil.getRequestData(Topic.class, request);
        } catch (Exception e) {
            topic = null;
        }
        if (topic == null) {
            send(result, response, false, "Topic not created. Reload the page and try again.");
            return;
        }

        String name = topic.getName() == null ? "" : topic.getName().trim();
        String description = topic.getDescription() == null ? "" : topic.getDescription().trim();

        if (name.isEmpty()) {
            send(result, response, false, "Add a title for the topic.");
            return;
        }

        String dbURL = DbConfig.URL;
        String dbUser = DbConfig.USER;
        String dbPassword = DbConfig.PASSWORD;

        // CREATE TOPIC
        try {
            Class.forName("org.mariadb.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(dbURL, dbUser, dbPassword);
                 PreparedStatement ps = conn.prepareStatement("INSERT INTO topics VALUES (null, ?, ?)")) {

                ps.setString(1, name);
                ps.setString(2, description.isEmpty() ? null : description);
                ps.executeUpdate();

                send(result, response, true, "Topic created.");
            }
        } catch (SQLException e) {
            if (isDuplicate(e)) {
                send(result, response, false, "A topic with this title already exists. Try a different title.");
            } else {
                log("Could not create topic", e);
                send(result, response, false, "Topic not created because of a server error. Try again in a minute.");
            }
        } catch (Exception e) {
            log("Could not create topic", e);
            send(result, response, false, "Topic not created because of a server error. Try again in a minute.");
        }
    }

	private static boolean isDuplicate(SQLException e) {
	    if (e.getErrorCode() == DUPLICATE_KEY) {
	        return true;
	    }
	    String msg = e.getMessage();
	    return msg != null && msg.contains("Duplicate entry");
	}

	private static void send(Map<String, Object> result, HttpServletResponse response,
	                         boolean success, String message) throws IOException {
	    result.put("success", success);
	    result.put("message", message);
	    ServletUtil.sendResponseData(result, response);
	}
}
