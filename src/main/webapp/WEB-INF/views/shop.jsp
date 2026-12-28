<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Dükkân Bilgileri"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/">← Müşteri listesi</a></p>

<section class="panel narrow">
    <h1>Dükkân Bilgileri</h1>
    <form id="shop-form" method="post" action="${ctx}/shop" novalidate>
        <label for="shopName">Dükkân Adı *</label>
        <input id="shopName" name="shopName" maxlength="100" autocomplete="off"
               class="${errorField == 'shopName' ? 'invalid' : ''}" value="<c:out value='${form.shopName}'/>">

        <label for="ownerName">Dükkân Sahibi *</label>
        <input id="ownerName" name="ownerName" maxlength="100" autocomplete="off"
               class="${errorField == 'ownerName' ? 'invalid' : ''}" value="<c:out value='${form.ownerName}'/>">

        <label for="phone">Telefon</label>
        <input id="phone" name="phone" type="tel" placeholder="05XX XXX XX XX" autocomplete="off"
               class="${errorField == 'phone' ? 'invalid' : ''}" value="<c:out value='${form.phone}'/>">

        <label for="email">E-posta</label>
        <input id="email" name="email" type="email" maxlength="254" placeholder="ad@ornek.com" autocomplete="off"
               class="${errorField == 'email' ? 'invalid' : ''}" value="<c:out value='${form.email}'/>">

        <button id="save-shop" type="submit">Kaydet</button>
    </form>
    <p class="panel-foot"><a id="template-link" href="${ctx}/reminder-template">Borç hatırlatma mailinin metnini düzenle</a></p>
</section>

<%@ include file="_footer.jspf" %>
