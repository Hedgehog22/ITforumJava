<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.sql.*" %>
<%@ page import="java.text.SimpleDateFormat" %>
<%@ include file="escape.jspf" %>
<%
	Integer userId = (Integer) session.getAttribute("userId");
	if (userId == null) {
	    response.sendRedirect("login.html");
	    return;
	}
    String dbURL = utils.DbConfig.URL;
    String dbUser = utils.DbConfig.USER;
    String dbPassword = utils.DbConfig.PASSWORD;

    String topicId = request.getParameter("topic_id");
    if (topicId == null) {
        out.println("<p style='color:red;'>Topic ID is missing.</p>");
        return;
    }

    SimpleDateFormat dateFormat = new SimpleDateFormat("d MMM yyyy, HH:mm");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Topic · IT Cafe Forum</title>
    <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Onest:wght@400;500;600&display=swap">
    <link rel="stylesheet" href="base.css">
    <link rel="stylesheet" href="topic.css">
</head>
<body>

    <a href="forum.jsp" class="back-link">&larr; All topics</a>

	<%
		String status = request.getParameter("status");
	%>
	<% if ("success".equals(status)) { %>
	    <div id="flashMessage" class="success-box">Reply posted.</div>
	<% } else if ("error".equals(status)) { %>
	    <div id="flashMessage" class="error-box">Reply not posted. Check your connection and try again.</div>
	<% } %>

    <div class="forum-container">
    	<div class="forum-card">
	        <%
	            Connection conn = null;
	            PreparedStatement ps = null;
	            ResultSet rs = null;

	            try {
	                Class.forName("org.mariadb.jdbc.Driver");
	                conn = DriverManager.getConnection(dbURL, dbUser, dbPassword);

	                // topic name, description
	                ps = conn.prepareStatement("SELECT NAME, DESCRIPTION FROM topics WHERE ID = ?");
	                ps.setInt(1, Integer.parseInt(topicId));
	                rs = ps.executeQuery();
	                if (rs.next()) {
	        %>
	            <h1><%= h(rs.getString("NAME")) %></h1>
	            <p><%= h(rs.getString("DESCRIPTION")) %></p>
	        <%
	                } else {
	                    out.println("<p class='error-box'>This topic doesn't exist or was deleted.</p>");
	                }
	                rs.close();
	                ps.close();

	                // replies
	                ps = conn.prepareStatement(
	                    "SELECT m.MSG, m.DATE_SENT, u.UNAME " +
	                    "FROM messages m " +
	                    "JOIN users u ON m.USER_ID = u.ID " +
	                    "WHERE m.TOPIC_ID = ? " +
	                    "ORDER BY m.DATE_SENT ASC");
	                ps.setInt(1, Integer.parseInt(topicId));
	                rs = ps.executeQuery();
	        %>
        </div>
        <div class="message-list">
        <%
                while (rs.next()) {
                    Timestamp sent = rs.getTimestamp("DATE_SENT");
        %>
            <div class="message-item">
                <strong><%= h(rs.getString("UNAME")) %></strong>
                <p><%= h(rs.getString("MSG")) %></p>
                <small><%= sent != null ? dateFormat.format(sent) : "" %></small>
            </div>
        <%
                }
            } catch (Exception e) {
                out.println("<p class='error-box'>Topic could not be loaded: " + h(e.getMessage()) + "</p>");
            } finally {
                if (rs != null) try { rs.close(); } catch (Exception ignored) {}
                if (ps != null) try { ps.close(); } catch (Exception ignored) {}
                if (conn != null) try { conn.close(); } catch (Exception ignored) {}
            }
        %>
        </div>

        <div class="forum-card">
            <form action="MessageServlet" method="post" class="message-form">
                <label for="message">Your reply</label>
                <textarea id="message" name="message" rows="4" required></textarea>
                <input type="hidden" name="topic_id" value="<%= h(topicId) %>">
                <input type="hidden" name="source" value="viewTopic">

                <button class="btn" type="submit">Send</button>
            </form>
        </div>
    </div>

    <div id="music-cat" title="Music">
        <img src="images/cat.svg" alt="Music" width="40" height="40">
    </div>

<script src="js/musicPlayer.js"></script>
<script>
    document.addEventListener("DOMContentLoaded", function() {
    	const flash = document.getElementById('flashMessage');
	    if (flash) {
	        setTimeout(() => { flash.style.display = 'none'; }, 5000);
	    }
    });

    document.querySelector('.message-form').addEventListener('submit', function(e) {
        const textarea = this.querySelector('textarea');
        if (textarea.value.trim() === "") {
            e.preventDefault();
            alert("Write a reply before sending.");
        }
    });
</script>
</body>
</html>
