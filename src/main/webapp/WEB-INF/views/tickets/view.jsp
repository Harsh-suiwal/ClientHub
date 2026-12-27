<c:set var="can" value="${t.actions()}"/>
<t:layout title="${t.title()}" active="tickets" back="/tickets" backLabel="Tickets">
    <jsp:attribute name="actions">
        <c:if test="${can.claim()}">
            <form method="post" action="${ctx}/tickets/${t.id()}/claim"><t:csrf/><button class="btn primary"><t:icon name="hand"/>Claim ticket</button></form>
        </c:if>
        <c:forEach items="${can.moves()}" var="to">
            <form method="post" action="${ctx}/tickets/${t.id()}/status"><t:csrf/><input type="hidden" name="to" value="${to}">
                <c:choose>
                    <c:when test="${to == 'WAITING_CLIENT'}"><button class="btn"><t:icon name="WAITING_CLIENT"/>Wait for client</button></c:when>
                    <c:when test="${to == 'RESOLVED'}"><button class="btn primary"><t:icon name="check"/>Mark as resolved</button></c:when>
                    <c:when test="${to == 'CLOSED'}"><button class="btn primary" data-confirm="Close this ticket? A closed ticket can't be opened again."><t:icon name="check"/>Close ticket</button></c:when>
                    <c:when test="${t.status() == 'RESOLVED'}"><button class="btn"><t:icon name="REJECTED"/>Reopen</button></c:when>
                    <c:otherwise><button class="btn primary"><t:icon name="arrow-right"/>Continue work</button></c:otherwise>
                </c:choose>
            </form>
        </c:forEach>
    </jsp:attribute>
    <jsp:body>
        <div class="meta"><span class="mono muted">#${t.id()}</span><t:status value="${t.status()}"/><t:priority value="${t.priority()}"/><span class="muted"><c:out value="${t.clientName()}"/></span></div>
        <div class="split">
            <div class="stack">
                <div class="talk">
                    <article class="msg">
                        <span class="avatar" aria-hidden="true"><c:out value="${ui:initials(t.requesterName())}"/></span>
                        <div class="bubble"><header><strong><c:out value="${t.requesterName()}"/></strong><span class="muted">opened this on ${ui:time(t.createdAt())}</span></header><p class="text"><c:out value="${t.description()}"/></p></div>
                    </article>
                    <c:forEach items="${t.comments()}" var="m">
                        <article class="msg ${m.internal() ? 'internal' : m.role() == 'CLIENT' ? '' : 'staff'}">
                            <span class="avatar" aria-hidden="true"><c:out value="${ui:initials(m.author())}"/></span>
                            <div class="bubble"><header><strong><c:out value="${m.author()}"/></strong><span class="muted">${ui:label(m.role())}, ${ui:time(m.createdAt())}</span><c:if test="${m.internal()}"><span class="tag"><t:icon name="lock"/>Internal note</span></c:if></header><p class="text"><c:out value="${m.body()}"/></p></div>
                        </article>
                    </c:forEach>
                </div>
                <c:choose>
                    <c:when test="${can.comment()}">
                        <form:form modelAttribute="comment" action="${ctx}/tickets/${t.id()}/comments" method="post" cssClass="card reply" novalidate="novalidate">
                            <t:field path="body" label="${can.internal() ? 'Reply or internal note' : 'Your reply'}" type="textarea" rows="4" max="4000" hint="${t.status() == 'WAITING_CLIENT' and !can.internal() ? 'Your reply starts the clock again.' : ''}"/>
                            <div class="foot">
                                <c:choose>
                                    <c:when test="${can.internal()}"><t:field path="internal" label="Internal note, hidden from the client" type="checkbox"/></c:when>
                                    <c:otherwise><span></span></c:otherwise>
                                </c:choose>
                                <button class="btn primary"><t:icon name="message-square"/>Send</button>
                            </div>
                        </form:form>
                    </c:when>
                    <c:when test="${t.status() == 'CLOSED'}"><p class="notice info"><t:icon name="lock"/>This ticket is closed. Open a new one if the problem comes back.</p></c:when>
                    <c:when test="${can.claim()}"><p class="notice info"><t:icon name="hand"/>Claim this ticket to reply and to log time.</p></c:when>
                </c:choose>
            </div>
            <aside class="stack">
                <section class="card pad" aria-label="Deadlines">
                    <t:sla name="First reply" value="${t.response()}"/>
                    <t:sla name="Resolution" value="${t.resolution()}"/>
                </section>
                <c:if test="${can.assign()}">
                    <section class="card pad stack" style="gap: 12px">
                        <h2>${t.assigneeName() == null ? 'Assign an engineer' : 'Move to another engineer'}</h2>
                        <form method="post" action="${ctx}/tickets/${t.id()}/assign">
                            <t:csrf/><label class="sr" for="engineerId">Engineer</label>
                            <div class="inline"><select id="engineerId" name="engineerId" required><option value="">Choose...</option>
                                <c:forEach items="${engineers}" var="e"><option value="${e.id()}"><c:out value="${e.name()}"/> (${e.workload()} active)</option></c:forEach></select>
                                <button class="btn">Assign</button></div>
                        </form>
                        <c:if test="${t.status() == 'OPEN'}">
                            <form method="post" action="${ctx}/tickets/${t.id()}/auto-assign"><t:csrf/><button class="btn primary block"><t:icon name="wand-sparkles"/>Auto-assign</button></form>
                            <small class="muted">Picks the engineer with the right skill and the least work.</small>
                        </c:if>
                    </section>
                </c:if>
                <section class="card pad stack" style="gap: 14px">
                    <h2>Details</h2>
                    <dl class="facts">
                        <div><dt>Engineer</dt><dd><c:out value="${t.assigneeName() == null ? 'Nobody yet' : t.assigneeName()}"/></dd></div>
                        <div><dt>Category</dt><dd><c:out value="${t.categoryName()}"/></dd></div>
                        <div><dt>Contract</dt><dd><c:out value="${t.contractName()}"/></dd></div>
                        <div><dt>Opened</dt><dd>${ui:time(t.createdAt())}</dd></div>
                    </dl>
                    <c:if test="${me.engineer and t.status() != 'CLOSED' and can.comment()}"><a class="btn block" href="${ctx}/timesheets?target=T${t.id()}"><t:icon name="clock"/>Log time</a></c:if>
                </section>
                <section class="card pad stack" style="gap: 14px">
                    <h2>History</h2>
                    <ol class="history" style="padding: 0; list-style: none">
                        <c:forEach items="${t.events()}" var="e"><li><c:out value="${e.detail()}"/><br><span class="muted"><c:out value="${e.actor()}"/>, ${ui:shortTime(e.createdAt())}</span></li></c:forEach>
                    </ol>
                </section>
            </aside>
        </div>
    </jsp:body>
</t:layout>
