<%@ tag pageEncoding="UTF-8" %>
<%-- Problems that belong to the whole form and not to one field. Use inside <form:form modelAttribute="form">. --%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<spring:bind path="form" ignoreNestedPath="true">
    <c:forEach items="${status.errorMessages}" var="message">
        <p class="notice bad" role="alert"><t:icon name="triangle-alert"/><c:out value="${message}"/></p>
    </c:forEach>
</spring:bind>
