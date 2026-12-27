<c:set var="manager" value="${pageContext.request.userPrincipal.principal.manager}"/>
<t:layout title="Invoices" active="invoices" subtitle="${manager ? 'Bills for approved time' : 'Bills for your company'}">
    <jsp:attribute name="actions"><c:if test="${manager}"><a class="btn primary" href="${ctx}/invoices/new"><t:icon name="plus"/>New invoice</a></c:if></jsp:attribute>
    <jsp:body>
        <c:if test="${not empty unbilled}">
            <section class="card" style="margin-bottom: 18px">
                <div class="card-head"><h2>Ready to bill</h2><span class="muted">Approved time without an invoice</span></div>
                <ul class="steps"><c:forEach items="${unbilled}" var="u">
                    <li><div><strong><c:out value="${u.clientName()}"/></strong><br><small class="muted">${ui:duration(u.minutes())} from ${ui:date(u.first())} to ${ui:date(u.last())}</small></div>
                        <a class="btn small" href="${ctx}/invoices/new?clientId=${u.clientId()}&amp;from=${u.first()}&amp;to=${u.last()}">Create invoice</a></li>
                </c:forEach></ul>
            </section>
        </c:if>
        <nav class="tabs" aria-label="Status" style="margin-bottom: 14px">
            <a href="?" ${status == null ? 'aria-current="true"' : ''}>All</a>
            <c:forEach items="${statuses}" var="s"><c:if test="${manager or s.visibleToClient}"><a href="?status=${s}" ${status == s ? 'aria-current="true"' : ''}>${ui:label(s)}</a></c:if></c:forEach>
        </nav>
        <div class="card">
            <c:choose>
                <c:when test="${empty page.items()}"><t:empty title="No invoices here"/></c:when>
                <c:otherwise>
                    <div class="table-wrap"><table class="rows">
                        <thead><tr><th>Invoice</th><th>Period</th><th>Status</th><th>Created</th><th class="num">Total</th></tr></thead>
                        <tbody><c:forEach items="${page.items()}" var="i"><tr>
                            <td class="lead"><a class="row-link mono" href="${ctx}/invoices/${i.id()}">${i.invoiceNo()}</a><span class="sub"><c:out value="${i.clientName()}"/></span></td>
                            <td data-label="Period">${ui:date(i.periodStart())} to ${ui:date(i.periodEnd())}</td><td data-label="Status"><t:status value="${i.status()}"/></td><td data-label="Created" class="muted nowrap">${ui:shortTime(i.createdAt())}</td><td data-label="Total" class="num">${ui:money(i.total())}</td>
                        </tr></c:forEach></tbody>
                    </table></div>
                    <t:pager page="${page}" query="${status == null ? '' : 'status='.concat(status)}"/>
                </c:otherwise>
            </c:choose>
        </div>
    </jsp:body>
</t:layout>
