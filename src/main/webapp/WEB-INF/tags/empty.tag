<%@ tag pageEncoding="UTF-8" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="text" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<div class="empty">
    <t:icon name="inbox"/>
    <strong><c:out value="${title}"/></strong>
    <c:if test="${not empty text}"><p><c:out value="${text}"/></p></c:if>
    <jsp:doBody/>
</div>
