<%@ tag pageEncoding="UTF-8" %>
<%-- A deadline as ten blocks of working time. Used blocks are filled. --%>
<%@ attribute name="name" required="true" %>
<%@ attribute name="value" required="true" type="com.clienthub.ticket.TicketView.Sla" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="ui" uri="/ui" %>
<div class="sla is-${value.state()}">
    <div class="sla-top"><strong><c:out value="${name}"/></strong><t:status value="${value.state()}"/></div>
    <c:choose>
        <c:when test="${value.doneAt() != null}">
            <p>Done ${ui:time(value.doneAt())}<br><span class="muted">Due ${ui:time(value.dueAt())}</span></p>
        </c:when>
        <c:otherwise>
            <div class="blocks" role="img" aria-label="${value.percentUsed()}% of the working time is used">
                <c:forEach begin="1" end="10" var="block"><i class="${value.percentUsed() >= block * 10 - 5 ? 'on' : ''}"></i></c:forEach>
            </div>
            <p>
                <c:choose>
                    <c:when test="${value.state() == 'OVERDUE'}">The deadline has passed</c:when>
                    <c:when test="${value.state() == 'PAUSED'}"><b>${ui:duration(value.leftMinutes())}</b> of working time left when the clock continues</c:when>
                    <c:otherwise><b>${ui:duration(value.leftMinutes())}</b> of working time left</c:otherwise>
                </c:choose>
                <br><span class="muted">Due ${ui:time(value.dueAt())}</span>
            </p>
        </c:otherwise>
    </c:choose>
</div>
