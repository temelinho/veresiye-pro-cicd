<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Kullanıcıyı Düzenle"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/users">← Kullanıcılar</a></p>

<section class="panel narrow">
    <h1>Kullanıcıyı Düzenle</h1>
    <p class="muted">Kullanıcı adı: <strong id="edited-username"><c:out value="${editedUser.username}"/></strong></p>
    <form id="user-edit-form" method="post" action="${ctx}/users/edit" novalidate>
        <input type="hidden" name="id" value="${editedUser.id}">

        <label for="fullName">Ad Soyad *</label>
        <input id="fullName" name="fullName" maxlength="100" autocomplete="off"
               class="${errorField == 'fullName' ? 'invalid' : ''}" value="<c:out value='${form.fullName}'/>">

        <label for="role">Rol *</label>
        <select id="role" name="role" class="${errorField == 'OWN_ACCOUNT' ? 'invalid' : ''}">
            <c:forEach var="r" items="${roles}">
                <option value="${r.code}" ${form.role == r.code ? 'selected' : ''}><c:out value="${r.name}"/></option>
            </c:forEach>
        </select>

        <label for="password">Yeni Parola</label>
        <input id="password" name="password" type="password" maxlength="100" autocomplete="new-password"
               class="${errorField == 'password' ? 'invalid' : ''}">
        <small class="hint">Boş bırakılırsa parola değişmez.</small>

        <label class="check" for="active">
            <input id="active" name="active" type="checkbox" value="true" ${form.active == 'true' ? 'checked' : ''}> Giriş yapabilir</label>

        <button id="save-user-edit" type="submit">Kaydet</button>
        <a id="cancel-edit" class="button-link" href="${ctx}/users">Vazgeç</a>
    </form>
</section>

<%@ include file="_footer.jspf" %>
