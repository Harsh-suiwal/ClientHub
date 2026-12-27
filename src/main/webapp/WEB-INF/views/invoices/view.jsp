<t:layout title="Invoice ${i.invoiceNo()}" active="invoices" back="/invoices" backLabel="Invoices">
    <jsp:attribute name="actions">
        <button type="button" class="btn" data-print><t:icon name="printer"/>Print</button>
        <a class="btn" href="${ctx}/invoices/${i.id()}/pdf"><t:icon name="download"/>PDF</a>
        <c:forEach items="${moves}" var="to">
            <form method="post" action="${ctx}/invoices/${i.id()}/status"><t:csrf/><input type="hidden" name="to" value="${to}">
                <c:choose>
                    <c:when test="${to == 'VOID'}"><button class="btn danger" data-confirm="Void this invoice? The invoice stays in the list, and its time can be billed again."><t:icon name="VOID"/>Void</button></c:when>
                    <c:when test="${to == 'ISSUED'}"><button class="btn primary" data-confirm="Issue this invoice? The client can see it after that."><t:icon name="ISSUED"/>Issue</button></c:when>
                    <c:otherwise><button class="btn primary"><t:icon name="PAID"/>Mark as paid</button></c:otherwise>
                </c:choose>
            </form>
        </c:forEach>
    </jsp:attribute>
    <jsp:body>
        <article class="card paper">
            <header><span class="brand"><img src="${ctx}/assets/favicon.svg" alt="" width="30" height="30">ClientHub</span><div style="text-align: right"><strong class="mono">${i.invoiceNo()}</strong><br><t:status value="${i.status()}"/></div></header>
            <div class="parties">
                <div><span>Bill to</span><strong><c:out value="${i.clientName()}"/></strong><br><c:out value="${i.billingEmail()}"/></div>
                <div><span>Period</span>${ui:date(i.periodStart())}<br>to ${ui:date(i.periodEnd())}</div>
                <div><span>Date</span>${ui:time(i.createdAt())}</div>
                <div><span>Total time</span>${ui:duration(i.totalMinutes())}</div>
            </div>
            <div class="table-wrap"><table class="rows">
                <thead><tr><th>Work</th><th class="num">Time</th><th class="num">Rate per hour</th><th class="num">Amount</th></tr></thead>
                <tbody><c:forEach items="${i.lines()}" var="l"><tr><td class="lead"><c:out value="${l.description()}"/></td><td data-label="Time" class="num">${ui:duration(l.minutes())}</td><td data-label="Rate" class="num">${ui:money(l.hourlyRate())}</td><td data-label="Amount" class="num">${ui:money(l.amount())}</td></tr></c:forEach></tbody>
            </table></div>
            <div class="totals"><div><span>Subtotal</span><span class="num">${ui:money(i.subtotal())}</span></div><div><span>Tax ${i.taxRate()}%</span><span class="num">${ui:money(i.taxAmount())}</span></div><div class="sum"><span>Total</span><span class="num">${ui:money(i.total())}</span></div></div>
        </article>
    </jsp:body>
</t:layout>
