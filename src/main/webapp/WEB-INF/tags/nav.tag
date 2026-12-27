<%@ tag pageEncoding="UTF-8" %>
<%@ attribute name="href" required="true" %>
<%@ attribute name="icon" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="on" required="true" type="java.lang.Boolean" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<li><a href="${ctx}${href}" ${on ? 'aria-current="page"' : ''}><t:icon name="${icon}"/>${label}</a></li>
