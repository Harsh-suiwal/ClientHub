<t:layout title="${form.id == null ? 'New user' : 'Edit user'}" active="users" back="/admin/users" backLabel="Users">
    <form:form modelAttribute="form" action="${ctx}/admin/users" method="post" cssClass="form card pad" novalidate="novalidate">
        <t:errors/>
        <form:hidden path="id"/>
        <div class="pair"><t:field path="fullName" label="Full name" max="120" required="true"/><t:field path="email" label="Email" type="email" max="190" required="true" autocomplete="off"/></div>
        <div class="pair"><t:field path="role" label="Role" type="select" items="${roles}" required="true" roleSwitch="true"/>
            <t:field path="password" label="Password" type="password" autocomplete="new-password" required="${form.id == null}" hint="${form.id == null ? 'At least 8 characters.' : 'Leave empty to keep the old password.'}"/></div>
        <div data-for-role="CLIENT"><t:field path="clientId" label="Client company" type="select" items="${clients}" hint="Needed for client users only."/></div>
        <fieldset data-for-role="ENGINEER"><legend>Skill levels of this engineer</legend>
            <div class="pair"><c:forEach items="${skills}" var="s">
                <c:set var="level" value="0"/><c:forEach items="${form.skillLevels}" var="have"><c:if test="${have.key.toString() == s.value()}"><c:set var="level" value="${have.value}"/></c:if></c:forEach>
                <div class="field"><label for="skill-${s.value()}"><c:out value="${s.label()}"/></label><select id="skill-${s.value()}" name="skillLevels[${s.value()}]"><option value="0">Not a skill</option><c:forEach begin="1" end="5" var="n"><option value="${n}" ${level == n ? 'selected' : ''}>Level ${n}${n == 5 ? ', expert' : n == 1 ? ', beginner' : ''}</option></c:forEach></select></div>
            </c:forEach></div></fieldset>
        <t:field path="active" label="This person can log in" type="checkbox"/>
        <div class="form-foot"><button class="btn primary">Save user</button><a class="btn" href="${ctx}/admin/users">Cancel</a></div>
    </form:form>
</t:layout>
