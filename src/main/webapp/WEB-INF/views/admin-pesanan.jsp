<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Semua Pesanan" />
<c:set var="extraCss" value="admin" />
<c:set var="activePage" value="pesanan" />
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
            <h1>Semua pesanan</h1>
            <p class="sub">Pantau progres semua pesanan, cetak invoice, selesaikan serah terima, atau batalkan pesanan.</p>
          </div>
          <a class="btn out kecil" href="${ctx}/admin/dashboard">Ringkasan dashboard</a>
        </div>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <form class="bar toolbar-kolom" method="get" action="${ctx}/admin/pesanan">
          <label class="cari">Cari invoice, nama pelanggan, atau nama menu
            <input type="search" name="q" value="<c:out value='${keyword}' />" placeholder="Misalnya INV-0001, Budi, atau Nasi Box">
          </label>
          <div class="chip-grup chip-bar-scroll" role="group" aria-label="Filter status pesanan">
            <a class="chip" href="${ctx}/admin/pesanan?q=${fn:escapeXml(keyword)}" aria-pressed="${empty statusFilter}">Semua</a>
            <a class="chip" href="${ctx}/admin/pesanan?status=Menunggu+Pembayaran" aria-pressed="${statusFilter eq 'Menunggu Pembayaran'}">Menunggu Pembayaran</a>
            <a class="chip" href="${ctx}/admin/pesanan?status=Menunggu+Verifikasi" aria-pressed="${statusFilter eq 'Menunggu Verifikasi'}">Menunggu Verifikasi</a>
            <a class="chip" href="${ctx}/admin/pesanan?status=Diterima" aria-pressed="${statusFilter eq 'Diterima'}">Diterima</a>
            <a class="chip" href="${ctx}/admin/pesanan?status=Diproses" aria-pressed="${statusFilter eq 'Diproses'}">Diproses</a>
            <a class="chip" href="${ctx}/admin/pesanan?status=Siap+Dikirim" aria-pressed="${statusFilter eq 'Siap Dikirim'}">Siap Dikirim</a>
            <a class="chip" href="${ctx}/admin/pesanan?status=Siap+Diambil" aria-pressed="${statusFilter eq 'Siap Diambil'}">Siap Diambil</a>
            <a class="chip" href="${ctx}/admin/pesanan?status=Dikirim" aria-pressed="${statusFilter eq 'Dikirim'}">Dikirim</a>
            <a class="chip" href="${ctx}/admin/pesanan?status=Terkirim" aria-pressed="${statusFilter eq 'Terkirim'}">Terkirim</a>
            <a class="chip" href="${ctx}/admin/pesanan?status=Selesai" aria-pressed="${statusFilter eq 'Selesai'}">Selesai</a>
            <a class="chip" href="${ctx}/admin/pesanan?status=Dibatalkan" aria-pressed="${statusFilter eq 'Dibatalkan'}">Dibatalkan</a>
          </div>
        </form>

        <c:choose>
          <c:when test="${empty daftarPesanan}">
            <div class="kosong">Belum ada pesanan yang sesuai filter saat ini.</div>
          </c:when>
          <c:otherwise>
            <c:forEach var="p" items="${daftarPesanan}">
              <article class="box pesanan">
                <header class="kp-kepala">
                  <div class="kp-identitas">
                    <div class="kp-invoice-baris">
                      <span class="kp-invoice"><c:out value="${p.noInvoice}" /></span>
                      <span class="kp-tanggal-pesan"><c:out value="${p.tanggalPesan}" /></span>
                    </div>
                    <strong class="kp-pelanggan"><c:out value="${p.pelanggan.nama}" /> · <c:out value="${p.caraSerah}" /> (<c:out value="${p.tglButuh}" /> <c:out value="${p.jamButuh}" />)</strong>
                  </div>
                  <span class="lencana st-tunggu"><c:out value="${p.status}" /></span>
                </header>

                <div class="kp-total-strip">
                  <div class="kp-total-meta">
                    <small>Total pesanan</small>
                    <div class="kp-total-pil"><span><c:out value="${p.noTelpPenerima}" /></span></div>
                  </div>
                  <b class="kp-total-nilai">Rp<fmt:formatNumber value="${p.totalHarga}" type="number" maxFractionDigits="0" /></b>
                </div>

                <div class="kp-aksi no-print">
                  <div class="row">
                    <c:if test="${p.status eq 'Menunggu Verifikasi'}">
                      <a class="btn out btn-kecil" href="${ctx}/admin/bayar">Verifikasi bayar</a>
                    </c:if>
                    <c:if test="${p.status eq 'Diterima' or p.status eq 'Diproses'}">
                      <a class="btn out btn-kecil" href="${ctx}/admin/produksi">Atur produksi</a>
                    </c:if>
                    <c:if test="${p.status eq 'Siap Dikirim' or p.status eq 'Dikirim' or p.status eq 'Terkirim'}">
                      <a class="btn out btn-kecil" href="${ctx}/admin/kirim">Atur pengiriman</a>
                    </c:if>
                    <c:if test="${p.status eq 'Terkirim' or p.status eq 'Siap Diambil'}">
                      <form method="post" action="${ctx}/admin/pesanan" data-confirm-title="Selesaikan pesanan?" data-confirm="Pesanan ${fn:escapeXml(p.noInvoice)} akan ditandai Selesai." data-confirm-label="Ya, selesai">
                        <input type="hidden" name="aksi" value="selesai">
                        <input type="hidden" name="idPesanan" value="<c:out value='${p.idPesanan}' />">
                        <button type="submit" class="btn-kecil">Tandai Selesai</button>
                      </form>
                    </c:if>
                    <button type="button" class="out btn-kecil" data-print>Cetak</button>
                    <c:if test="${p.status ne 'Selesai' and p.status ne 'Dibatalkan'}">
                      <form method="post" action="${ctx}/admin/pesanan" style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
                        <input type="hidden" name="aksi" value="batal">
                        <input type="hidden" name="idPesanan" value="<c:out value='${p.idPesanan}' />">
                        <input type="text" name="alasan" placeholder="Alasan batal" minlength="3" required style="width:170px;min-height:36px;">
                        <button type="submit" class="bahaya btn-kecil">Batalkan</button>
                      </form>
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
