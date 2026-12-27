<%@ tag pageEncoding="UTF-8" %>
<%@ attribute name="page" required="true" type="com.clienthub.common.Page" %>
<%@ attribute name="query" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="base"><c:out value="?${empty query ? '' : query}${empty query ? '' : '&'}page="/></c:set>
<nav class="pager" aria-label="Pages">
    <span>${page.from} to ${page.to} of ${page.total()}</span>
    <c:if test="${page.pages > 1}">
        <c:choose>
            <c:when test="${page.number() > 1}"><a class="btn small" href="${base}${page.number() - 1}"><t:icon name="chevron-left"/>Previous</a></c:when>
            <c:otherwise><span class="btn small off"><t:icon name="chevron-left"/>Previous</span></c:otherwise>
        </c:choose>
        <span>Page ${page.number()} of ${page.pages}</span>
        <c:choose>
            <c:when test="${page.number() < page.pages}"><a class="btn small" href="${base}${page.number() + 1}">Next<t:icon name="chevron-right"/></a></c:when>
            <c:otherwise><span class="btn small off">Next<t:icon name="chevron-right"/></span></c:otherwise>
        </c:choose>
    </c:if>
</nav>
