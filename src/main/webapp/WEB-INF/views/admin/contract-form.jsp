<t:layout title="${form.id == null ? 'New contract' : 'Edit contract'}" active="contracts" back="/admin/contracts" backLabel="Contracts">
    <form:form modelAttribute="form" action="${ctx}/admin/contracts" method="post" cssClass="form card pad" novalidate="novalidate">
        <t:errors/>
        <form:hidden path="id"/>
        <div class="pair"><t:field path="clientId" label="Client" type="select" items="${clients}" required="true"/><t:field path="name" label="Contract name" max="120" required="true"/></div>
        <div class="pair"><t:field path="startsOn" label="Starts" type="date" required="true"/><t:field path="endsOn" label="Ends" type="date" required="true"/></div>
        <div class="pair"><t:field path="hourlyRate" label="Rate per hour in rupees" type="number" required="true"/><t:field path="calendarId" label="Working calendar" type="select" items="${calendars}" required="true"/></div>
        <fieldset><legend>Promised times in working minutes</legend>
            <p class="muted" style="margin-bottom: 12px">Leave both fields empty if the contract doesn't cover a priority. Changes apply to new tickets.</p>
            <div class="stack"><c:forEach items="${priorities}" var="p"><div><t:priority value="${p}"/><div class="pair" style="margin-top: 6px"><t:field path="policies[${p}].responseMinutes" label="First reply" type="number" minutes="true"/><t:field path="policies[${p}].resolutionMinutes" label="Resolution" type="number" minutes="true"/></div></div></c:forEach></div></fieldset>
        <div class="form-foot"><button class="btn primary">Save contract</button><a class="btn" href="${ctx}/admin/contracts">Cancel</a></div>
    </form:form>
</t:layout>
