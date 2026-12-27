<t:layout title="Contracts" active="contracts" subtitle="The price per hour and the promised times for each client">
    <jsp:attribute name="actions"><a class="btn primary" href="${ctx}/admin/contracts/new"><t:icon name="plus"/>New contract</a></jsp:attribute>
    <jsp:body><div class="card"><c:choose>
        <c:when test="${empty page.items()}"><t:empty title="No contracts yet" text="Clients need a contract before they can open tickets."/></c:when>
        <c:otherwise>
            <div class="table-wrap"><table class="rows"><thead><tr><th>Contract</th><th>Dates</th><th>Working hours</th><th>Priorities</th><th class="num">Rate per hour</th><th>State</th></tr></thead>
                <tbody><c:forEach items="${page.items()}" var="k"><tr><td class="lead"><a class="row-link" href="${ctx}/admin/contracts/${k.id()}"><c:out value="${k.name()}"/></a><span class="sub"><c:out value="${k.clientName()}"/></span></td><td data-label="Dates">${ui:date(k.startsOn())} to ${ui:date(k.endsOn())}</td><td data-label="Hours"><c:out value="${k.calendarName()}"/></td><td data-label="Priorities"><c:if test="${empty k.priorities()}">None</c:if><c:forEach items="${k.priorities()}" var="p" varStatus="s">${ui:label(p)}${s.last ? '' : ', '}</c:forEach></td><td data-label="Rate" class="num">${ui:money(k.hourlyRate())}</td><td data-label="State"><span class="chip ${k.state() == 'Active' ? 'is-ACTIVE' : k.state() == 'Upcoming' ? 'is-PLANNED' : ''}">${k.state()}</span></td></tr></c:forEach></tbody></table></div>
            <t:pager page="${page}"/>
        </c:otherwise></c:choose></div></jsp:body>
</t:layout>
