<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ include file="escape.jspf" %>
<%
    // the code is shown once: read it from the session and forget it
    String code = (String) session.getAttribute("recoveryCode");
    String next = (String) session.getAttribute("recoveryNext");
    boolean afterReset = Boolean.TRUE.equals(session.getAttribute("recoveryAfterReset"));
    session.removeAttribute("recoveryCode");
    session.removeAttribute("recoveryNext");
    session.removeAttribute("recoveryAfterReset");

    if (code == null) {
        response.sendRedirect("index.html");
        return;
    }
    if (!"forum.jsp".equals(next) && !"login.html".equals(next)) next = "index.html";

    response.setHeader("Cache-Control", "no-store");
%>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Your recovery code · IT Cafe Forum</title>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Onest:wght@400;500;600&display=swap">
<link rel="stylesheet" href="base.css">
<link rel="stylesheet" href="auth.css">
</head>
<body>

    <div class="container">
        <div class="welcome-box">
            <h1><%= afterReset ? "Password reset" : "Save your recovery code" %></h1>
            <p class="description">
                <% if (afterReset) { %>
                    Your old recovery code no longer works. Save this new one: you'll need it if you forget your password again.
                <% } else { %>
                    If you forget your password, this code lets you set a new one. Keep it somewhere safe, like a password manager.
                <% } %>
            </p>

            <p class="recovery-code" id="recoveryCode"><%= h(code) %></p>
            <p class="alt-link">This page shows the code only once. After you leave it, nobody can see the code again, including the administrator.</p>

            <div class="code-actions">
                <button type="button" class="btn btn-secondary" id="copyCode">Copy code</button>
                <a href="<%= next %>" class="btn"><%= afterReset ? "Log in" : "I saved it, continue" %></a>
            </div>
        </div>
    </div>

    <script>
    document.getElementById('copyCode').addEventListener('click', function () {
        const button = this;
        const codeEl = document.getElementById('recoveryCode');
        const done = function () { button.textContent = 'Copied'; };
        const selectText = function () {
            const range = document.createRange();
            range.selectNodeContents(codeEl);
            const sel = window.getSelection();
            sel.removeAllRanges();
            sel.addRange(range);
            button.textContent = 'Press Ctrl+C to copy';
        };
        if (navigator.clipboard) {
            navigator.clipboard.writeText(codeEl.textContent.trim()).then(done, selectText);
        } else {
            selectText();
        }
    });
    </script>
</body>
</html>
