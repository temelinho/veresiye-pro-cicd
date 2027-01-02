<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="tr_TR"/>
<c:set var="cust" value="${account.customer}"/>
<c:set var="pageTitle" value="Satış Fişi"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/customers/detail?id=${cust.id}">← <c:out value="${cust.fullName}"/></a></p>

<section class="panel narrow">
    <h1>Satış Fişi</h1>
    <p class="muted"><span id="sale-date">${sale.createdAtText}</span> · Satan: <span id="sold-by"><c:out value="${sale.soldBy}"/></span>
        <c:if test="${sale.cancelled}"><span id="sale-cancelled" class="status full">İptal edildi</span></c:if></p>
    <table id="item-table">
        <thead>
        <tr><th>Ürün</th><th class="num">Adet</th><th class="num">Fiyat</th><th class="num">Tutar</th></tr>
        </thead>
        <tbody>
        <c:forEach var="i" items="${sale.items}">
            <tr class="item-row">
                <td class="product-name"><c:out value="${i.productName}"/></td>
                <td class="num quantity">${i.quantity}</td>
                <td class="num price"><fmt:formatNumber value="${i.unitPrice}" minFractionDigits="2" maxFractionDigits="2"/> ₺</td>
                <td class="num amount"><fmt:formatNumber value="${i.total}" minFractionDigits="2" maxFractionDigits="2"/> ₺</td>
            </tr>
        </c:forEach>
        </tbody>
        <tfoot>
        <tr><th colspan="3">Toplam</th><td class="num"><strong id="sale-total"><fmt:formatNumber value="${sale.total}" minFractionDigits="2" maxFractionDigits="2"/> ₺</strong></td></tr>
        </tfoot>
    </table>
</section>

<%@ include file="_footer.jspf" %>
