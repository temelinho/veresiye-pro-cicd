<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="cust" value="${account.customer}"/>
<c:set var="pageTitle" value="Müşteriyi Düzenle"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/customers/detail?id=${cust.id}">← <c:out value="${cust.fullName}"/></a></p>

<section class="panel narrow">
    <h1>Müşteriyi Düzenle</h1>
    <form id="edit-form" method="post" action="${ctx}/customers/edit" novalidate>
        <input type="hidden" name="id" value="${cust.id}">

        <label for="fullName">Ad Soyad *</label>
        <input id="fullName" name="fullName" maxlength="100" autocomplete="off"
               class="${errorField == 'fullName' ? 'invalid' : ''}" value="<c:out value='${form.fullName}'/>">

        <label for="phone">Telefon</label>
        <input id="phone" name="phone" placeholder="05XX XXX XX XX" autocomplete="off"
               class="${errorField == 'phone' || errorField == 'DUPLICATE_PHONE' ? 'invalid' : ''}"
               value="<c:out value='${form.phone}'/>">

        <label for="email">E-posta</label>
        <input id="email" name="email" type="email" maxlength="254" placeholder="ad@ornek.com" autocomplete="off"
               class="${errorField == 'email' ? 'invalid' : ''}" value="<c:out value='${form.email}'/>">

        <label for="creditLimit">Veresiye Limiti (₺)</label>
        <input id="creditLimit" name="creditLimit" placeholder="Boş / 0 = limitsiz" inputmode="decimal"
               class="${errorField == 'creditLimit' ? 'invalid' : ''}" value="<c:out value='${form.creditLimit}'/>">
        <small class="hint">Limit mevcut borcun altına inerse, borç azalana kadar yeni veresiye yazılamaz.</small>

        <button id="save-edit" type="submit">Kaydet</button>
        <a id="cancel-edit" class="button-link" href="${ctx}/customers/detail?id=${cust.id}">Vazgeç</a>
    </form>
</section>

<%@ include file="_footer.jspf" %>
