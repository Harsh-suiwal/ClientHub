<t:layout title="Calendars" active="calendars" subtitle="Deadlines count only the hours that are open here">
    <jsp:attribute name="actions"><a class="btn primary" href="${ctx}/admin/calendars/new"><t:icon name="plus"/>New calendar</a></jsp:attribute>
    <jsp:body>
        <c:if test="${empty page.items()}"><div class="card"><t:empty title="No calendars yet" text="A contract needs working hours."/></div></c:if>
        <div class="cards"><c:forEach items="${page.items()}" var="k">
            <section class="card pad stack" style="gap: 14px">
                <div class="page-head" style="margin: 0"><div><h2><c:out value="${k.name()}"/></h2><small class="muted"><c:out value="${k.timeZone()}"/></small></div><a class="btn small" href="${ctx}/admin/calendars/${k.id()}"><t:icon name="pencil"/>Edit</a></div>
                <div><ul class="cal"><c:forEach items="${k.days()}" var="d"><li><span>${fn:substring(ui:label(d.day()), 0, 3)}</span><div class="day" title="<c:if test='${empty d.windows()}'>Closed</c:if><c:forEach items='${d.windows()}' var='w'>${w.opens()} to ${w.closes()} </c:forEach>"><c:forEach items="${d.windows()}" var="w"><i style="left: ${w.opensMinute() / 14.4}%; width: ${(w.closesMinute() - w.opensMinute()) / 14.4}%"></i></c:forEach></div></li></c:forEach></ul><div class="scale"><span>0:00</span><span>6:00</span><span>12:00</span><span>18:00</span><span>24:00</span></div></div>
                <small class="muted"><c:choose><c:when test="${empty k.holidays()}">No holidays</c:when><c:otherwise>Holidays: <c:forEach items="${k.holidays()}" var="h" varStatus="s">${ui:date(h)}${s.last ? '' : ', '}</c:forEach></c:otherwise></c:choose></small>
            </section>
        </c:forEach></div>
        <c:if test="${page.pages > 1}"><div class="card" style="margin-top: 16px"><t:pager page="${page}"/></div></c:if>
    </jsp:body>
</t:layout>
