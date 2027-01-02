<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setLocale value="tr_TR"/>
<c:set var="cust" value="${account.customer}"/>
<c:set var="pageTitle" value="${cust.fullName}"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/">← Müşteri listesi</a></p>

<section class="panel account ${account.debtor ? 'owing' : ''}">
    <c:set var="limitFull" value="${cust.hasCreditLimit() && account.balance >= cust.creditLimit}"/>
    <div class="account-head">
        <span class="avatar" aria-hidden="true"><c:out value="${fn:substring(cust.fullName, 0, 1)}"/></span>
        <div class="account-title">
            <h1 id="customer-name"><c:out value="${cust.fullName}"/></h1>
            <c:choose>
                <c:when test="${limitFull}"><span class="status full">Limit doldu</span></c:when>
                <c:when test="${account.debtor}"><span class="status owes">Borçlu</span></c:when>
                <c:otherwise><span class="status none">Borcu yok</span></c:otherwise>
            </c:choose>
        </div>
    </div>
    <p class="muted">Telefon: <span id="customer-phone"><c:out value="${cust.phone}" default="-"/></span>
        · E-posta: <span id="customer-email"><c:out value="${cust.email}" default="-"/></span>
        <c:if test="${currentUser.can('CUSTOMER_EDIT')}">· <a id="edit-customer" href="${ctx}/customers/edit?id=${cust.id}">Düzenle</a></c:if></p>
    <c:set var="canRemind" value="${account.debtor && currentUser.can('REMINDER_SEND')}"/>
    <c:if test="${canRemind || not empty lastReminder}">
        <p class="reminder-bar">
            <c:if test="${canRemind}"><a id="remind-customer" class="open-account" href="${ctx}/customers/reminder?id=${cust.id}">Borç hatırlat</a></c:if>
            <c:if test="${not empty lastReminder}"><span id="last-reminder" class="badge">Son hatırlatma: ${lastReminder.sentAtText}${lastReminder.simulated ? ' (deneme, mail gitmedi)' : ''}</span></c:if>
        </p>
    </c:if>
    <c:choose>
        <c:when test="${not empty openPromise}">
            <p><span id="open-promise" class="badge">Ödeme sözü: ${openPromise.dueDateText}, <fmt:formatNumber value="${openPromise.amount}" minFractionDigits="2" maxFractionDigits="2"/> ₺${openPromise.overdue ? ' (günü geçti)' : ''}</span></p>
        </c:when>
        <c:when test="${account.debtor && currentUser.can('ENTRY_ADD')}">
            <p><a id="new-promise" href="${ctx}/promises/new?customerId=${cust.id}">Ödeme sözü al</a></p>
        </c:when>
    </c:choose>
    <div class="cards">
        <div class="card">
            <span class="label">Güncel Bakiye</span>
            <strong id="customer-balance" class="${account.debtor ? 'debt' : 'clear'}"><fmt:formatNumber value="${account.balance}" minFractionDigits="2" maxFractionDigits="2"/> ₺</strong>
        </div>
        <div class="card">
            <span class="label">Veresiye Limiti</span>
            <strong id="credit-limit">
                <c:choose>
                    <c:when test="${cust.hasCreditLimit()}"><fmt:formatNumber value="${cust.creditLimit}" minFractionDigits="2" maxFractionDigits="2"/> ₺</c:when>
                    <c:otherwise>Limitsiz</c:otherwise>
                </c:choose>
            </strong>
        </div>
        <div class="card">
            <span class="label">Kalan Limit</span>
            <strong id="remaining-limit">
                <c:choose>
                    <c:when test="${cust.hasCreditLimit()}"><fmt:formatNumber value="${account.remainingLimit}" minFractionDigits="2" maxFractionDigits="2"/> ₺</c:when>
                    <c:otherwise>-</c:otherwise>
                </c:choose>
            </strong>
        </div>
    </div>
</section>

<div class="grid">
    <section class="panel">
        <c:if test="${currentUser.can('ENTRY_ADD')}"><p><a id="new-sale" class="open-account" href="${ctx}/sales/new?customerId=${cust.id}">Ürün seçerek satış yap</a></p></c:if>
        <h2>Yeni Hareket</h2>
        <form id="entry-form" method="post" action="${ctx}/customers/entries" novalidate>
            <input type="hidden" name="customerId" value="${cust.id}">

            <label for="entryType">Hareket Türü</label>
            <select id="entryType" name="type">
                <option value="DEBT" ${form.type == 'PAYMENT' ? '' : 'selected'}>Veresiye yaz (borç)</option>
                <option value="PAYMENT" ${form.type == 'PAYMENT' ? 'selected' : ''}>Tahsilat al (ödeme)</option>
            </select>

            <label for="amount">Tutar (₺)</label>
            <input id="amount" name="amount" inputmode="decimal" placeholder="Örn: 1.250,50" autocomplete="off"
                   value="<c:out value='${form.amount}'/>">

            <label for="description">Açıklama</label>
            <input id="description" name="description" maxlength="200" placeholder="Örn: 2 ekmek, 1 süt"
                   autocomplete="off" value="<c:out value='${form.description}'/>">

            <button id="save-entry" type="submit">Kaydet</button>
        </form>

        <c:if test="${currentUser.can('CUSTOMER_DELETE')}">
        <form id="delete-form" class="danger-zone" method="post" action="${ctx}/customers/delete"
              data-confirm="<c:out value='${cust.fullName}'/> ve tüm hesap geçmişi kalıcı olarak silinecek. Emin misiniz?">
            <input type="hidden" name="id" value="${cust.id}">
            <button id="delete-customer" class="danger" type="submit">Müşteriyi Sil</button>
            <small>Yalnızca bakiyesi sıfır olan müşteri silinebilir.</small>
        </form>
        </c:if>
    </section>

    <section class="panel wide">
        <h2>Hesap Hareketleri</h2>
        <c:choose>
            <c:when test="${empty entries}">
                <p id="no-entries" class="empty">Henüz hareket yok.</p>
            </c:when>
            <c:otherwise>
                <table id="entry-table">
                    <thead>
                    <tr><th>Tarih</th><th>Tür</th><th>Açıklama</th><th class="num">Tutar</th><th><span class="sr-only">İşlem</span></th></tr>
                    </thead>
                    <tbody>
                    <c:forEach var="e" items="${entries}">
                        <tr class="entry-row ${e.type == 'DEBT' ? 'debt' : 'payment'} ${e.cancelled ? 'cancelled' : ''}"
                            data-entry-id="${e.id}" data-entry-type="${e.type}">
                            <td class="date">${e.createdAtText}</td>
                            <td class="type"><span class="entry-type">${e.type.label}</span></td>
                            <td class="description"><c:choose>
                                <c:when test="${not empty saleIds[e.id]}"><a class="sale-link" href="${ctx}/sales/detail?id=${saleIds[e.id]}"><c:out value="${e.description}"/></a></c:when>
                                <c:otherwise><c:out value="${e.description}" default="-"/></c:otherwise>
                            </c:choose></td>
                            <td class="num amount">${e.type == 'DEBT' ? '+' : '-'}<fmt:formatNumber value="${e.amount}" minFractionDigits="2" maxFractionDigits="2"/> ₺</td>
                            <td class="actions">
                                <c:choose>
                                    <c:when test="${e.cancelled}"><span class="badge">İptal edildi</span></c:when>
                                    <c:when test="${currentUser.can('ENTRY_CANCEL')}">
                                        <form class="cancel-form" method="post" action="${ctx}/customers/entries/cancel"
                                              data-confirm="Bu hareket iptal edilecek ve bakiyeye katılmayacak. Emin misiniz?">
                                            <input type="hidden" name="customerId" value="${cust.id}">
                                            <input type="hidden" name="entryId" value="${e.id}">
                                            <button class="link-button cancel-entry" type="submit">İptal et</button>
                                        </form>
                                    </c:when>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="_footer.jspf" %>
