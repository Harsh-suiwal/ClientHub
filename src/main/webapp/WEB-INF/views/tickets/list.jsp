<c:set var="mine" value="${pageContext.request.userPrincipal.principal}"/>
<c:set var="qs"><c:out value="${query}"/></c:set>
<t:layout title="Tickets" active="tickets" subtitle="${mine.client ? 'Requests from your company' : 'Requests from all clients'}">
    <jsp:attribute name="actions">
        <nav class="tabs" aria-label="View">
            <a href="?${qs}" ${view == 'list' ? 'aria-current="true"' : ''}><t:icon name="list"/>List</a>
            <a href="?view=board&amp;${qs}" ${view == 'board' ? 'aria-current="true"' : ''}><t:icon name="columns-3"/>Board</a>
        </nav>
    </jsp:attribute>
    <jsp:body>
        <c:set var="v" value="${view == 'board' ? 'view=board&amp;' : ''}"/>
        <div class="card stats">
            <a class="stat" href="?${v}" ${empty query ? 'aria-current="true"' : ''}><span>Not finished</span><b>${counts.active()}</b></a>
            <a class="stat ${counts.overdue() > 0 ? 'alert' : ''}" href="?${v}overdue=true" ${filter.overdue ? 'aria-current="true"' : ''}><span><c:if test="${counts.overdue() > 0}"><t:icon name="triangle-alert"/></c:if>Past a deadline</span><b>${counts.overdue()}</b></a>
            <a class="stat" href="?${v}status=WAITING_CLIENT" ${filter.status == 'WAITING_CLIENT' ? 'aria-current="true"' : ''}><span>${mine.client ? 'Waiting for you' : 'Waiting for client'}</span><b>${counts.waiting()}</b></a>
            <c:choose>
                <c:when test="${mine.engineer}"><a class="stat" href="?${v}assigneeId=${mine.id}" ${filter.assigneeId == mine.id ? 'aria-current="true"' : ''}><span>My tickets</span><b><t:icon name="arrow-right"/></b></a></c:when>
                <c:when test="${mine.client}"><a class="stat" href="?${v}status=RESOLVED" ${filter.status == 'RESOLVED' ? 'aria-current="true"' : ''}><span>Ready to close</span><b><t:icon name="arrow-right"/></b></a></c:when>
            </c:choose>
            <c:if test="${!mine.client}"><a class="stat" href="?${v}assigneeId=0" ${filter.assigneeId == 0 ? 'aria-current="true"' : ''}><span>Nobody assigned</span><b>${counts.unassigned()}</b></a></c:if>
        </div>

        <form class="filters" method="get" data-auto role="search">
            <c:if test="${view == 'board'}"><input type="hidden" name="view" value="board"></c:if>
            <div class="search"><t:icon name="search"/><label class="sr" for="q">Search by title or number</label>
                <input type="search" id="q" name="q" value="<c:out value='${filter.q}'/>" placeholder="Search title or #number"></div>
            <label class="sr" for="status">Status</label>
            <select id="status" name="status"><option value="">Any status</option>
                <c:forEach items="${statuses}" var="o"><option value="${o.value()}" ${o.value() == filter.status ? 'selected' : ''}>${o.label()}</option></c:forEach></select>
            <label class="sr" for="priority">Priority</label>
            <select id="priority" name="priority"><option value="">Any priority</option>
                <c:forEach items="${priorities}" var="o"><option value="${o.value()}" ${o.value() == filter.priority ? 'selected' : ''}>${o.label()}</option></c:forEach></select>
            <c:if test="${!mine.client}">
                <label class="sr" for="clientId">Client</label>
                <select id="clientId" name="clientId"><option value="">Any client</option>
                    <c:forEach items="${clients}" var="o"><option value="${o.value()}" ${o.value() == filter.clientId ? 'selected' : ''}><c:out value="${o.label()}"/></option></c:forEach></select>
                <label class="sr" for="assigneeId">Assignee</label>
                <select id="assigneeId" name="assigneeId"><option value="">Any engineer</option><option value="0" ${filter.assigneeId == 0 ? 'selected' : ''}>Nobody</option>
                    <c:forEach items="${engineers}" var="o"><option value="${o.value()}" ${o.value() == filter.assigneeId ? 'selected' : ''}><c:out value="${o.label()}"/></option></c:forEach></select>
            </c:if>
            <label class="check"><input type="checkbox" name="overdue" value="true" ${filter.overdue ? 'checked' : ''}>Overdue</label>
            <button class="btn">Search</button>
            <c:if test="${not empty query}"><a class="btn" href="?${v}"><t:icon name="x"/>Clear</a></c:if>
        </form>

        <c:choose>
            <c:when test="${view == 'board'}">
                <div class="board">
                    <c:forEach items="${board}" var="lane">
                        <section class="lane" aria-label="${ui:label(lane.key)}">
                            <header><t:status value="${lane.key}"/><span class="mono muted">${fn:length(lane.value)}</span></header>
                            <c:if test="${empty lane.value}"><p class="none">No tickets here</p></c:if>
                            <ul>
                                <c:forEach items="${lane.value}" var="row">
                                    <li><a class="tile" href="${ctx}/tickets/${row.id()}">
                                        <span class="line"><span class="mono">#${row.id()}</span><t:priority value="${row.priority()}"/></span>
                                        <strong><c:out value="${row.title()}"/></strong>
                                        <span class="line"><span><c:out value="${row.clientName()}"/></span><t:status value="${row.slaState(now)}"/></span>
                                        <span class="line"><span><c:out value="${row.assigneeName() == null ? 'Nobody assigned' : row.assigneeName()}"/></span></span>
                                    </a></li>
                                </c:forEach>
                            </ul>
                        </section>
                    </c:forEach>
                </div>
            </c:when>
            <c:when test="${empty page.items()}">
                <div class="card"><t:empty title="No tickets here" text="${empty query ? 'New requests will show up in this list.' : 'Try fewer filters.'}">
                    <c:if test="${mine.client}"><a class="btn primary" href="${ctx}/tickets/new"><t:icon name="plus"/>New ticket</a></c:if>
                </t:empty></div>
            </c:when>
            <c:otherwise>
                <div class="card">
                    <div class="table-wrap"><table class="rows">
                        <thead><tr><th>Ticket</th><th>Status</th><th>Priority</th><th>Next deadline</th><th>Engineer</th><th>Opened</th></tr></thead>
                        <tbody>
                        <c:forEach items="${page.items()}" var="row">
                            <tr>
                                <td class="lead"><a class="row-link" href="${ctx}/tickets/${row.id()}"><c:out value="${row.title()}"/></a>
                                    <span class="sub"><span class="mono">#${row.id()}</span> <c:if test="${!mine.client}"><c:out value="${row.clientName()}"/>, </c:if><c:out value="${row.categoryName()}"/></span></td>
                                <td data-label="Status"><t:status value="${row.status()}"/></td>
                                <td data-label="Priority"><t:priority value="${row.priority()}"/></td>
                                <td data-label="Deadline"><span><t:status value="${row.slaState(now)}"/><c:if test="${row.status() == 'OPEN' or row.status() == 'IN_PROGRESS'}"><span class="sub">${ui:shortTime(row.nextDue())}</span></c:if></span></td>
                                <td data-label="Engineer"><c:out value="${row.assigneeName() == null ? 'Nobody yet' : row.assigneeName()}"/></td>
                                <td data-label="Opened" class="nowrap muted">${ui:shortTime(row.createdAt())}</td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table></div>
                    <t:pager page="${page}" query="${query}"/>
                </div>
            </c:otherwise>
        </c:choose>
    </jsp:body>
</t:layout>
