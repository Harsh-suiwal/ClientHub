<t:layout title="New ticket" active="tickets" back="/tickets" backLabel="Tickets" subtitle="Tell us what is wrong. The right engineer gets it.">
    <form:form modelAttribute="form" action="${ctx}/tickets" method="post" cssClass="form card pad" novalidate="novalidate">
        <t:errors/>
        <t:field path="title" label="What is the problem?" placeholder="Checkout page shows a blank screen" max="160" required="true"/>
        <t:field path="description" label="What happened?" type="textarea" rows="7" max="4000" required="true" hint="Say when it started, who is affected and what you already tried."/>
        <t:field path="categoryId" label="Category" type="select" items="${categories}" required="true"/>
        <spring:bind path="priority">
            <fieldset class="${status.error ? 'has-error' : ''}" aria-describedby="priority-help">
                <legend>How urgent is it?<span class="req" title="Required">*</span></legend>
                <div class="choices">
                    <c:forEach items="${priorities}" var="p">
                        <c:set var="promise" value="${promises[p]}"/>
                        <label class="choice ${promise == null ? 'off' : ''}">
                            <input type="radio" name="priority" value="${p}" ${form.priority == p ? 'checked' : ''} ${promise == null ? 'disabled' : ''}>
                            <t:priority value="${p}"/>
                            <c:choose>
                                <c:when test="${promise == null}"><span class="muted">Not in your contract</span></c:when>
                                <c:otherwise><span>First reply in <b>${ui:duration(promise.responseMinutes)}</b><br>Fixed in <b>${ui:duration(promise.resolutionMinutes)}</b></span></c:otherwise>
                            </c:choose>
                        </label>
                    </c:forEach>
                </div>
                <div id="priority-help" class="help" style="margin-top: 8px">
                    <c:forEach items="${status.errorMessages}" var="message"><span class="error"><t:icon name="triangle-alert"/><c:out value="${message}"/></span></c:forEach>
                    <span>Times are working hours from your contract. Nights and holidays don't count unless you have 24-hour cover.</span>
                </div>
            </fieldset>
        </spring:bind>
        <div class="form-foot"><button class="btn primary">Send ticket</button><a class="btn" href="${ctx}/tickets">Cancel</a></div>
    </form:form>
</t:layout>
