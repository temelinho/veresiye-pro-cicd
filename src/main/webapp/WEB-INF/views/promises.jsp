<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="tr_TR"/>
<c:set var="pageTitle" value="Ödeme Sözleri"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/">← Müşteri listesi</a></p>

<section class="panel">
    <h1>Açık Ödeme Sözleri</h1>
    <c:choose>
        <c:when test="${empty promises}">
            <p id="empty-state" class="empty">Açık ödeme sözü yok.</p>
        </c:when>
        <c:otherwise>
            <table id="promise-table">
                <thead>
                <tr><th>Ödeme Günü</th><th>Müşteri</th><th class="num">Tutar</th><th><span class="sr-only">İşlem</span></th></tr>
                </thead>
                <tbody>
                <c:forEach var="p" items="${promises}">
                    <tr class="promise-row ${p.overdue ? 'overdue' : ''}" data-promise-id="${p.id}">
                        <td class="due-date">${p.dueDateText} <c:if test="${p.overdue}"><span class="status full">Günü geçti</span></c:if></td>
                        <td class="customer"><a href="${ctx}/customers/detail?id=${p.customerId}"><c:out value="${p.customerName}"/></a></td>
                        <td class="num amount"><fmt:formatNumber value="${p.amount}" minFractionDigits="2" maxFractionDigits="2"/> ₺</td>
                        <td class="actions">
                            <c:if test="${currentUser.can('ENTRY_ADD')}">
                            <form class="close-promise" method="post" action="${ctx}/promises">
                                <input type="hidden" name="id" value="${p.id}">
                                <button class="link-button keep-promise" type="submit" name="status" value="KEPT">Tutuldu</button>
                                <button class="link-button cancel-promise" type="submit" name="status" value="CANCELLED">İptal</button>
                            </form>
                            </c:if>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="_footer.jspf" %>
