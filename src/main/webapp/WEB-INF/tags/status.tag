<%@ tag pageEncoding="UTF-8" %>
<%-- An icon, a word and a colour, so the meaning never depends on the colour alone. --%>
<%@ attribute name="value" required="true" type="java.lang.Enum" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="ui" uri="/ui" %>
<span class="chip is-${value}"><t:icon name="${value}"/>${ui:label(value)}</span>
