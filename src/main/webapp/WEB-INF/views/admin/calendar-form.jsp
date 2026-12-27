<t:layout title="${form.id == null ? 'New calendar' : 'Edit calendar'}" active="calendars" back="/admin/calendars" backLabel="Calendars">
    <form:form modelAttribute="form" action="${ctx}/admin/calendars" method="post" cssClass="form card pad" novalidate="novalidate">
        <t:errors/>
        <form:hidden path="id"/>
        <div class="pair"><t:field path="name" label="Name" max="120" required="true"/><t:field path="timeZone" label="Time zone" required="true" hint="For example Asia/Kolkata"/></div>
        <fieldset><legend>Opening hours</legend>
            <p class="muted" style="margin-bottom: 12px">Write 09:00-13:00, 14:00-18:00 for a day with a lunch break, or 00:00-24:00 for the whole day. Empty means closed.</p>
            <div class="pair"><c:forEach items="${days}" var="d"><t:field path="hours[${d}]" label="${ui:label(d)}" placeholder="Closed"/></c:forEach></div></fieldset>
        <t:field path="holidays" label="Holidays" type="textarea" rows="5" placeholder="2026-01-26" hint="One date per line."/>
        <div class="form-foot"><button class="btn primary">Save calendar</button><a class="btn" href="${ctx}/admin/calendars">Cancel</a></div>
    </form:form>
</t:layout>
