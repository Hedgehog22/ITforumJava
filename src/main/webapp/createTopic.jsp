<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%
    Integer userId = (Integer) session.getAttribute("userId");
    if (userId == null) {
        response.sendRedirect("login.html");
        return;
    }
%>

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>New topic · IT Cafe Forum</title>
    <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Onest:wght@400;500;600&display=swap">
    <link rel="stylesheet" href="base.css">
    <link rel="stylesheet" href="createTopic.css">
</head>
<body>

	<a href="forum.jsp" class="back-link">&larr; Back to forum</a>

	<div class="header">
		<h1>New topic</h1>
		<p class="subtitle">Ask a question or start a discussion. Say what you tried, what happened and what you expected.</p>
	</div>

	<div class="forum-container">
	    <div class="forum-card">
	        <div class="form-group">
	            <label for="name">Title</label>
	            <input type="text" id="name" placeholder="e.g. HikariCP timeouts under load on Spring Boot 3" required>
	        </div>

	        <div class="form-group">
	            <label for="description">Description (optional)</label>
	            <textarea id="description" placeholder="Context, code, error messages…"></textarea>
	        </div>

	        <button class="btn" type="button" onclick="submitTopic()">Create topic</button>

	        <div class="response" id="responseBox"></div>
	    </div>
	</div>

	<div id="music-cat" title="Music">
	   <img src="images/cat.svg" alt="Music" width="40" height="40">
	</div>

	<div class="footer">
	    <p>&copy; 2026 IT Cafe Forum</p>
	</div>

	<script src="js/musicPlayer.js"></script>
	<script src="js/submitTopic.js"></script>

</body>
</html>
