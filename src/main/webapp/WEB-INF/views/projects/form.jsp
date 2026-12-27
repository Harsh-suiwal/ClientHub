<t:layout title="${form.id == null ? 'New project' : 'Edit project'}" active="projects" back="${form.id == null ? '/projects' : '/projects/'.concat(form.id)}" backLabel="${form.id == null ? 'Projects' : 'Back to the project'}">
    <form:form modelAttribute="form" action="${ctx}/projects" method="post" cssClass="form card pad" novalidate="novalidate">
        <t:errors/>
        <form:hidden path="id"/>
        <t:field path="name" label="Project name" max="120" required="true"/>
        <t:field path="contractId" label="Contract" type="select" items="${contracts}" required="true" hint="The client and the hourly rate come from the contract."/>
        <div class="pair">
            <t:field path="managerId" label="Responsible manager" type="select" items="${managers}" required="true"/>
            <t:field path="status" label="Status" type="select" items="${statuses}" required="true" hint="Engineers can log time while it is active."/>
        </div>
        <div class="pair">
            <t:field path="startsOn" label="Start" type="date" required="true"/>
            <t:field path="endsOn" label="End" type="date" required="true"/>
        </div>
        <div class="form-foot"><button class="btn primary">Save project</button><a class="btn" href="${ctx}/projects">Cancel</a></div>
    </form:form>
</t:layout>
