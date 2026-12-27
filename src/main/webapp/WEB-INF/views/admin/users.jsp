<t:layout title="Users" active="users">
    <jsp:attribute name="actions"><a class="btn primary" href="${ctx}/admin/users/new"><t:icon name="user-plus"/>New user</a></jsp:attribute>
    <jsp:body>
        <form class="filters" method="get" role="search"><div class="search"><t:icon name="search"/><label class="sr" for="q">Search by name or email</label><input type="search" id="q" name="q" value="<c:out value='${q}'/>" placeholder="Search name or email"></div><button class="btn">Search</button></form>
        <div class="card"><c:choose>
            <c:when test="${empty page.items()}"><t:empty title="No users found" text="Try another name."/></c:when>
            <c:otherwise>
                <div class="table-wrap"><table class="rows"><thead><tr><th>Name</th><th>Role</th><th>Company</th><th>Access</th></tr></thead>
                    <tbody><c:forEach items="${page.items()}" var="u"><tr><td class="lead"><a class="row-link" href="${ctx}/admin/users/${u.id()}"><c:out value="${u.fullName()}"/></a><span class="sub"><c:out value="${u.email()}"/></span></td><td data-label="Role">${ui:label(u.role())}</td><td data-label="Company"><c:out value="${u.clientName() == null ? 'Our team' : u.clientName()}"/></td><td data-label="Access"><span class="chip ${u.active() ? 'is-ACTIVE' : ''}">${u.active() ? 'Can log in' : 'Off'}</span></td></tr></c:forEach></tbody></table></div>
                <c:url value="" var="userQuery"><c:param name="q" value="${q}"/></c:url>
                <t:pager page="${page}" query="${fn:substringAfter(userQuery, '?')}"/>
            </c:otherwise>
        </c:choose></div>
    </jsp:body>
</t:layout>
