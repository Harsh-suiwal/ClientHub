<%@ tag pageEncoding="UTF-8" %>
<%-- One form field with its label, hint and error text. Use inside <form:form>. --%>
<%@ attribute name="path" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="type" %>
<%@ attribute name="hint" %>
<%@ attribute name="items" type="java.lang.Object" %>
<%@ attribute name="placeholder" %>
<%@ attribute name="required" type="java.lang.Boolean" %>
<%@ attribute name="rows" %>
<%@ attribute name="max" %>
<%@ attribute name="autocomplete" %>
<%@ attribute name="minutes" type="java.lang.Boolean" %>
<%@ attribute name="roleSwitch" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="kind" value="${empty type ? 'text' : type}"/>
<spring:bind path="${path}">
    <c:set var="id" value="${status.expression}"/>
    <c:set var="current"><c:if test="${kind != 'password'}"><c:out value="${status.value}"/></c:if></c:set>
    <c:set var="aria">${status.error ? ' aria-invalid="true"' : ''}${required ? ' aria-required="true"' : ''} aria-describedby="${id}-help"</c:set>
    <div class="field ${status.error ? 'has-error' : ''} ${kind == 'checkbox' ? 'check' : ''}">
        <c:if test="${kind == 'checkbox'}">
            <input type="hidden" name="_${id}" value="on">
            <input type="checkbox" id="${id}" name="${id}" value="true" ${current == 'true' ? 'checked' : ''} ${aria}>
        </c:if>
        <label for="${id}"><c:out value="${label}"/><c:if test="${required}"><span class="req" title="Required">*</span></c:if></label>
        <c:choose>
            <c:when test="${kind == 'checkbox'}"></c:when>
            <c:when test="${kind == 'select'}">
                <select id="${id}" name="${id}" ${roleSwitch ? 'data-role' : ''} ${aria}>
                    <option value=""><c:out value="${empty placeholder ? 'Choose...' : placeholder}"/></option>
                    <c:forEach items="${items}" var="item">
                        <option value="<c:out value='${item.value()}'/>" ${item.value() == current ? 'selected' : ''}><c:out value="${item.label()}"/></option>
                    </c:forEach>
                </select>
            </c:when>
            <c:when test="${kind == 'textarea'}">
                <textarea id="${id}" name="${id}" rows="${empty rows ? 4 : rows}" placeholder="<c:out value='${placeholder}'/>"<c:if test="${not empty max}"> maxlength="${max}"</c:if> ${aria}>${current}</textarea>
            </c:when>
            <c:otherwise>
                <input type="${kind}" id="${id}" name="${id}" value="${current}" placeholder="<c:out value='${placeholder}'/>"
                       <c:if test="${not empty max}">maxlength="${max}"</c:if>
                       <c:if test="${kind == 'number'}">step="any" inputmode="decimal"</c:if>
                       <c:if test="${not empty autocomplete}">autocomplete="${autocomplete}"</c:if>
                       ${minutes ? 'data-minutes' : ''} ${aria}>
            </c:otherwise>
        </c:choose>
        <div id="${id}-help" class="help">
            <c:forEach items="${status.errorMessages}" var="message">
                <span class="error"><t:icon name="triangle-alert"/><c:out value="${message}"/></span>
            </c:forEach>
            <c:if test="${not empty hint}"><span><c:out value="${hint}"/></span></c:if>
        </div>
    </div>
</spring:bind>
