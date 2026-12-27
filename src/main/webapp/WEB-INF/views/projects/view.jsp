<c:set var="manager" value="${pageContext.request.userPrincipal.principal.manager}"/>
<t:layout title="${p.name()}" active="projects" back="/projects" backLabel="Projects" subtitle="${p.clientName()}, ${p.contractName()}">
    <jsp:attribute name="actions">
        <c:choose>
            <c:when test="${manager}"><a class="btn" href="${ctx}/projects/${p.id()}/edit"><t:icon name="pencil"/>Edit</a></c:when>
            <c:when test="${p.status() == 'ACTIVE'}"><a class="btn primary" href="${ctx}/timesheets?target=P${p.id()}"><t:icon name="clock"/>Log time</a></c:when>
        </c:choose>
    </jsp:attribute>
    <jsp:body>
        <div class="card stats">
            <div class="stat"><span>Status</span><div style="margin-top: 7px"><t:status value="${p.status()}"/></div></div>
            <div class="stat"><span>Time logged</span><b>${ui:duration(p.totalMinutes())}</b></div>
            <div class="stat"><span>Time approved</span><b>${ui:duration(p.approvedMinutes())}</b></div>
            <c:if test="${manager}"><div class="stat"><span>Hourly rate</span><b>${ui:money(p.hourlyRate())}</b></div></c:if>
            <div class="stat"><span>Dates</span><small>${ui:date(p.startsOn())}<br>to ${ui:date(p.endsOn())}</small></div>
        </div>
        <div class="split">
            <div class="stack">
                <section class="card">
                    <div class="card-head"><h2>Milestones</h2></div>
                    <c:if test="${empty p.milestones()}"><t:empty title="No milestones yet"/></c:if>
                    <ul class="steps">
                        <c:forEach items="${p.milestones()}" var="s">
                            <c:set var="done" value="${s.completedOn() != null}"/>
                            <li class="${done ? 'done' : ''}">
                                <c:choose>
                                    <c:when test="${manager}"><form method="post" action="${ctx}/projects/${p.id()}/milestones/${s.id()}/toggle"><t:csrf/><button class="tick" aria-label="${done ? 'Open again' : 'Mark as done'}: <c:out value='${s.name()}'/>"><t:icon name="check"/></button></form></c:when>
                                    <c:otherwise><span class="tick"><t:icon name="check"/></span></c:otherwise>
                                </c:choose>
                                <div><strong><c:out value="${s.name()}"/></strong><br><small class="${s.late() ? 'late' : 'muted'}"><c:choose><c:when test="${done}">Done on ${ui:date(s.completedOn())}</c:when><c:when test="${s.late()}">Late, was due on ${ui:date(s.dueOn())}</c:when><c:otherwise>Due on ${ui:date(s.dueOn())}</c:otherwise></c:choose></small></div>
                            </li>
                        </c:forEach>
                    </ul>
                    <c:if test="${manager}">
                        <form class="add" method="post" action="${ctx}/projects/${p.id()}/milestones"><t:csrf/>
                            <div class="field"><label for="ms-name">New milestone</label><input id="ms-name" name="name" maxlength="120" required></div>
                            <div class="field" style="flex: 0 1 170px"><label for="ms-due">Due</label><input type="date" id="ms-due" name="dueOn" required></div>
                            <button class="btn"><t:icon name="plus"/>Add</button>
                        </form>
                    </c:if>
                </section>
                <section class="card">
                    <div class="card-head"><h2>Latest time</h2></div>
                    <c:choose>
                        <c:when test="${empty p.recentTime()}"><t:empty title="No time logged yet"/></c:when>
                        <c:otherwise><div class="table-wrap"><table class="rows">
                            <thead><tr><th>Work</th><th>Date</th><th>Engineer</th><th>Status</th><th class="num">Time</th></tr></thead>
                            <tbody><c:forEach items="${p.recentTime()}" var="e"><tr>
                                <td class="lead"><c:out value="${e.note()}"/></td><td data-label="Date" class="nowrap">${ui:date(e.workDate())}</td><td data-label="Engineer"><c:out value="${e.userName()}"/></td><td data-label="Status"><t:status value="${e.status()}"/></td><td data-label="Time" class="num">${ui:duration(e.minutes())}</td>
                            </tr></c:forEach></tbody>
                        </table></div></c:otherwise>
                    </c:choose>
                </section>
            </div>
            <aside class="card">
                <div class="card-head"><h2>Members</h2><small class="muted">Managed by <c:out value="${p.managerName()}"/></small></div>
                <c:if test="${empty p.members()}"><t:empty title="No members yet" text="Only members can log time."/></c:if>
                <ul class="steps">
                    <c:forEach items="${p.members()}" var="m">
                        <li><span class="avatar" aria-hidden="true"><c:out value="${ui:initials(m.name())}"/></span><div><strong><c:out value="${m.name()}"/></strong><br><small class="muted">${ui:duration(m.minutes())} logged</small></div>
                            <c:if test="${manager}"><form method="post" action="${ctx}/projects/${p.id()}/members/${m.id()}/remove"><t:csrf/><button class="icon-btn" aria-label="Remove <c:out value='${m.name()}'/>"><t:icon name="x"/></button></form></c:if></li>
                    </c:forEach>
                </ul>
                <c:if test="${manager}">
                    <form class="add" method="post" action="${ctx}/projects/${p.id()}/members"><t:csrf/><div class="field"><label for="userId">Add an engineer</label>
                        <div class="inline"><select id="userId" name="userId" required><option value="">Choose...</option><c:forEach items="${engineers}" var="o"><option value="${o.value()}"><c:out value="${o.label()}"/></option></c:forEach></select><button class="btn">Add</button></div></div></form>
                </c:if>
            </aside>
        </div>
    </jsp:body>
</t:layout>
