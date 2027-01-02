<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Kullanıcılar"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/">← Müşteri listesi</a><c:if test="${currentUser.can('AUDIT_VIEW')}"> · <a id="audit-link" href="${ctx}/audit">İşlem kaydı</a></c:if></p>

<div class="grid">
    <section class="panel">
        <h2>Yeni Kullanıcı</h2>
        <form id="user-form" method="post" action="${ctx}/users" novalidate>
            <label for="username">Kullanıcı Adı *</label>
            <input id="username" name="username" maxlength="50" autocomplete="off" autocapitalize="none"
                   class="${errorField == 'username' || errorField == 'DUPLICATE_USERNAME' ? 'invalid' : ''}"
                   value="<c:out value='${form.username}'/>">

            <label for="fullName">Ad Soyad *</label>
            <input id="fullName" name="fullName" maxlength="100" autocomplete="off"
                   class="${errorField == 'fullName' ? 'invalid' : ''}" value="<c:out value='${form.fullName}'/>">

            <label for="password">Parola *</label>
            <input id="password" name="password" type="password" maxlength="100" autocomplete="new-password"
                   class="${errorField == 'password' ? 'invalid' : ''}">
            <small class="hint">En az 8 karakter.</small>

            <label for="role">Rol *</label>
            <select id="role" name="role">
                <c:forEach var="r" items="${roles}">
                    <option value="${r.code}" ${(empty form.role ? 'CASHIER' : form.role) == r.code ? 'selected' : ''}><c:out value="${r.name}"/></option>
                </c:forEach>
            </select>

            <button id="save-user" type="submit">Kullanıcı Ekle</button>
        </form>
    </section>

    <section class="panel wide">
        <h1>Kullanıcılar</h1>
        <table id="user-table">
            <thead>
            <tr><th>Kullanıcı</th><th>Ad Soyad</th><th>Rol</th><th>Durum</th><th><span class="sr-only">İşlem</span></th></tr>
            </thead>
            <tbody>
            <c:forEach var="u" items="${users}">
                <tr class="user-row" data-username="<c:out value='${u.username}'/>">
                    <td class="username"><c:out value="${u.username}"/></td>
                    <td class="full-name"><c:out value="${u.fullName}"/></td>
                    <td class="role"><c:out value="${u.role.name}"/></td>
                    <td class="state"><span class="status ${u.active ? 'none' : 'full'}">${u.active ? 'Etkin' : 'Kapalı'}</span></td>
                    <td><a class="edit-user" href="${ctx}/users/edit?id=${u.id}">Düzenle<span class="sr-only">: <c:out value="${u.username}"/></span></a></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </section>
</div>

<%@ include file="_footer.jspf" %>
