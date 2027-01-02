<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="tr_TR"/>
<c:set var="cust" value="${account.customer}"/>
<c:set var="pageTitle" value="Ödeme Sözü"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/customers/detail?id=${cust.id}">← <c:out value="${cust.fullName}"/></a></p>

<section class="panel narrow">
    <h1>Ödeme Sözü</h1>
    <p class="muted">Güncel borç: <strong id="customer-balance"><fmt:formatNumber value="${account.balance}" minFractionDigits="2" maxFractionDigits="2"/> ₺</strong></p>
    <form id="promise-form" method="post" action="${ctx}/promises/new" novalidate>
        <input type="hidden" name="customerId" value="${cust.id}">

        <label for="dueDate">Ödeme Günü *</label>
        <input id="dueDate" name="dueDate" type="date" class="${errorField == 'dueDate' ? 'invalid' : ''}"
               value="<c:out value='${form.dueDate}'/>">

        <label for="amount">Tutar (₺) *</label>
        <input id="amount" name="amount" inputmode="decimal" placeholder="Örn: 1.250,50" autocomplete="off"
               class="${errorField == 'amount' || errorField == 'PROMISE_EXCEEDS_DEBT' ? 'invalid' : ''}"
               value="<c:out value='${form.amount}'/>">
        <small class="hint">Söz borcu azaltmaz. Ödeme gelince tahsilat girin.</small>

        <button id="save-promise" type="submit">Kaydet</button>
        <a id="cancel-promise" class="button-link" href="${ctx}/customers/detail?id=${cust.id}">Vazgeç</a>
    </form>
</section>

<%@ include file="_footer.jspf" %>
