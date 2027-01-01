<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Pesanan Saya" />
<c:set var="activeNav" value="pesanan" />
<!DOCTYPE html>
<html lang="id" data-type="service" data-radius="soft" data-buttons="solid">
<head>
  <%@ include file="/WEB-INF/views/layout/head.jspf" %>
</head>
<body>
  <%@ include file="/WEB-INF/views/layout/navbar.jspf" %>

  <main id="utama">
    <section class="halaman">
      <div class="wrap">
        <div class="pesanan-kepala">
          <div>
            <h1>Pesanan saya</h1>
            <p class="sub">Pantau pembayaran, proses dapur, pengiriman kurir, serta cetak invoice pesananmu.</p>
          </div>
          <a class="btn kecil" href="${ctx}/index#menu">Pesan menu lagi</a>
        </div>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <div class="chip-bar" role="group" aria-label="Filter status pesanan">
          <a class="chip" href="${ctx}/pesanan?status=semua" aria-pressed="${empty statusFilter or statusFilter eq 'semua'}">Semua</a>
          <a class="chip" href="${ctx}/pesanan?status=aktif" aria-pressed="${statusFilter eq 'aktif'}">Aktif</a>
          <a class="chip" href="${ctx}/pesanan?status=selesai" aria-pressed="${statusFilter eq 'selesai'}">Selesai</a>
          <a class="chip" href="${ctx}/pesanan?status=batal" aria-pressed="${statusFilter eq 'batal'}">Dibatalkan</a>
        </div>

        <c:choose>
          <c:when test="${empty daftarPesanan}">
            <div class="kosong kosong-pesanan">
              <img src="${ctx}/img/brand/stiker-nasi-box.png" alt="Ilustrasi pesanan Hanania Food" width="120" height="120">
              <h2>Belum ada pesanan</h2>
              <p>Yuk pilih nasi box, snack, atau paket catering favorit untuk acaramu.</p>
              <a class="btn" href="${ctx}/index#menu">Lihat katalog menu</a>
            </div>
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
                    <strong class="kp-pelanggan"><c:out value="${p.caraSerah}" /> · Butuh <c:out value="${p.tglButuhFormatted}" /> <c:out value="${p.jamButuhFormatted}" /></strong>
                  </div>
                  <span class="lencana ${p.status eq 'Selesai' ? 'st-selesai' : (p.status eq 'Dibatalkan' ? 'st-batal' : 'st-tunggu')}">
                    <c:out value="${p.status}" />
                  </span>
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
                    <div class="kp-total-pil"><span><c:out value="${p.caraSerah}" /></span></div>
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
                  <c:if test="${not empty p.pembayaran and p.pembayaran.status eq 'Ditolak' and not empty p.pembayaran.catatanAdmin}">
                    <div class="kp-meta-blok">
                      <div>
                        <small>Alasan penolakan pembayaran</small>
                        <b><c:out value="${p.pembayaran.catatanAdmin}" /></b>
                      </div>
                    </div>
                  </c:if>
                  <c:if test="${not empty p.catatanBatal}">
                    <div class="kp-meta-blok">
                      <div>
                        <small>Alasan pembatalan</small>
                        <b><c:out value="${p.catatanBatal}" /></b>
                      </div>
                    </div>
                  </c:if>
                </div>

                <div class="kp-aksi no-print">
                  <div class="row">
                    <c:if test="${p.bisaDibayar}">
                      <a class="btn btn-kecil" href="${ctx}/bayar?id=<c:out value='${p.idPesanan}' />">Lanjut / Unggah Bukti Bayar</a>
                    </c:if>
                    <c:if test="${not empty p.pembayaran and not empty p.pembayaran.buktiPath and not p.bisaDibayar}">
                      <a class="btn out btn-kecil" href="${ctx}/bayar?id=<c:out value='${p.idPesanan}' />">Lihat Bukti Bayar</a>
                    </c:if>
                    <c:if test="${p.bisaDikonfirmasiSelesai}">
                      <form method="post" action="${ctx}/pesanan" data-confirm-title="Konfirmasi pesanan diterima?" data-confirm="Pastikan seluruh hidangan sudah diterima sesuai pesanan." data-confirm-label="Ya, sudah diterima">
                        <input type="hidden" name="aksi" value="selesai">
                        <input type="hidden" name="idPesanan" value="<c:out value='${p.idPesanan}' />">
                        <button type="submit" class="btn-kecil">Konfirmasi Pesanan Diterima</button>
                      </form>
                    </c:if>
                    <c:if test="${p.bisaDibatalkanPelanggan}">
                      <form method="post" action="${ctx}/pesanan" style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
                        <input type="hidden" name="aksi" value="batal">
                        <input type="hidden" name="idPesanan" value="<c:out value='${p.idPesanan}' />">
                        <input type="text" name="alasan" placeholder="Alasan pembatalan" minlength="3" required style="width:190px;min-height:36px;">
                        <button type="submit" class="bahaya btn-kecil">Batalkan</button>
                      </form>
                    </c:if>
                    <button type="button" class="out btn-kecil" data-print>Cetak Invoice</button>
                    <c:url var="waUrl" value="https://wa.me/6281234567890">
                      <c:param name="text" value="Halo admin Hanania Food, saya ingin tanya pesanan ${p.noInvoice}." />
                    </c:url>
                    <a class="btn out btn-kecil" href="${fn:escapeXml(waUrl)}" target="_blank" rel="noopener">Hubungi Admin</a>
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
