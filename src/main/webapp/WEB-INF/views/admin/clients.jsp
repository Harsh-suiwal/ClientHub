<t:layout title="Clients" active="clients">
    <jsp:attribute name="actions"><a class="btn primary" href="${ctx}/admin/clients/new"><t:icon name="plus"/>New client</a></jsp:attribute>
    <jsp:body><div class="card"><c:choose>
        <c:when test="${empty page.items()}"><t:empty title="No clients yet" text="Add your first client company."/></c:when>
        <c:otherwise>
            <div class="table-wrap"><table class="rows"><thead><tr><th>Company</th><th>Billing email</th><th class="num">Users</th><th class="num">Contracts</th><th>State</th></tr></thead>
                <tbody><c:forEach items="${page.items()}" var="k"><tr><td class="lead"><a class="row-link" href="${ctx}/admin/clients/${k.id()}"><c:out value="${k.name()}"/></a><span class="sub mono"><c:out value="${k.code()}"/></span></td><td data-label="Billing email"><c:out value="${k.billingEmail()}"/></td><td data-label="Users" class="num">${k.users()}</td><td data-label="Contracts" class="num">${k.contracts()}</td><td data-label="State"><span class="chip ${k.active() ? 'is-ACTIVE' : ''}">${k.active() ? 'Active' : 'Not active'}</span></td></tr></c:forEach></tbody></table></div>
            <t:pager page="${page}"/>
        </c:otherwise></c:choose></div></jsp:body>
</t:layout>
