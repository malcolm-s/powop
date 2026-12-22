@import org.powo.harvest.controller.admin.AdminPage

@param AdminPage page
@param boolean loginError
@param boolean loggedOut

<!DOCTYPE html>
<html lang="en">
<head>
	<meta charset="utf-8">
	<meta name="viewport" content="width=device-width, initial-scale=1">
	<title>Login - POWO Harvester</title>
	<link rel="stylesheet" href="${page.contextPath()}/admin/assets/admin.css">
</head>
<body class="login-page">
<main class="login">
	<h1>POWO Harvester</h1>
@if(loginError)
	<div class="error">Login unsuccessful. Check your username and password.</div>
@endif
@if(loggedOut)
	<div class="message">You are now logged out.</div>
@endif
	<form method="post" action="${page.contextPath()}/admin/login">
		<input type="hidden" name="${page.csrfParameterName()}" value="${page.csrfToken()}">
		<label>Username <input type="text" name="username" autocomplete="username"></label>
		<label>Password <input type="password" name="password" autocomplete="current-password"></label>
		<button type="submit">Log in</button>
	</form>
</main>
</body>
</html>
