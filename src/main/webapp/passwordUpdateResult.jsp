<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="escape.jspf" %>
<%
    boolean ok = "success".equals(request.getAttribute("messageType"));
%>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title><%= ok ? "Password updated" : "Password not updated" %> · IT Cafe Forum</title>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Onest:wght@400;500;600&display=swap">
<link rel="stylesheet" href="base.css">
<link rel="stylesheet" href="auth.css">
</head>
<body>

	<div class="container">
	    <div class="welcome-box">
	        <h1><%= ok ? "Password updated" : "Password not updated" %></h1>
	        <p class="description"><%= h(request.getAttribute("message")) %></p>
	        <% if (ok) { %>
	            <a href="login.html" class="btn">Log in</a>
	        <% } else { %>
	            <a href="reset-password.html" class="btn">Try again</a>
	        <% } %>
	    </div>
	</div>

</body>
</html>
