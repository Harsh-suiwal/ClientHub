<t:layout title="Categories" active="categories" subtitle="Clients choose one of these when they open a ticket">
    <div class="split">
        <div class="card"><c:choose>
            <c:when test="${empty page.items()}"><t:empty title="No categories yet" text="Clients need at least one."/></c:when>
            <c:otherwise>
                <ul class="steps"><c:forEach items="${page.items()}" var="k"><li><div>
                    <form class="inline" style="flex-wrap: wrap" method="post" action="${ctx}/admin/categories"><t:csrf/><input type="hidden" name="id" value="${k.id()}"><label class="sr" for="cat-${k.id()}">Name</label><input id="cat-${k.id()}" name="name" maxlength="80" required value="<c:out value='${k.name()}'/>" style="flex-basis: 190px">
                        <label class="sr" for="cat-skill-${k.id()}">Needed skill</label><select id="cat-skill-${k.id()}" name="skillId" style="flex-basis: 150px"><option value="">No skill needed</option><c:forEach items="${skills}" var="s"><option value="${s.value()}" ${s.value() == k.skillId() ? 'selected' : ''}><c:out value="${s.label()}"/></option></c:forEach></select><button class="btn">Save</button></form>
                    <small class="muted">${k.tickets()} ${k.tickets() == 1 ? 'ticket' : 'tickets'}</small></div>
                    <c:if test="${k.tickets() == 0}"><form method="post" action="${ctx}/admin/categories/${k.id()}/delete"><t:csrf/><button class="icon-btn" aria-label="Delete <c:out value='${k.name()}'/>" data-confirm="Delete this category?"><t:icon name="trash-2"/><span class="sr">Delete</span></button></form></c:if></li></c:forEach></ul>
                <t:pager page="${page}"/>
            </c:otherwise></c:choose></div>
        <aside class="card pad"><h2 style="margin-bottom: 14px">New category</h2><form class="form" method="post" action="${ctx}/admin/categories"><t:csrf/><div class="field"><label for="name">Name</label><input id="name" name="name" maxlength="80" required></div><div class="field"><label for="skillId">Needed skill</label><select id="skillId" name="skillId"><option value="">No skill needed</option><c:forEach items="${skills}" var="s"><option value="${s.value()}"><c:out value="${s.label()}"/></option></c:forEach></select></div><button class="btn primary"><t:icon name="plus"/>Add category</button></form></aside>
    </div>
</t:layout>
