<t:layout title="My time" active="timesheets" subtitle="${ui:date(week.monday())} to ${ui:date(week.sunday)}">
    <jsp:attribute name="actions">
        <a class="btn" href="${ctx}/timesheets?week=${week.previous}" aria-label="Previous week"><t:icon name="chevron-left"/></a>
        <a class="btn" href="${ctx}/timesheets">This week</a>
        <a class="btn" href="${ctx}/timesheets?week=${week.next}" aria-label="Next week"><t:icon name="chevron-right"/></a>
        <c:if test="${week.openEntries() > 0}">
            <form method="post" action="${ctx}/timesheets/submit"><t:csrf/><input type="hidden" name="week" value="${week.monday()}">
                <button class="btn primary" data-confirm="Send ${week.openEntries()} ${week.openEntries() == 1 ? 'entry' : 'entries'} for approval? You can't edit them after that."><t:icon name="SUBMITTED"/>Submit week</button></form>
        </c:if>
    </jsp:attribute>
    <jsp:body>
        <div class="split">
            <div class="stack">
                <section class="card" aria-label="Time per day">
                    <div class="card-head"><h2>${ui:duration(week.totalMinutes())} this week</h2><span class="muted">${ui:duration(week.billableMinutes())} billable</span></div>
                    <div class="week">
                        <c:forEach items="${week.days()}" var="d">
                            <div class="${d.today() ? 'today' : ''}"><strong>${ui:day(d.date(), 'EEE')}</strong>
                                <div class="bar" title="${ui:duration(d.minutes())} on ${ui:date(d.date())}"><i style="height: ${ui:percent(d.minutes(), 600)}%"></i></div>
                                <b>${d.minutes() == 0 ? '-' : ui:duration(d.minutes())}</b></div>
                        </c:forEach>
                    </div>
                </section>
                <section class="card">
                    <c:choose>
                        <c:when test="${empty week.entries()}"><t:empty title="No time in this week" text="Add your first entry with the form."/></c:when>
                        <c:otherwise><div class="table-wrap"><table class="rows">
                            <thead><tr><th>Work</th><th>Status</th><th class="num">Time</th><th><span class="sr">Actions</span></th></tr></thead>
                            <tbody>
                            <c:forEach items="${week.entries()}" var="e">
                                <c:if test="${e.workDate() != lastDate}"><tr class="group-row"><td colspan="4">${ui:day(e.workDate(), 'EEEE, d MMMM')}</td></tr><c:set var="lastDate" value="${e.workDate()}"/></c:if>
                                <tr>
                                    <td class="lead"><strong style="font-weight: 500"><c:if test="${e.ticketId() != null}"><span class="mono">#${e.ticketId()}</span> </c:if><c:out value="${e.targetName()}"/></strong><span class="sub"><c:out value="${e.note()}"/>${e.billable() ? '' : ' (not billable)'}</span>
                                        <c:if test="${e.rejectedReason() != null}"><span class="error"><t:icon name="REJECTED"/><c:out value="${e.rejectedReason()}"/></span></c:if></td>
                                    <td data-label="Status"><t:status value="${e.status()}"/></td>
                                    <td data-label="Time" class="num">${ui:duration(e.minutes())}</td>
                                    <td class="act"><c:if test="${e.status().editable}"><div class="inline" style="justify-content: flex-end">
                                        <a class="icon-btn" href="${ctx}/timesheets/${e.id()}" aria-label="Edit"><t:icon name="pencil"/></a>
                                        <form method="post" action="${ctx}/timesheets/${e.id()}/delete"><t:csrf/><input type="hidden" name="week" value="${week.monday()}"><button class="icon-btn" aria-label="Delete" data-confirm="Delete this time entry?"><t:icon name="trash-2"/><span class="sr">Delete</span></button></form></div></c:if></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table></div></c:otherwise>
                    </c:choose>
                </section>
            </div>
            <aside class="card pad">
                <h2 style="margin-bottom: 14px">${form.id == null ? 'Log time' : 'Edit entry'}</h2>
                <c:choose>
                    <c:when test="${empty targets}"><p class="muted">You have no tickets or active projects yet. Claim a ticket first.</p><a class="btn" style="margin-top: 12px" href="${ctx}/tickets?assigneeId=0">Find a ticket</a></c:when>
                    <c:otherwise>
                        <form:form modelAttribute="form" action="${ctx}/timesheets" method="post" cssClass="form" novalidate="novalidate">
                            <t:errors/>
                            <form:hidden path="id"/>
                            <t:field path="target" label="Ticket or project" type="select" items="${targets}" required="true"/>
                            <t:field path="workDate" label="Date" type="date" required="true"/>
                            <div><t:field path="minutes" label="Minutes" type="number" minutes="true" required="true"/>
                                <div class="quick" style="margin-top: 8px"><button type="button" class="btn small" data-set-minutes="30">30m</button><button type="button" class="btn small" data-set-minutes="60">1h</button><button type="button" class="btn small" data-set-minutes="120">2h</button><button type="button" class="btn small" data-set-minutes="240">4h</button></div></div>
                            <t:field path="note" label="What did you do?" type="textarea" rows="3" max="500" required="true"/>
                            <t:field path="billable" label="Billable to the client" type="checkbox"/>
                            <div class="form-foot"><button class="btn primary">Save</button><c:if test="${form.id != null}"><a class="btn" href="${ctx}/timesheets?week=${week.monday()}">Cancel</a></c:if></div>
                        </form:form>
                    </c:otherwise>
                </c:choose>
            </aside>
        </div>
    </jsp:body>
</t:layout>
