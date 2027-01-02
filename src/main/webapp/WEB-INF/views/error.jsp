<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="status" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<c:set var="pageTitle" value="Hata ${status}"/>
<%@ include file="_header.jspf" %>
<section class="panel error-page">
    <h1 id="error-status">${status == 404 ? 'Sayfa bulunamadı' : status == 403 ? 'İzin yok' : 'Bir hata oluştu'}</h1>
    <p id="error-message">
        <c:choose>
            <c:when test="${status == 404 && not empty notFoundMessage}"><c:out value="${notFoundMessage}"/></c:when>
            <c:when test="${status == 404}">Aradığınız sayfa mevcut değil.</c:when>
            <c:when test="${status == 403}">Bu işlem için yetkiniz yok.</c:when>
            <c:otherwise>Beklenmeyen bir hata oluştu. Lütfen daha sonra tekrar deneyin.</c:otherwise>
        </c:choose>
    </p>
    <p><a href="${ctx}/">Ana sayfaya dön</a></p>
</section>
<%@ include file="_footer.jspf" %>
