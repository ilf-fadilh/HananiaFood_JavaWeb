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
          <input type="hidden" name="status" value="<c:out value='${statusFilter}' />">
          <div class="chip-grup chip-bar-scroll" role="group" aria-label="Filter status pesanan">
            <c:url var="urlPsnSemua" value="/admin/pesanan">
              <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
            </c:url>
            <a class="chip" href="${fn:escapeXml(urlPsnSemua)}" aria-pressed="${empty statusFilter}">Semua</a>
            <c:forEach var="st" items="${daftarStatusValid}">
              <c:url var="urlPsnSt" value="/admin/pesanan">
                <c:param name="status" value="${st}" />
                <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
              </c:url>
              <a class="chip" href="${fn:escapeXml(urlPsnSt)}" aria-pressed="${statusFilter eq st}"><c:out value="${st}" /></a>
            </c:forEach>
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
                      <span class="kp-tanggal-pesan"><c:out value="${p.tanggalPesanFormatted}" /></span>
                    </div>
                    <strong class="kp-pelanggan"><c:out value="${p.pelanggan.nama}" /> · <c:out value="${p.caraSerah}" /> (<c:out value="${p.tglButuhFormatted}" /> <c:out value="${p.jamButuhFormatted}" />)</strong>
                  </div>
                  <span class="lencana ${p.status eq 'Selesai' ? 'st-selesai' : (p.status eq 'Dibatalkan' ? 'st-batal' : 'st-tunggu')}"><c:out value="${p.status}" /></span>
                </header>

                <c:if test="${not empty p.detail}">
                  <div class="kp-daftar-item">
                    <c:forEach var="d" items="${p.detail}">
                      <div class="kp-item">
                        <div class="kp-item-info">
                          <b><c:out value="${d.namaMenuSnapshot}" /></b>
                          <div class="kp-item-meta">
                            <span class="kp-qty-pil"><c:out value="${d.jumlah}" /> <c:out value="${d.satuanSnapshot}" /></span>
                            <span class="kp-harga-satuan">Rp<fmt:formatNumber value="${d.hargaSatuan}" type="number" maxFractionDigits="0" /></span>
                          </div>
                        </div>
                        <div class="kp-item-sub">
                          <small>Subtotal</small>
                          <b>Rp<fmt:formatNumber value="${d.subtotal}" type="number" maxFractionDigits="0" /></b>
                        </div>
                      </div>
                    </c:forEach>
                  </div>
                </c:if>

                <div class="kp-total-strip">
                  <div class="kp-total-meta">
                    <small>Total pesanan</small>
                    <div class="kp-total-pil"><span><c:out value="${p.noTelpPenerima}" /></span></div>
                  </div>
                  <b class="kp-total-nilai">Rp<fmt:formatNumber value="${p.totalHarga}" type="number" maxFractionDigits="0" /></b>
                </div>

                <div class="kp-meta-grid">
                  <div class="kp-meta-blok">
                    <div>
                      <small>Penerimaan</small>
                      <b><c:out value="${p.caraSerah eq 'Ambil' ? 'Ambil sendiri di dapur' : p.alamatKirim}" /></b>
                    </div>
                  </div>
                  <div class="kp-meta-blok">
                    <div>
                      <small>Pembayaran</small>
                      <b><c:out value="${empty p.pembayaran ? 'Transfer BCA' : p.pembayaran.metode}" /> · <c:out value="${p.statusPembayaran}" /></b>
                    </div>
                  </div>
                  <c:if test="${not empty p.catatanPesanan}">
                    <div class="kp-meta-blok">
                      <div>
                        <small>Catatan pesanan</small>
                        <b><c:out value="${p.catatanPesanan}" /></b>
                      </div>
                    </div>
                  </c:if>
                  <c:if test="${not empty p.catatanBatal}">
                    <div class="kp-meta-blok">
                      <div>
                        <small>Dibatalkan (<c:out value="${p.dibatalkanOleh}" />)</small>
                        <b><c:out value="${p.catatanBatal}" /></b>
                      </div>
                    </div>
                  </c:if>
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
                    <c:if test="${p.bisaDikonfirmasiSelesai}">
                      <form method="post" action="${ctx}/admin/pesanan" data-confirm-title="Selesaikan pesanan?" data-confirm="Pesanan ${fn:escapeXml(p.noInvoice)} akan ditandai Selesai." data-confirm-label="Ya, selesai">
                        <input type="hidden" name="aksi" value="selesai">
                        <input type="hidden" name="idPesanan" value="<c:out value='${p.idPesanan}' />">
                        <button type="submit" class="btn-kecil">Tandai Selesai</button>
                      </form>
                    </c:if>
                    <c:if test="${p.bisaDibatalkanAdmin}">
                      <form method="post" action="${ctx}/admin/pesanan" style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
                        <input type="hidden" name="aksi" value="ubah_status">
                        <input type="hidden" name="idPesanan" value="<c:out value='${p.idPesanan}' />">
                        <select name="statusBaru" aria-label="Ubah status pesanan" style="min-height:36px;width:auto;">
                          <c:forEach var="st" items="${daftarStatusValid}">
                            <c:if test="${st ne 'Dibatalkan'}">
                              <option value="<c:out value='${st}' />" <c:if test="${p.status eq st}">selected</c:if>><c:out value="${st}" /></option>
                            </c:if>
                          </c:forEach>
                        </select>
                        <button type="submit" class="out btn-kecil">Ubah Status</button>
                      </form>
                    </c:if>
                    <button type="button" class="out btn-kecil" data-print>Cetak</button>
                    <c:if test="${p.bisaDibatalkanAdmin}">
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
