<t:layout title="Approve time" active="review" subtitle="Approved, billable time can go on an invoice.">
    <c:choose>
        <c:when test="${empty page.items()}"><div class="card"><t:empty title="Nothing to approve" text="Submitted time from engineers shows up here."/></div></c:when>
        <c:otherwise>
            <form id="approve" method="post" action="${ctx}/timesheets/review/approve"><t:csrf/></form>
            <div class="card">
                <div class="card-head"><label class="check"><input type="checkbox" data-select-all>Select this page <span class="muted" data-selected></span></label>
                    <button class="btn primary" form="approve"><t:icon name="check"/>Approve selected</button></div>
                <div class="table-wrap"><table class="rows">
                    <thead><tr><th><span class="sr">Select</span></th><th>Work</th><th>Date</th><th>Billable</th><th class="num">Time</th><th><span class="sr">Reject</span></th></tr></thead>
                    <tbody>
                    <c:forEach items="${page.items()}" var="e">
                        <c:if test="${e.userName() != lastUser}"><tr class="group-row"><td colspan="6"><c:out value="${e.userName()}"/></td></tr><c:set var="lastUser" value="${e.userName()}"/></c:if>
                        <tr>
                            <td data-label="Select"><input type="checkbox" name="ids" value="${e.id()}" form="approve" aria-label="Select <c:out value='${e.note()}'/>"></td>
                            <td class="lead"><strong style="font-weight: 500"><c:if test="${e.ticketId() != null}"><span class="mono">#${e.ticketId()}</span> </c:if><c:out value="${e.targetName()}"/></strong><span class="sub"><c:out value="${e.clientName()}"/>: <c:out value="${e.note()}"/></span></td>
                            <td data-label="Date" class="nowrap">${ui:date(e.workDate())}</td>
                            <td data-label="Billable">${e.billable() ? 'Yes' : 'No'}</td>
                            <td data-label="Time" class="num">${ui:duration(e.minutes())}</td>
                            <td data-label="Send back"><details class="reject"><summary class="btn small">Reject</summary>
                                <form method="post" action="${ctx}/timesheets/review/${e.id()}/reject"><t:csrf/><label class="label" for="reason-${e.id()}">Reason</label><div class="inline"><input id="reason-${e.id()}" name="reason" maxlength="300" required><button class="btn danger">Send back</button></div></form></details></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table></div>
                <t:pager page="${page}"/>
            </div>
        </c:otherwise>
    </c:choose>
</t:layout>
