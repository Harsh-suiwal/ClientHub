<t:layout title="Dashboard" active="dashboard" subtitle="How support, time and billing are doing today">
    <div class="card stats">
        <a class="stat" href="${ctx}/tickets"><span>Unfinished tickets</span><b>${d.counts().active()}</b><small>${d.counts().unassigned()} without an engineer</small></a>
        <a class="stat ${d.counts().overdue() > 0 ? 'alert' : ''}" href="${ctx}/tickets?overdue=true"><span><c:if test="${d.counts().overdue() > 0}"><t:icon name="triangle-alert"/></c:if>Past a deadline</span><b>${d.counts().overdue()}</b></a>
        <div class="stat"><span>Resolved on time</span><b>${d.thisMonth().percent == null ? 'No data' : d.thisMonth().percent}${d.thisMonth().percent == null ? '' : '%'}</b><small>this month, last month ${d.lastMonth().percent == null ? 'no data' : d.lastMonth().percent}${d.lastMonth().percent == null ? '' : '%'}</small></div>
        <div class="stat"><span>First reply</span><b><c:choose><c:when test="${d.firstResponseMinutes() == null}">No data</c:when><c:otherwise>${ui:duration(d.firstResponseMinutes())}</c:otherwise></c:choose></b><small>average working time, 30 days</small></div>
        <div class="stat"><span>Unpaid invoices</span><b>${ui:money(d.unpaidTotal())}</b></div>
    </div>
    <div class="dash">
        <section class="card wide">
            <div class="card-head"><h2>Unfinished tickets by priority and age</h2></div>
            <div class="body table-wrap"><table class="heat">
                <thead><tr><th>Priority</th><th>Under 1 day</th><th>1 to 3 days</th><th>3 to 7 days</th><th>Over 7 days</th><th>Total</th></tr></thead>
                <tbody><c:forEach items="${d.ages()}" var="a"><tr><td><t:priority value="${a.priority()}"/></td>
                    <c:forEach items="${a.cells}" var="n"><td class="cell ${n == 0 ? 'zero' : ''}" style="--h: ${ui:percent(n, d.counts().active())}">${n}</td></c:forEach>
                    <td><b>${a.total}</b></td></tr></c:forEach></tbody>
            </table></div>
        </section>
        <section class="card slim">
            <div class="card-head"><h2>Past a deadline</h2><a href="${ctx}/tickets?overdue=true">See all</a></div>
            <c:if test="${empty d.urgent()}"><t:empty title="Nothing is late" text="All running tickets are within their deadlines."/></c:if>
            <ul class="steps"><c:forEach items="${d.urgent()}" var="row"><li><div><a class="row-link" href="${ctx}/tickets/${row.id()}"><c:out value="${row.title()}"/></a><br><small class="muted"><span class="mono">#${row.id()}</span> <c:out value="${row.clientName()}"/>, was due ${ui:shortTime(row.nextDue())}</small></div><t:priority value="${row.priority()}"/></li></c:forEach></ul>
        </section>
        <section class="card wide">
            <div class="card-head"><h2>New tickets per day</h2><span class="muted">Last 14 days</span></div>
            <div class="body"><ul class="columns"><c:forEach items="${d.created()}" var="c"><li title="${c.count()} on ${ui:date(c.day())}"><div class="col"><b>${c.count() == 0 ? '' : c.count()}</b><i style="height: ${ui:percent(c.count(), d.createdMax()) * 0.82}%"></i></div><span>${ui:day(c.day(), 'd MMM')}</span></li></c:forEach></ul></div>
        </section>
        <section class="card slim">
            <div class="card-head"><h2>Workload</h2><span class="muted">Tickets in progress, limit ${d.maxWorkload()}</span></div>
            <div class="body"><c:if test="${empty d.workload()}"><p class="muted">No engineers yet</p></c:if>
                <ul class="hbars"><c:forEach items="${d.workload()}" var="w"><li><div><a class="row-link" href="${ctx}/tickets?assigneeId=${w.id()}"><c:out value="${w.name()}"/></a><b>${w.workload()}</b></div><div class="meter ${w.workload() >= d.maxWorkload() ? 'full' : ''}"><i style="width: ${ui:percent(w.workload(), d.maxWorkload())}%"></i></div></li></c:forEach></ul></div>
        </section>
        <section class="card wide">
            <div class="card-head"><h2>Unpaid by client</h2><a href="${ctx}/invoices?status=ISSUED">Issued invoices</a></div>
            <div class="body"><c:if test="${empty d.unpaid()}"><p class="muted">Every issued invoice is paid</p></c:if>
                <ul class="hbars"><c:forEach items="${d.unpaid()}" var="u"><li><div><span><c:out value="${u.clientName()}"/> <small class="muted">${u.invoices()} ${u.invoices() == 1 ? 'invoice' : 'invoices'}</small></span><b>${ui:money(u.total())}</b></div><div class="meter"><i style="width: ${ui:percent(u.total(), d.unpaidTotal())}%"></i></div></li></c:forEach></ul></div>
        </section>
        <section class="card slim">
            <div class="card-head"><h2>Billable time this month</h2></div>
            <div class="body"><c:choose>
                <c:when test="${d.totalMinutes() == 0}"><p class="muted">No data</p></c:when>
                <c:otherwise><ul class="hbars"><li><div><span>${ui:duration(d.billableMinutes())} of ${ui:duration(d.totalMinutes())}</span><b>${ui:percent(d.billableMinutes(), d.totalMinutes())}%</b></div><div class="meter"><i style="width: ${ui:percent(d.billableMinutes(), d.totalMinutes())}%"></i></div></li></ul></c:otherwise>
            </c:choose></div>
        </section>
    </div>
</t:layout>
