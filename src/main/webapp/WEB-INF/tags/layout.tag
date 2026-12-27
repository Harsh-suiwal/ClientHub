<%@ tag pageEncoding="UTF-8" %>
<%-- The frame of every page after login: menu, title, messages and content. --%>
<%@ attribute name="title" required="true" %>
<%@ attribute name="active" %>
<%@ attribute name="subtitle" %>
<%@ attribute name="back" %>
<%@ attribute name="backLabel" %>
<%@ attribute name="actions" fragment="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="ui" uri="/ui" %>
<c:set var="me" value="${pageContext.request.userPrincipal.principal}" scope="request"/>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${title}"/> | ClientHub</title>
    <link rel="icon" href="${ctx}/assets/favicon.svg" type="image/svg+xml">
    <link rel="stylesheet" href="${ctx}/assets/app.css">
    <script src="${ctx}/assets/theme.js"></script>
    <script src="${ctx}/assets/app.js" defer></script>
</head>
<body class="app">
<a class="skip" href="#main">Skip to content</a>
<header class="topbar">
    <button type="button" class="icon-btn" data-menu aria-expanded="false" aria-controls="sidebar" aria-label="Menu"><t:icon name="menu"/></button>
    <a class="brand" href="${ctx}/"><img src="${ctx}/assets/favicon.svg" alt="" width="26" height="26">ClientHub</a>
</header>
<div class="scrim"></div>
<aside id="sidebar" class="sidebar">
    <a class="brand" href="${ctx}/"><img src="${ctx}/assets/favicon.svg" alt="" width="28" height="28">ClientHub</a>
    <c:if test="${me != null}">
        <c:if test="${me.client}">
            <a class="btn primary block" href="${ctx}/tickets/new"><t:icon name="plus"/>New ticket</a>
        </c:if>
        <nav aria-label="Main">
            <ul>
                <c:if test="${me.manager}"><t:nav href="/dashboard" icon="layout-dashboard" label="Dashboard" on="${active == 'dashboard'}"/></c:if>
                <c:if test="${!me.admin}"><t:nav href="/tickets" icon="ticket" label="Tickets" on="${active == 'tickets'}"/></c:if>
                <c:if test="${me.engineer or me.manager}"><t:nav href="/projects" icon="folder-kanban" label="Projects" on="${active == 'projects'}"/></c:if>
                <c:if test="${me.engineer}"><t:nav href="/timesheets" icon="clock" label="My time" on="${active == 'timesheets'}"/></c:if>
                <c:if test="${me.manager}"><t:nav href="/timesheets/review" icon="clipboard-check" label="Approve time" on="${active == 'review'}"/></c:if>
                <c:if test="${me.client or me.manager}"><t:nav href="/invoices" icon="receipt-text" label="Invoices" on="${active == 'invoices'}"/></c:if>
                <c:if test="${me.admin}">
                    <t:nav href="/admin/users" icon="users" label="Users" on="${active == 'users'}"/>
                    <t:nav href="/admin/clients" icon="building-2" label="Clients" on="${active == 'clients'}"/>
                    <t:nav href="/admin/contracts" icon="file-text" label="Contracts" on="${active == 'contracts'}"/>
                    <t:nav href="/admin/calendars" icon="calendar-days" label="Calendars" on="${active == 'calendars'}"/>
                    <t:nav href="/admin/skills" icon="wrench" label="Skills" on="${active == 'skills'}"/>
                    <t:nav href="/admin/categories" icon="tags" label="Categories" on="${active == 'categories'}"/>
                </c:if>
            </ul>
        </nav>
        <div class="me">
            <span class="avatar" aria-hidden="true"><c:out value="${ui:initials(me.fullName)}"/></span>
            <div><strong><c:out value="${me.fullName}"/></strong><small>${ui:label(me.role)}</small></div>
            <button type="button" class="icon-btn" data-theme-toggle aria-label="Switch between light and dark"><t:icon name="moon"/></button>
            <form method="post" action="${ctx}/logout"><t:csrf/><button class="icon-btn" aria-label="Log out" title="Log out"><t:icon name="log-out"/></button></form>
        </div>
    </c:if>
</aside>
<main id="main" tabindex="-1">
    <c:if test="${not empty back}"><a class="back" href="${ctx}${back}"><t:icon name="chevron-left"/><c:out value="${backLabel}"/></a></c:if>
    <div class="page-head">
        <div>
            <h1><c:out value="${title}"/></h1>
            <c:if test="${not empty subtitle}"><p class="muted"><c:out value="${subtitle}"/></p></c:if>
        </div>
        <c:if test="${actions != null}"><div class="actions"><jsp:invoke fragment="actions"/></div></c:if>
    </div>
    <c:if test="${not empty flash}">
        <div class="flash good" role="status"><t:icon name="check"/><span><c:out value="${flash}"/></span><button type="button" class="icon-btn" aria-label="Dismiss"><t:icon name="x"/></button></div>
    </c:if>
    <c:if test="${not empty flashError}">
        <div class="flash bad" role="alert"><t:icon name="triangle-alert"/><span><c:out value="${flashError}"/></span><button type="button" class="icon-btn" aria-label="Dismiss"><t:icon name="x"/></button></div>
    </c:if>
    <jsp:doBody/>
</main>
<dialog id="confirm" aria-labelledby="confirm-text">
    <form method="dialog">
        <p id="confirm-text"></p>
        <div class="actions"><button class="btn" value="no">Cancel</button><button class="btn danger" value="yes">Yes</button></div>
    </form>
</dialog>
</body>
</html>
