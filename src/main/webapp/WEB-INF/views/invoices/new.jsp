<t:layout title="New invoice" active="invoices" back="/invoices" backLabel="Invoices" subtitle="Bills all approved, billable time of one client in a period.">
    <div class="split">
        <form:form modelAttribute="form" action="${ctx}/invoices" method="post" cssClass="form card pad" novalidate="novalidate">
            <t:errors/>
            <t:field path="clientId" label="Client" type="select" items="${clients}" required="true"/>
            <div class="pair">
                <t:field path="periodStart" label="First day" type="date" required="true"/>
                <t:field path="periodEnd" label="Last day" type="date" required="true"/>
            </div>
            <t:field path="taxRate" label="Tax rate in percent" type="number" required="true"/>
            <div class="form-foot"><button class="btn primary">Create draft</button><a class="btn" href="${ctx}/invoices">Cancel</a></div>
        </form:form>
        <aside class="card">
            <div class="card-head"><h2>Ready to bill</h2></div>
            <c:if test="${empty unbilled}"><t:empty title="All approved time is billed"/></c:if>
            <ul class="steps"><c:forEach items="${unbilled}" var="u"><li><div><strong><c:out value="${u.clientName()}"/></strong><br><small class="muted">${ui:duration(u.minutes())}, ${ui:date(u.first())} to ${ui:date(u.last())}</small></div><a class="btn small" href="?clientId=${u.clientId()}&amp;from=${u.first()}&amp;to=${u.last()}">Use</a></li></c:forEach></ul>
        </aside>
    </div>
</t:layout>
