<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="İşlem Kaydı"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/users">← Kullanıcılar</a></p>

<section class="panel">
    <h1>Son İşlemler</h1>
    <p class="muted">En yeni 100 kayıt gösterilir.</p>
    <c:choose>
        <c:when test="${empty actions}">
            <p id="no-actions" class="empty">Henüz işlem yok.</p>
        </c:when>
        <c:otherwise>
            <div class="table-scroll" tabindex="0" role="region" aria-label="Son işlemler">
            <table id="action-table">
                <thead><tr><th>Zaman</th><th>Kullanıcı</th><th>İşlem</th><th>Sonuç</th><th>İstek</th></tr></thead>
                <tbody>
                <c:forEach var="a" items="${actions}">
                    <tr class="action-row">
                        <td class="date">${a.createdAtText}</td>
                        <td class="username"><c:out value="${a.username}"/></td>
                        <td class="action">${a.action.label}</td>
                        <td class="detail"><c:out value="${a.detail}" default="-"/></td>
                        <td class="request"><c:out value="${a.request}"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="panel">
    <h2>Giriş Denemeleri</h2>
    <div class="table-scroll" tabindex="0" role="region" aria-label="Giriş denemeleri">
    <table id="login-table">
        <thead><tr><th>Zaman</th><th>Kullanıcı</th><th>Nereden</th><th>Sonuç</th></tr></thead>
        <tbody>
        <c:forEach var="l" items="${logins}">
            <tr class="login-row">
                <td class="date">${l.createdAtText}</td>
                <td class="username"><c:out value="${l.username}" default="(kayıtlı değil)"/></td>
                <td class="source">${l.api ? 'API' : 'Giriş sayfası'}</td>
                <td class="result"><span class="status ${l.success ? 'none' : 'full'}">${l.success ? 'Başarılı' : 'Başarısız'}</span></td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
    </div>
</section>

<%@ include file="_footer.jspf" %>
