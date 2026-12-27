<c:choose>
    <c:when test="${status == 404}"><c:set var="heading" value="We can't find this page"/><c:set var="text" value="It may have been removed, or your account can't see it."/></c:when>
    <c:when test="${status == 403}"><c:set var="heading" value="You can't do this"/><c:set var="text" value="Your role doesn't allow it, or this page was open for too long. Go back and try once more."/></c:when>
    <c:when test="${status == 409}"><c:set var="heading" value="That didn't go through"/><c:set var="text" value="${message}"/></c:when>
    <c:when test="${status == 405 or status == 400}"><c:set var="heading" value="That request didn't work"/><c:set var="text" value="${empty message ? 'Go back and use the buttons on the page.' : message}"/></c:when>
    <c:otherwise><c:set var="heading" value="Something went wrong on our side"/><c:set var="text" value="The problem is in the log. Please try again in a moment."/></c:otherwise>
</c:choose>
<t:layout title="${heading}">
    <div class="oops" style="padding-top: 0">
        <p class="text"><c:out value="${text}"/></p>
        <a class="btn primary" href="${ctx}/">Go to the start page</a>
        <span class="code">Status ${status}</span>
    </div>
</t:layout>
