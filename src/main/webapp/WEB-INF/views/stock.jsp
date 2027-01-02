<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="tr_TR"/>
<c:set var="pageTitle" value="Stok"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/products">← Ürünler</a></p>

<div class="grid">
    <section class="panel">
        <h1 id="product-name"><c:out value="${product.name}"/></h1>
        <p class="muted">Stoktaki adet: <strong id="current-stock">${product.stock}</strong></p>
        <form id="stock-form" method="post" action="${ctx}/products/stock" novalidate>
            <input type="hidden" name="id" value="${product.id}">

            <label for="type">Hareket Türü</label>
            <select id="type" name="type">
                <option value="IN" ${form.type == 'OUT' ? '' : 'selected'}>Stok girişi</option>
                <option value="OUT" ${form.type == 'OUT' ? 'selected' : ''}>Fire / düzeltme (azalt)</option>
            </select>

            <label for="quantity">Adet *</label>
            <input id="quantity" name="quantity" inputmode="numeric" maxlength="5" autocomplete="off"
                   class="${empty error ? '' : 'invalid'}" value="<c:out value='${form.quantity}'/>">

            <button id="save-stock" type="submit">Kaydet</button>
        </form>
    </section>

    <section class="panel wide">
        <h2>Stok Hareketleri</h2>
        <c:choose>
            <c:when test="${empty movements}">
                <p id="no-movements" class="empty">Henüz stok hareketi yok.</p>
            </c:when>
            <c:otherwise>
                <table id="movement-table">
                    <thead>
                    <tr><th>Tarih</th><th>Tür</th><th class="num">Adet</th></tr>
                    </thead>
                    <tbody>
                    <c:forEach var="m" items="${movements}">
                        <tr class="movement-row">
                            <td class="date">${m.createdAtText}</td>
                            <td class="type">${m.type.label}</td>
                            <td class="num quantity">${m.quantity > 0 ? '+' : ''}${m.quantity}</td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="_footer.jspf" %>
