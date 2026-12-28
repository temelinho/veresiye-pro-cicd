<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Hatırlatma Metni"/>
<%@ include file="_header.jspf" %>

<p><a id="back-link" href="${ctx}/shop">← Dükkân bilgileri</a></p>

<section class="panel mail">
    <h1>Hatırlatma Metni</h1>
    <p class="muted">Borç hatırlatma maili bu metinle hazırlanır. Göndermeden önce her mailde ayrıca değiştirebilirsiniz.</p>
    <form id="template-form" method="post" action="${ctx}/reminder-template" novalidate>
        <label for="subject">Konu *</label>
        <input id="subject" name="subject" maxlength="150" autocomplete="off"
               class="${errorField == 'subject' ? 'invalid' : ''}" value="<c:out value='${form.subject}'/>">

        <label for="body">Mail Metni *</label>
        <textarea id="body" name="body" rows="12" maxlength="2000"
                  class="${errorField == 'body' ? 'invalid' : ''}"><c:out value="${form.body}"/></textarea>
        <small class="hint">Kendiliğinden doldurulan alanlar: <code>{müşteri}</code> müşterinin adı,
            <code>{borç}</code> güncel borcu, <code>{dükkan}</code> dükkân adı, <code>{sahip}</code> dükkân sahibi.</small>

        <button id="save-template" type="submit">Kaydet</button>
    </form>
</section>

<%@ include file="_footer.jspf" %>
