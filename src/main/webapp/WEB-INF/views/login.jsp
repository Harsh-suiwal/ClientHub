<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Log in | ClientHub</title>
    <link rel="icon" href="${ctx}/assets/favicon.svg" type="image/svg+xml">
    <link rel="stylesheet" href="${ctx}/assets/app.css">
    <script src="${ctx}/assets/theme.js"></script>
    <script src="${ctx}/assets/app.js" defer></script>
</head>
<body>
<main class="login" style="max-width: none; padding: 0">
    <section class="login-story">
        <span class="brand"><img src="${ctx}/assets/favicon.svg" alt="" width="28" height="28">ClientHub</span>
        <div>
            <h1>Support that counts working hours only</h1>
            <p>Clients report a problem, the right engineer takes it, and every approved hour is billed exactly once.</p>
        </div>
        <div class="example">
            <div class="demo-week" aria-hidden="true">
                <div><div class="day"><span class="open"></span><span class="used" style="top: 78%; height: 8%"></span></div>Friday</div>
                <div><div class="day"></div>Saturday</div>
                <div><div class="day"></div>Sunday</div>
                <div><div class="day"><span class="open"></span><span class="used" style="top: 14%; height: 24%"></span></div>Monday</div>
            </div>
            <p>A 4 hour deadline that starts on Friday at 17:00 ends on Monday at 12:00, because the office is open from 9:00 to 18:00 on weekdays.</p>
        </div>
    </section>
    <section class="login-form">
        <div>
            <h2 style="font-size: 1.45rem">Log in</h2>
            <c:if test="${param.error != null}"><p class="notice bad" role="alert" style="margin: 0"><t:icon name="triangle-alert"/>The email or password is wrong, or the account is off.</p></c:if>
            <c:if test="${param.logout != null}"><p class="notice info" role="status" style="margin: 0"><t:icon name="check"/>You are logged out.</p></c:if>
            <c:if test="${param.expired != null}"><p class="notice info" role="status" style="margin: 0"><t:icon name="key"/>Your account was changed. Please log in again.</p></c:if>
            <form method="post" action="${ctx}/login">
                <t:csrf/>
                <div class="field"><label for="email">Email</label><input type="email" id="email" name="email" autocomplete="username" required autofocus></div>
                <div class="field"><label for="password">Password</label><input type="password" id="password" name="password" autocomplete="current-password" required></div>
                <button class="btn primary">Log in</button>
            </form>
            <c:if test="${demo}">
                <div>
                    <p class="label" style="margin-bottom: 8px">Demo logins on this computer</p>
                    <div class="demo-users">
                        <button type="button" class="btn" data-demo="manager@clienthub.test">Rohan<small>Manager</small></button>
                        <button type="button" class="btn" data-demo="asha@clienthub.test">Asha<small>Engineer</small></button>
                        <button type="button" class="btn" data-demo="priya@saffron.test">Priya<small>Client, Saffron</small></button>
                        <button type="button" class="btn" data-demo="arjun@bluepeak.test">Arjun<small>Client, Bluepeak</small></button>
                        <button type="button" class="btn" data-demo="admin@clienthub.test">Anita<small>Administrator</small></button>
                        <button type="button" class="btn" data-demo="vikram@clienthub.test">Vikram<small>Engineer</small></button>
                    </div>
                </div>
            </c:if>
        </div>
    </section>
</main>
</body>
</html>
