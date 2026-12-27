<c:set var="manager" value="${pageContext.request.userPrincipal.principal.manager}"/>
<t:layout title="Projects" active="projects" subtitle="${manager ? 'All client projects' : 'Projects where you are a member'}">
    <jsp:attribute name="actions"><c:if test="${manager}"><a class="btn primary" href="${ctx}/projects/new"><t:icon name="plus"/>New project</a></c:if></jsp:attribute>
    <jsp:body>
        <nav class="tabs" aria-label="Status" style="margin-bottom: 18px">
            <a href="?" ${status == null ? 'aria-current="true"' : ''}>All</a>
            <c:forEach items="${statuses}" var="s"><a href="?status=${s}" ${status == s ? 'aria-current="true"' : ''}>${ui:label(s)}</a></c:forEach>
        </nav>
        <c:choose>
            <c:when test="${empty page.items()}"><div class="card"><t:empty title="No projects here" text="${manager ? 'Create one for a client contract.' : 'A manager adds you to a project.'}"/></div></c:when>
            <c:otherwise>
                <div class="projects">
                    <c:forEach items="${page.items()}" var="p">
                        <a class="card project" href="${ctx}/projects/${p.id()}">
                            <div><div><h2><c:out value="${p.name()}"/></h2><span class="muted"><c:out value="${p.clientName()}"/></span></div><t:status value="${p.status()}"/></div>
                            <div>
                                <div class="meter" role="img" aria-label="${p.milestonesDone()} of ${p.milestones()} milestones done"><i style="width: ${ui:percent(p.milestonesDone(), p.milestones())}%"></i></div>
                                <small class="muted">${p.milestones() == 0 ? 'No milestones yet' : ''}<c:if test="${p.milestones() > 0}">${p.milestonesDone()} of ${p.milestones()} milestones done</c:if></small>
                            </div>
                            <small class="muted">${ui:date(p.startsOn())} to ${ui:date(p.endsOn())}<br><c:out value="${p.managerName()}"/>, ${p.members()} ${p.members() == 1 ? 'member' : 'members'}</small>
                        </a>
                    </c:forEach>
                </div>
                <c:if test="${page.pages > 1}"><div class="card" style="margin-top: 16px"><t:pager page="${page}" query="${status == null ? '' : 'status='.concat(status)}"/></div></c:if>
            </c:otherwise>
        </c:choose>
    </jsp:body>
</t:layout>
