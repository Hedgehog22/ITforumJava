<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.sql.*" %>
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

    Connection conn = null;
    PreparedStatement ps = null;
    ResultSet rs = null;

    try {
        Class.forName("org.mariadb.jdbc.Driver");
    } catch (ClassNotFoundException e) {
        out.println("<p style='color:red;'>Error! Driver MariaDB not found.</p>");
        java.io.StringWriter sw = new java.io.StringWriter();
        java.io.PrintWriter pw = new java.io.PrintWriter(sw);
        e.printStackTrace(pw);

        out.println("<pre>" + h(sw.toString()) + "</pre>");
    }
%>


<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>IT Cafe Forum</title>
    <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Onest:wght@400;500;600&display=swap">
    <link rel="stylesheet" href="base.css">
    <link rel="stylesheet" href="forum.css">
</head>
<body>
	<%
    String status = request.getParameter("status");
    String count = request.getParameter("count");
	%>
	<% if ("success".equals(status)) { %>
	    <div id="flashMessage" class="success-box">
	        Message sent. This topic now has <%= h(count) %> messages.
	    </div>
	<% } else if ("error".equals(status)) { %>
	    <div id="flashMessage" class="error-box">
	        Message not sent. Check your connection and try again.
	    </div>
	<% } %>

	<div class="header">
	    <h1>IT Cafe Forum</h1>
	    <p class="subtitle">Questions and discussions about code, tools and infrastructure.</p>
	</div>

	<div class="forum-container">
		<div class="forum-columns">

			<!-- LEFT COLUMN - TOPICS -->
			<div class="left-column">

			    <h2 class="section-title">Topics</h2>
			    <a href="createTopic.jsp" class="btn">New topic</a>

			    <div class="search-container">
					<form method="get" class="search-form">
					    <div class="search-input-group">
					        <input type="text" name="searchQuery" placeholder="Search topics" aria-label="Search topics" required />
					        <button type="submit" class="search-btn">Search</button>
					    </div>
					</form>

					<%
					String searchQuery = request.getParameter("searchQuery");
					if (searchQuery != null && !searchQuery.trim().isEmpty()) {
					    try (Connection connSearch = DriverManager.getConnection(dbURL, dbUser, dbPassword);
					         PreparedStatement psSearch = connSearch.prepareStatement("SELECT * FROM topics WHERE LOWER(name) LIKE LOWER(?)")) {

					        psSearch.setString(1, "%" + searchQuery.trim() + "%");
					        try (ResultSet rsSearch = psSearch.executeQuery()) {
					            boolean found = false;
					%>
					<div class="search-results">
					    <p class="search-results-title">Results for "<span class="search-query"><%= h(searchQuery) %></span>"</p>
					<%
					    if (rsSearch.next()) {
					        found = true;
					        do {
					%>
					<div class="search-result-item">
					    <a href="viewTopic.jsp?topic_id=<%= rsSearch.getInt("id") %>" class="search-result-link"><%= h(rsSearch.getString("name")) %></a>
					</div>
					<%
					        } while (rsSearch.next());
					    }
					%>
					</div>
					<%
					    if (!found) {
					%>
					<div class="search-no-results">
					    <p>No topics match "<span class="search-query"><%= h(searchQuery) %></span>".</p>
					</div>
					<%
					        }
					    }
					} catch (Exception e) {
					%>
					<div class="search-error">
					    <p>Search failed: <%= h(e.getMessage()) %></p>
					</div>
					<%
					    }
					}
					%>
				</div>

		        <div class="thread-list">
					<%
					 Connection conn2 = null;
					 PreparedStatement ps2 = null;
					 ResultSet rs2 = null;

					 try {
						conn2 = DriverManager.getConnection(dbURL, dbUser, dbPassword);
						String query =
							    "SELECT t.ID AS topic_id, t.NAME AS topic_name, COUNT(m.ID) AS replies " +
							    "FROM topics t " +
							    "LEFT JOIN messages m ON t.ID = m.TOPIC_ID " +
							    "GROUP BY t.ID, t.NAME " +
							    "ORDER BY t.ID DESC";

						ps2 = conn2.prepareStatement(query);
						rs2 = ps2.executeQuery();

						while (rs2.next()) {
						    String topicTitle = rs2.getString("topic_name");
						    int replies = rs2.getInt("replies");
						%>
						<a href="viewTopic.jsp?topic_id=<%= rs2.getInt("topic_id") %>" class="thread-link">
							<div class="thread-item">
							    <div class="thread-content">
							        <h3 class="thread-title"><%= h(topicTitle) %></h3>
							        <div class="thread-meta"><%= replies %> <%= replies == 1 ? "reply" : "replies" %></div>
							    </div>
							</div>
						</a>
						<%
					     }
					 } catch (Exception e) {
					     out.println("<p class='search-error'>Topics could not be loaded: " + h(e.getMessage()) + "</p>");
					 } finally {
					     if (rs2 != null) try { rs2.close(); } catch (Exception ignored) {}
					     if (ps2 != null) try { ps2.close(); } catch (Exception ignored) {}
					     if (conn2 != null) try { conn2.close(); } catch (Exception ignored) {}
					 }
					%>
			    </div>
			</div>

			<!-- RIGHT COLUMN - SEND MESSAGE -->
			<div class="right-column">
			    <h2 class="section-title">Reply to a topic</h2>
			    <form action="MessageServlet" method="post" class="message-form">
			        <label for="message">Message</label>
			        <textarea id="message" name="message" rows="4" placeholder="Write your reply" required></textarea>

			        <label for="topic_id">Topic</label>
			        <select id="topic_id" name="topic_id" required>
			               <%
			                 try {
			                     conn = DriverManager.getConnection(dbURL, dbUser, dbPassword);
			                     ps = conn.prepareStatement("SELECT * FROM topics ORDER BY id");
			                     rs = ps.executeQuery();
			                     while (rs.next()) {
			             %>
			                         <option value="<%= rs.getInt("id") %>"><%= h(rs.getString("name")) %></option>
			             <%
			                     }
			                 } catch (Exception e) {
			                     out.println("<option disabled>Topics could not be loaded</option>");
			                 }
			             %>
			        </select>

			        <input type="hidden" name="source" value="forum">

			        <button class="btn" type="submit">Send</button>
			    </form>
		    </div>

		</div>
	</div>

    <div class="footer">
        <p>&copy; 2026 IT Cafe Forum</p>
    </div>

	<div id="music-cat" title="Music">
	    <img src="images/cat.svg" alt="Music" width="40" height="40">
	</div>

    <script src="js/musicPlayer.js"></script>
    <script>
	    document.addEventListener('DOMContentLoaded', function() {
		    const flash = document.getElementById('flashMessage');
		    if (flash) {
		        setTimeout(() => { flash.style.display = 'none'; }, 5000);
		    }
		});

	    document.querySelector('.message-form').addEventListener('submit', function(e) {
	        const textarea = this.querySelector('textarea');
	        if (textarea.value.trim() === "") {
	            e.preventDefault();
	            alert("Write a message before sending.");
	        }
	    });
    </script>

</body>
</html>
