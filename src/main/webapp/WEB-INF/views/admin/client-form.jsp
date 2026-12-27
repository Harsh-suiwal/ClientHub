<t:layout title="${form.id == null ? 'New client' : 'Edit client'}" active="clients" back="/admin/clients" backLabel="Clients">
    <form:form modelAttribute="form" action="${ctx}/admin/clients" method="post" cssClass="form card pad" novalidate="novalidate">
        <t:errors/>
        <form:hidden path="id"/>
        <div class="pair"><t:field path="name" label="Company name" max="120" required="true"/><t:field path="code" label="Short code" max="20" required="true" hint="For example SAFFRON"/></div>
        <t:field path="billingEmail" label="Billing email" type="email" max="190" required="true" hint="Invoice messages go to this address."/>
        <t:field path="active" label="Active client" type="checkbox" hint="Users of a client that is not active can't log in."/>
        <div class="form-foot"><button class="btn primary">Save client</button><a class="btn" href="${ctx}/admin/clients">Cancel</a></div>
    </form:form>
</t:layout>
