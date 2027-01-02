<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="tr_TR"/>
<c:set var="pageTitle" value="Ürünler"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/">← Müşteri listesi</a></p>

<c:set var="canEdit" value="${currentUser.can('PRODUCT_EDIT')}"/>
<div class="${canEdit ? 'grid' : ''}">
    <c:if test="${canEdit}">
    <div>
        <section class="panel">
            <h2>Yeni Ürün</h2>
            <c:choose>
                <c:when test="${empty categories}">
                    <p id="no-category" class="muted">Ürün eklemek için önce bir kategori ekleyin.</p>
                </c:when>
                <c:otherwise>
                    <form id="product-form" method="post" action="${ctx}/products" novalidate>
                        <label for="name">Ürün Adı *</label>
                        <input id="name" name="name" maxlength="100" autocomplete="off"
                               class="${errorField == 'name' || errorField == 'DUPLICATE_PRODUCT' ? 'invalid' : ''}"
                               value="<c:out value='${form.name}'/>">

                        <label for="categoryId">Kategori *</label>
                        <select id="categoryId" name="categoryId" class="${errorField == 'categoryId' ? 'invalid' : ''}">
                            <c:forEach var="cat" items="${categories}">
                                <option value="${cat.id}" ${form.categoryId == cat.id.toString() ? 'selected' : ''}><c:out value="${cat.name}"/></option>
                            </c:forEach>
                        </select>

                        <label for="price">Fiyat (₺) *</label>
                        <input id="price" name="price" placeholder="Örn: 42,50" inputmode="decimal" autocomplete="off"
                               class="${errorField == 'price' ? 'invalid' : ''}" value="<c:out value='${form.price}'/>">

                        <button id="save-product" type="submit">Ürün Ekle</button>
                    </form>
                </c:otherwise>
            </c:choose>
        </section>

        <section class="panel">
            <h2>Kategoriler</h2>
            <ul id="category-list" class="plain-list">
                <c:forEach var="cat" items="${categories}">
                    <li class="category-row">
                        <span class="category-name"><c:out value="${cat.name}"/></span>
                        <form class="delete-category" method="post" action="${ctx}/categories/delete"
                              data-confirm="Kategori silinsin mi?">
                            <input type="hidden" name="id" value="${cat.id}">
                            <button class="link-button" type="submit">Sil<span class="sr-only">: <c:out value="${cat.name}"/></span></button>
                        </form>
                    </li>
                </c:forEach>
            </ul>
            <form id="category-form" method="post" action="${ctx}/categories" novalidate>
                <label for="categoryName">Yeni Kategori</label>
                <input id="categoryName" name="name" maxlength="50" autocomplete="off">
                <button id="save-category" type="submit">Kategori Ekle</button>
            </form>
        </section>
    </div>
    </c:if>

    <section class="panel wide">
        <h1>Ürünler</h1>
        <form id="search-form" class="search" method="get" action="${ctx}/products">
            <input id="search" name="q" aria-label="Ürün ara" placeholder="Ürün veya kategori ara" value="<c:out value='${q}'/>">
            <button id="search-button" type="submit">Ara</button>
            <c:if test="${not empty q}"><a id="clear-search" href="${ctx}/products">Temizle</a></c:if>
        </form>
        <c:choose>
            <c:when test="${empty products}">
                <p id="empty-state" class="empty">Ürün bulunamadı.</p>
            </c:when>
            <c:otherwise>
                <table id="product-table">
                    <thead>
                    <tr><th>Ürün</th><th>Kategori</th><th class="num">Fiyat</th><th class="num">Stok</th><c:if test="${canEdit}"><th><span class="sr-only">İşlem</span></th></c:if></tr>
                    </thead>
                    <tbody>
                    <c:forEach var="p" items="${products}">
                        <tr class="product-row" data-product-id="${p.id}">
                            <td><span class="product-name"><c:out value="${p.name}"/></span>
                                <c:if test="${!p.active}"><span class="status full">Satışa kapalı</span></c:if></td>
                            <td class="category"><c:out value="${p.category.name}"/></td>
                            <td class="num price"><fmt:formatNumber value="${p.price}" minFractionDigits="2" maxFractionDigits="2"/> ₺</td>
                            <td class="num stock">${p.stock}</td>
                            <c:if test="${canEdit}"><td class="actions"><a class="stock-link" href="${ctx}/products/stock?id=${p.id}">Stok<span class="sr-only">: <c:out value="${p.name}"/></span></a> <a class="edit-product" href="${ctx}/products/edit?id=${p.id}">Düzenle<span class="sr-only">: <c:out value="${p.name}"/></span></a></td></c:if>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="_footer.jspf" %>
