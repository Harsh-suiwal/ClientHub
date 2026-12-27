<%@ tag pageEncoding="UTF-8" %>
<%-- Every plain POST form needs this. <form:form> adds the token by itself. --%>
<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
