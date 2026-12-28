<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="tr_TR"/>
<c:set var="cust" value="${account.customer}"/>
<c:set var="pageTitle" value="Borç Hatırlatma"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/customers/detail?id=${cust.id}">← <c:out value="${cust.fullName}"/></a></p>

<section class="panel mail">
    <h1>Borç Hatırlatma</h1>
    <p class="muted">Alıcı: <span id="reminder-to"><c:out value="${cust.fullName}"/> (<c:out value="${cust.email}"/>)</span>
        · Güncel borç: <span id="reminder-balance"><fmt:formatNumber value="${account.balance}" minFractionDigits="2" maxFractionDigits="2"/> ₺</span></p>
    <c:if test="${simulated}">
        <p id="simulated-note" class="alert info">Deneme modu: mail servisi henüz bağlı değil. "Gönder" derseniz hatırlatma kaydedilir ama müşteriye mail gitmez.</p>
    </c:if>
    <form id="reminder-form" method="post" action="${ctx}/customers/reminder" novalidate>
        <input type="hidden" name="id" value="${cust.id}">

        <label for="subject">Konu *</label>
        <input id="subject" name="subject" maxlength="150" autocomplete="off"
               class="${errorField == 'subject' ? 'invalid' : ''}" value="<c:out value='${form.subject}'/>">

        <label for="body">Mail Metni *</label>
        <textarea id="body" name="body" rows="12" maxlength="2000"
                  class="${errorField == 'body' ? 'invalid' : ''}"><c:out value="${form.body}"/></textarea>
        <small class="hint">Buradaki değişiklik yalnızca bu mail içindir. <a id="edit-template" href="${ctx}/reminder-template">Kalıcı metni değiştir</a></small>

        <button id="send-reminder" type="submit">Gönder</button>
        <a id="cancel-reminder" class="button-link" href="${ctx}/customers/detail?id=${cust.id}">Vazgeç</a>
    </form>
</section>

<%@ include file="_footer.jspf" %>
