<%@ tag pageEncoding="UTF-8" %>
<%@ attribute name="value" required="true" type="java.lang.Enum" %>
<%@ taglib prefix="ui" uri="/ui" %>
<span class="priority p-${value}"><span class="bars" aria-hidden="true"><i></i><i></i><i></i><i></i></span>${ui:label(value)}</span>
