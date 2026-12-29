<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Giriş"/>
<%@ include file="_header.jspf" %>

<section class="panel login">
    <h1>Giriş</h1>
    <p class="muted">Müşterilerinizin veresiye hesaplarını görmek için giriş yapın.</p>
    <form id="login-form" method="post" action="${ctx}/login">
        <label for="username">Kullanıcı Adı</label>
        <input id="username" name="username" autocomplete="username" required
               value="<c:out value='${form.username}'/>">

        <label for="password">Parola</label>
        <input id="password" name="password" type="password" autocomplete="current-password" required>

        <button id="login-button" type="submit">Giriş Yap</button>
    </form>
</section>

<%@ include file="_footer.jspf" %>
