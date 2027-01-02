<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Ürünü Düzenle"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/products">← Ürünler</a></p>

<section class="panel narrow">
    <h1>Ürünü Düzenle</h1>
    <form id="product-edit-form" method="post" action="${ctx}/products/edit" novalidate>
        <input type="hidden" name="id" value="${product.id}">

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
        <input id="price" name="price" inputmode="decimal" autocomplete="off"
               class="${errorField == 'price' ? 'invalid' : ''}" value="<c:out value='${form.price}'/>">

        <label class="check" for="active">
            <input id="active" name="active" type="checkbox" value="true" ${form.active == 'true' ? 'checked' : ''}> Satışta</label>

        <button id="save-product-edit" type="submit">Kaydet</button>
        <a id="cancel-edit" class="button-link" href="${ctx}/products">Vazgeç</a>
    </form>
</section>

<%@ include file="_footer.jspf" %>
