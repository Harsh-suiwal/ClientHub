<t:layout title="Skills" active="skills" subtitle="Automatic assignment matches the skill of an engineer with the category of a ticket">
    <div class="split">
        <div class="card"><c:choose>
            <c:when test="${empty page.items()}"><t:empty title="No skills yet"/></c:when>
            <c:otherwise>
                <ul class="steps"><c:forEach items="${page.items()}" var="s"><li><div>
                    <form class="inline" method="post" action="${ctx}/admin/skills"><t:csrf/><input type="hidden" name="id" value="${s.id()}"><label class="sr" for="skill-${s.id()}">Name</label><input id="skill-${s.id()}" name="name" maxlength="80" required value="<c:out value='${s.name()}'/>"><button class="btn">Rename</button></form>
                    <small class="muted">${s.engineers()} ${s.engineers() == 1 ? 'engineer' : 'engineers'}, ${s.categories()} ${s.categories() == 1 ? 'category' : 'categories'}</small></div>
                    <c:if test="${s.engineers() + s.categories() == 0}"><form method="post" action="${ctx}/admin/skills/${s.id()}/delete"><t:csrf/><button class="icon-btn" aria-label="Delete <c:out value='${s.name()}'/>" data-confirm="Delete this skill?"><t:icon name="trash-2"/><span class="sr">Delete</span></button></form></c:if></li></c:forEach></ul>
                <t:pager page="${page}"/>
            </c:otherwise></c:choose></div>
        <aside class="card pad"><h2 style="margin-bottom: 14px">New skill</h2><form class="form" method="post" action="${ctx}/admin/skills"><t:csrf/><div class="field"><label for="name">Name</label><input id="name" name="name" maxlength="80" required placeholder="Networking"></div><button class="btn primary"><t:icon name="plus"/>Add skill</button></form></aside>
    </div>
</t:layout>
