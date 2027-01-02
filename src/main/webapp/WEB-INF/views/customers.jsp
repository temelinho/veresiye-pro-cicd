<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setLocale value="tr_TR"/>
<c:set var="pageTitle" value="Müşteriler"/>
<%@ include file="_header.jspf" %>

<section id="summary" class="cards">
    <div class="card">
        <span class="label">Toplam Alacak</span>
        <strong id="total-receivable"><fmt:formatNumber value="${summary.totalReceivable}" minFractionDigits="2" maxFractionDigits="2"/> ₺</strong>
    </div>
    <div class="card">
        <span class="label">Borçlu Müşteri</span>
        <strong id="debtor-count">${summary.debtorCount}</strong>
    </div>
    <div class="card">
        <span class="label">Toplam Müşteri</span>
        <strong id="customer-count">${summary.customerCount}</strong>
    </div>
</section>

<c:set var="canEdit" value="${currentUser.can('CUSTOMER_EDIT')}"/>
<div class="${canEdit ? 'grid' : ''}">
    <c:if test="${canEdit}">
    <section class="panel">
        <h2>Yeni Müşteri</h2>
        <form id="customer-form" method="post" action="${ctx}/customers" novalidate>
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

            <button id="save-customer" type="submit">Müşteri Ekle</button>
        </form>
    </section>
    </c:if>

    <section class="panel wide">
        <h2>Müşteri Listesi</h2>
        <form id="search-form" class="search" method="get" action="${ctx}/customers">
            <input id="search" name="q" placeholder="Ad veya telefon ile ara" value="<c:out value='${q}'/>">
            <button id="search-button" type="submit">Ara</button>
            <c:if test="${not empty q}"><a id="clear-search" href="${ctx}/customers">Temizle</a></c:if>
        </form>

        <c:choose>
            <c:when test="${empty accounts}">
                <p id="empty-state" class="empty">Kayıtlı müşteri bulunamadı.</p>
            </c:when>
            <c:otherwise>
                <table id="customer-table">
                    <thead>
                    <tr><th>Müşteri</th><th>Telefon</th><th class="num">Limit</th><th class="num">Bakiye</th><th><span class="sr-only">İşlem</span></th></tr>
                    </thead>
                    <tbody>
                    <c:forEach var="a" items="${accounts}">
                        <tr class="customer-row ${a.debtor ? 'debtor' : ''}" data-customer-id="${a.customer.id}">
                            <c:set var="limited" value="${a.customer.hasCreditLimit()}"/>
                            <c:set var="limitFull" value="${limited && a.balance >= a.customer.creditLimit}"/>
                            <td class="customer">
                                <div class="customer-cell">
                                    <span class="avatar" aria-hidden="true"><c:out value="${fn:substring(a.customer.fullName, 0, 1)}"/></span>
                                    <div>
                                        <a class="customer-link" href="${ctx}/customers/detail?id=${a.customer.id}"><c:out value="${a.customer.fullName}"/></a>
                                        <c:choose>
                                            <c:when test="${limitFull}"><span class="status full">Limit doldu</span></c:when>
                                            <c:when test="${a.debtor}"><span class="status owes">Borçlu</span></c:when>
                                            <c:otherwise><span class="status none">Borcu yok</span></c:otherwise>
                                        </c:choose>
                                    </div>
                                </div>
                            </td>
                            <td class="phone"><c:out value="${a.customer.phone}" default="-"/></td>
                            <td class="num limit">
                                <c:choose>
                                    <c:when test="${limited}">
                                        <c:set var="used" value="${a.balance * 100 / a.customer.creditLimit}"/>
                                        <fmt:formatNumber var="usedText" value="${used}" maxFractionDigits="0" groupingUsed="false"/>
                                        <span class="limit-amount"><fmt:formatNumber value="${a.customer.creditLimit}" minFractionDigits="2" maxFractionDigits="2"/> ₺</span>
                                        <span class="usage ${limitFull ? 'full' : ''}" aria-hidden="true"><span style="width: ${used > 100 ? 100 : usedText}%"></span></span>
                                        <small>${used > 100 ? 'Limit aşıldı' : '%'.concat(usedText).concat(' dolu')}</small>
                                    </c:when>
                                    <c:otherwise>Limitsiz</c:otherwise>
                                </c:choose>
                            </td>
                            <td class="num balance"><fmt:formatNumber value="${a.balance}" minFractionDigits="2" maxFractionDigits="2"/> ₺</td>
                            <td class="open"><a class="open-account" href="${ctx}/customers/detail?id=${a.customer.id}">Hesabı aç<span class="sr-only">: <c:out value="${a.customer.fullName}"/></span></a></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="_footer.jspf" %>
