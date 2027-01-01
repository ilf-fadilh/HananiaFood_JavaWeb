<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Verifikasi Pembayaran" />
<c:set var="extraCss" value="admin" />
<c:set var="activePage" value="bayar" />
<c:set var="hideFooter" value="true" />
<!DOCTYPE html>
<html lang="id" data-type="service" data-radius="soft" data-buttons="solid">
<head>
  <%@ include file="/WEB-INF/views/layout/head.jspf" %>
</head>
<body class="admin">
  <%@ include file="/WEB-INF/views/layout/admin-sidebar.jspf" %>

  <main id="utama">
    <section class="halaman">
      <div class="wrap">
        <div class="kepala">
          <div>
            <h1>Verifikasi pembayaran</h1>
            <p class="sub">Periksa pratinjau bukti bayar, kecocokan nominal, lalu terima agar pesanan masuk tahap produksi.</p>
          </div>
          <a class="btn out kecil" href="${ctx}/admin/pesanan">Semua pesanan</a>
        </div>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <form class="bar toolbar-kolom" method="get" action="${ctx}/admin/bayar">
          <label class="cari">Cari invoice, pelanggan, atau nama pengirim
            <input type="search" name="q" value="<c:out value='${keyword}' />" placeholder="Misalnya INV-0001, Budi, atau QRIS">
          </label>
          <div class="chip-grup chip-bar-scroll" role="group" aria-label="Filter status verifikasi">
            <c:url var="urlByrVerif" value="/admin/bayar">
              <c:param name="status" value="Menunggu Verifikasi" />
              <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
            </c:url>
            <c:url var="urlByrTerima" value="/admin/bayar">
              <c:param name="status" value="Diterima" />
              <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
            </c:url>
            <c:url var="urlByrTolak" value="/admin/bayar">
              <c:param name="status" value="Ditolak" />
              <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
            </c:url>
            <c:url var="urlByrSemua" value="/admin/bayar">
              <c:param name="status" value="semua" />
              <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
            </c:url>
            <a class="chip" href="${fn:escapeXml(urlByrVerif)}" aria-pressed="${empty statusFilter or statusFilter eq 'Menunggu Verifikasi'}">Menunggu Verifikasi</a>
            <a class="chip" href="${fn:escapeXml(urlByrTerima)}" aria-pressed="${statusFilter eq 'Diterima'}">Diterima</a>
            <a class="chip" href="${fn:escapeXml(urlByrTolak)}" aria-pressed="${statusFilter eq 'Ditolak'}">Ditolak</a>
            <a class="chip" href="${fn:escapeXml(urlByrSemua)}" aria-pressed="${statusFilter eq 'semua'}">Semua</a>
          </div>
          <input type="hidden" name="status" value="<c:out value='${statusFilter}' />">
        </form>

        <c:choose>
          <c:when test="${empty daftarPembayaran}">
            <div class="kosong">Tidak ada bukti pembayaran yang menunggu verifikasi saat ini.</div>
          </c:when>
          <c:otherwise>
            <c:forEach var="b" items="${daftarPembayaran}">
              <article class="box pesanan">
                <header class="kp-kepala">
                  <div class="kp-identitas">
                    <span class="kp-invoice"><c:out value="${b.pesanan.noInvoice}" /></span>
                    <strong class="kp-pelanggan"><c:out value="${b.pesanan.pelanggan.nama}" /></strong>
                  </div>
                  <span class="lencana ${b.status eq 'Diterima' ? 'st-selesai' : (b.status eq 'Ditolak' ? 'st-batal' : 'st-tunggu')}"><c:out value="${b.status}" /></span>
                </header>

                <div class="verif-panel">
                  <div class="verif-bukti-box">
                    <c:choose>
                      <c:when test="${not empty b.buktiPath and b.buktiPdf}">
                        <a class="verif-file-kartu" href="${ctx}/bukti-bayar?id=<c:out value='${b.idPembayaran}' />" target="_blank" rel="noopener">
                          <b>Dokumen PDF</b>
                          <small>Klik untuk membuka bukti</small>
                        </a>
                      </c:when>
                      <c:when test="${not empty b.buktiPath}">
                        <button type="button" class="verif-thumb-btn"
                                data-lightbox-src="${ctx}/bukti-bayar?id=<c:out value='${b.idPembayaran}' />"
                                data-lightbox-title="Bukti Bayar <c:out value='${b.pesanan.noInvoice}' />">
                          <img src="${ctx}/bukti-bayar?id=<c:out value='${b.idPembayaran}' />" alt="Bukti bayar <c:out value='${b.pesanan.noInvoice}' />">
                          <span class="verif-zoom-badge">Perbesar</span>
                        </button>
                      </c:when>
                      <c:otherwise>
                        <div class="verif-file-kartu kosong-bukti"><b>Belum ada bukti</b></div>
                      </c:otherwise>
                    </c:choose>
                  </div>
                  <div class="verif-detail-box">
                    <div class="verif-meta-grid">
                      <div class="verif-meta-item"><small>Metode bayar</small><b><c:out value="${b.metode}" /></b></div>
                      <div class="verif-meta-item"><small>Nominal</small><b class="verif-nominal">Rp<fmt:formatNumber value="${b.nominal}" type="number" maxFractionDigits="0" /></b></div>
                      <div class="verif-meta-item"><small>Pengirim</small><b><c:out value="${empty b.namaPengirim ? b.pesanan.pelanggan.nama : b.namaPengirim}" /></b></div>
                      <div class="verif-meta-item"><small>Tanggal bayar</small><b><c:out value="${b.tanggalBayarFormatted}" /></b></div>
                      <c:if test="${not empty b.catatanPengirim}">
                        <div class="verif-meta-item"><small>Catatan pengirim</small><b><c:out value="${b.catatanPengirim}" /></b></div>
                      </c:if>
                    </div>

                    <c:if test="${not empty b.catatanAdmin}">
                      <div class="verif-tolak-banner"><b>Catatan admin:</b> <span><c:out value="${b.catatanAdmin}" /></span></div>
                    </c:if>

                    <c:if test="${b.status eq 'Menunggu Verifikasi'}">
                      <div class="row">
                        <form method="post" action="${ctx}/admin/bayar" data-confirm-title="Terima pembayaran?" data-confirm="Pembayaran ${fn:escapeXml(b.pesanan.noInvoice)} akan diterima dan pesanan masuk antrean produksi." data-confirm-label="Ya, terima">
                          <input type="hidden" name="aksi" value="terima">
                          <input type="hidden" name="idPembayaran" value="<c:out value='${b.idPembayaran}' />">
                          <button type="submit" class="btn-kecil">Terima Pembayaran</button>
                        </form>
                        <form method="post" action="${ctx}/admin/bayar" style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
                          <input type="hidden" name="aksi" value="tolak">
                          <input type="hidden" name="idPembayaran" value="<c:out value='${b.idPembayaran}' />">
                          <input type="text" name="catatanAdmin" placeholder="Alasan penolakan" minlength="3" required style="width:200px;min-height:36px;">
                          <button type="submit" class="bahaya btn-kecil">Tolak</button>
                        </form>
                      </div>
                    </c:if>
                  </div>
                </div>
              </article>
            </c:forEach>
          </c:otherwise>
        </c:choose>
      </div>
    </section>
  </main>

  <%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
