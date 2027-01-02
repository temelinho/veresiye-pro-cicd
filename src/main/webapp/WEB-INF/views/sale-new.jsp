<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="tr_TR"/>
<c:set var="cust" value="${account.customer}"/>
<c:set var="pageTitle" value="Veresiye Satış"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/customers/detail?id=${cust.id}">← <c:out value="${cust.fullName}"/></a></p>

<section class="panel">
    <h1>Veresiye Satış</h1>
    <p class="muted">Güncel borç: <strong id="customer-balance"><fmt:formatNumber value="${account.balance}" minFractionDigits="2" maxFractionDigits="2"/> ₺</strong><c:if test="${cust.hasCreditLimit()}">
        · Kalan limit: <strong id="remaining-limit"><fmt:formatNumber value="${account.remainingLimit}" minFractionDigits="2" maxFractionDigits="2"/> ₺</strong></c:if></p>
    <c:choose>
        <c:when test="${empty products}">
            <p id="empty-state" class="empty">Satışta ürün yok.</p>
        </c:when>
        <c:otherwise>
            <form id="sale-form" method="post" action="${ctx}/sales/new" novalidate>
                <input type="hidden" name="customerId" value="${cust.id}">
                <table id="sale-table">
                    <thead>
                    <tr><th>Ürün</th><th class="num">Fiyat</th><th class="num">Stok</th><th class="num">Adet</th></tr>
                    </thead>
                    <tbody>
                    <c:forEach var="p" items="${products}">
                        <tr class="product-row" data-product-id="${p.id}">
                            <td class="product-name"><label for="quantity_${p.id}"><c:out value="${p.name}"/></label></td>
                            <td class="num price"><fmt:formatNumber value="${p.price}" minFractionDigits="2" maxFractionDigits="2"/> ₺</td>
                            <td class="num stock">${p.stock}</td>
                            <td class="num"><input id="quantity_${p.id}" name="quantity_${p.id}" class="quantity" inputmode="numeric" maxlength="5" placeholder="0"
                                       autocomplete="off" value="<c:out value='${quantities[p.id]}'/>" ${p.stock > 0 ? '' : 'disabled'}></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
                <button id="save-sale" type="submit">Satışı Kaydet</button>
                <a id="cancel-sale" class="button-link" href="${ctx}/customers/detail?id=${cust.id}">Vazgeç</a>
            </form>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="_footer.jspf" %>
