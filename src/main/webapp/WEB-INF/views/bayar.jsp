<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Pembayaran" />
<c:set var="extraCss" value="keranjang" />
<c:set var="activeNav" value="pesanan" />
<c:set var="metodeAktif" value="${empty pembayaran.metode ? 'Transfer BCA' : pembayaran.metode}" />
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
        <a class="tautan-balik" href="${ctx}/pesanan">&larr; Kembali ke pesanan saya</a>
        <h1>Pembayaran pesanan</h1>
        <p class="sub">Ikuti instruksi pembayaran sesuai metode yang dipilih lalu unggah bukti bayar agar pesanan segera diproses.</p>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <div class="dua bayar-grid">
          <div class="box bayar-card">
            <c:if test="${pembayaran.status eq 'Ditolak' and not empty pembayaran.catatanAdmin}">
              <div class="bayar-tolak-banner" role="alert">
                <div>
                  <b>Bukti pembayaran sebelumnya ditolak admin</b>
                  <p>Alasan: <c:out value="${pembayaran.catatanAdmin}" />. Silakan periksa kembali nominal dan unggah ulang bukti yang jelas.</p>
                </div>
              </div>
            </c:if>

            <div class="bayar-blok">
              <h2>1. Pilih metode &amp; selesaikan tagihan</h2>
              <p class="sub" style="margin-top:0.25rem;"><c:out value="${pembayaran.instruksiPembayaran}" /></p>
              <div class="bayar-metode-tab" role="tablist" aria-label="Pilih metode pembayaran">
                <button type="button" class="tab-btn" data-metode-tab="Transfer BCA" aria-selected="${metodeAktif ne 'QRIS'}">Transfer BCA</button>
                <button type="button" class="tab-btn" data-metode-tab="QRIS" aria-selected="${metodeAktif eq 'QRIS'}">QRIS</button>
              </div>

              <div class="rekening-kartu" data-metode-panel="Transfer BCA" <c:if test="${metodeAktif eq 'QRIS'}">hidden</c:if>>
                <div class="rekening-baris">
                  <div>
                    <small>Bank Tujuan</small>
                    <b>Bank Central Asia (BCA)</b>
                  </div>
                  <span class="lencana st-siap">Transfer Bank</span>
                </div>
                <div class="rekening-nomor-blok">
                  <div>
                    <small>Nomor Rekening</small>
                    <b class="rekening-angka">1234 5678 90</b>
                    <span>a.n. Hanania Food</span>
                  </div>
                  <button type="button" class="out btn-kecil salin-btn" data-copy="1234567890" data-copy-label="Nomor rekening BCA">Salin No. Rekening</button>
                </div>
                <p class="rekening-petunjuk">Transfer tepat sesuai nominal <b>Rp<fmt:formatNumber value="${empty pesanan.totalHarga ? 0 : pesanan.totalHarga}" type="number" maxFractionDigits="0" /></b> agar proses verifikasi admin berjalan cepat.</p>
              </div>

              <div class="qris-kartu" data-metode-panel="QRIS" <c:if test="${metodeAktif ne 'QRIS'}">hidden</c:if>>
                <div class="qris-svg-box">
                  <svg viewBox="-1 -1 13 13" class="qris-svg" role="img" aria-label="Kode QRIS Hanania Food">
                    <rect x="-1" y="-1" width="13" height="13" rx="0.8" fill="#ffffff"/>
                    <g fill="#233818">
                      <rect x="0" y="0" width="3" height="3"/><rect x="8" y="0" width="3" height="3"/><rect x="0" y="8" width="3" height="3"/>
                      <rect x="1" y="1" width="1" height="1" fill="#ffffff"/><rect x="9" y="1" width="1" height="1" fill="#ffffff"/><rect x="1" y="9" width="1" height="1" fill="#ffffff"/>
                      <rect x="4" y="0" width="1" height="1"/><rect x="6" y="1" width="1" height="1"/><rect x="4" y="2" width="2" height="1"/>
                      <rect x="0" y="4" width="2" height="1"/><rect x="3" y="4" width="2" height="2"/><rect x="6" y="4" width="1" height="2"/>
                      <rect x="8" y="4" width="3" height="1"/><rect x="1" y="6" width="2" height="1"/><rect x="5" y="6" width="2" height="1"/>
                      <rect x="9" y="6" width="1" height="2"/><rect x="4" y="8" width="2" height="1"/><rect x="7" y="8" width="1" height="2"/>
                      <rect x="5" y="10" width="3" height="1"/><rect x="9" y="9" width="2" height="2"/>
                    </g>
                  </svg>
                </div>
                <div class="qris-info">
                  <span class="lencana st-siap">QRIS Merchant Resmi</span>
                  <h3>Hanania Food Surabaya</h3>
                  <p>Pindai kode QR menggunakan aplikasi m-banking atau e-wallet, lalu pastikan nominal sesuai tagihan.</p>
                </div>
              </div>
            </div>

            <c:if test="${not empty pembayaran.buktiPath}">
              <div class="bayar-blok">
                <h3>Bukti terakhir yang diunggah</h3>
                <c:choose>
                  <c:when test="${pembayaran.buktiPdf}">
                    <a class="btn out btn-kecil" href="${ctx}/bukti-bayar?id=<c:out value='${pembayaran.idPembayaran}' />" target="_blank" rel="noopener">Buka dokumen PDF bukti pembayaran</a>
                  </c:when>
                  <c:otherwise>
                    <button type="button" class="bayar-preview-btn"
                            data-lightbox-src="${ctx}/bukti-bayar?id=<c:out value='${pembayaran.idPembayaran}' />"
                            data-lightbox-title="Bukti Pembayaran <c:out value='${pesanan.noInvoice}' />">
                      <span>Klik untuk melihat bukti pembayaran yang tersimpan</span>
                    </button>
                  </c:otherwise>
                </c:choose>
                <p class="co-catatan-kecil" style="margin-top:0.5rem;">Diunggah pada <c:out value="${pembayaran.tglUnggahBuktiFormatted}" /> · Status pembayaran: <b><c:out value="${pembayaran.status}" /></b></p>
              </div>
            </c:if>

            <c:choose>
              <c:when test="${pembayaran.bisaDiunggahBukti}">
                <form class="bayar-blok" method="post" action="${ctx}/bayar" enctype="multipart/form-data">
                  <h2>2. Unggah bukti pembayaran</h2>
                  <input type="hidden" name="idPesanan" value="<c:out value='${pesanan.idPesanan}' />">
                  <input type="hidden" id="input-metode" name="metode" value="<c:out value='${metodeAktif}' />">

                  <div class="dropzone" data-compress-upload data-max-dim="1200">
                    <input type="file" id="bukti" name="bukti" accept="image/jpeg,image/png,image/webp,application/pdf,.jpg,.jpeg,.png,.webp,.pdf" hidden required>
                    <div class="dropzone-kosong">
                      <b>Pilih atau seret foto bukti bayar ke sini</b>
                      <small>Format JPG, PNG, WebP, atau PDF (maksimal 5 MB)</small>
                      <button type="button" class="out btn-kecil" data-pick-file>Pilih foto bukti</button>
                    </div>
                    <div class="dropzone-pratinjau" hidden>
                      <img class="dropzone-preview-img" alt="Pratinjau bukti pembayaran">
                      <div class="dropzone-meta">
                        <div>
                          <b class="dropzone-preview-name"></b>
                          <small>Siap dikirim untuk diverifikasi admin</small>
                        </div>
                        <button type="button" class="out btn-kecil" data-pick-file>Ganti foto</button>
                      </div>
                    </div>
                  </div>

                  <div class="co-field-grid">
                    <label>Nama pengirim / pemilik rekening (opsional)
                      <input name="namaPengirim" value="<c:out value='${empty pembayaran.namaPengirim ? sessionScope.penggunaAktif.nama : pembayaran.namaPengirim}' />" placeholder="Contoh: Budi Santoso">
                    </label>
                    <label>Catatan pembayaran (opsional)
                      <input name="catatanPengirim" value="<c:out value='${pembayaran.catatanPengirim}' />" placeholder="Contoh: Transfer dari BCA mobile">
                    </label>
                  </div>

                  <div class="row">
                    <button type="submit">Kirim Bukti Pembayaran</button>
                    <a class="btn out" href="https://wa.me/6281234567890?text=Halo%20admin%20Hanania%20Food%2C%20saya%20ingin%20konfirmasi%20pembayaran." target="_blank" rel="noopener">Butuh bantuan?</a>
                  </div>
                </form>
              </c:when>
              <c:when test="${pembayaran.status eq 'Menunggu Verifikasi'}">
                <div class="bayar-blok">
                  <h2>2. Menunggu verifikasi admin</h2>
                  <p class="sub" style="margin:0;">Bukti pembayaranmu sedang diperiksa oleh admin. Kamu dapat memantau pembaruan status di halaman <a href="${ctx}/pesanan">Pesanan Saya</a>.</p>
                </div>
              </c:when>
              <c:when test="${pembayaran.status eq 'Diterima'}">
                <div class="bayar-blok">
                  <h2>2. Pembayaran terverifikasi</h2>
                  <p class="sub" style="margin:0;">Pembayaran sudah diterima pada <c:out value="${pembayaran.tglVerifikasiFormatted}" />. Pesananmu siap diproses dapur.</p>
                </div>
              </c:when>
            </c:choose>
          </div>

          <aside class="box ringkas-box bayar-ringkas">
            <div class="co-ringkas-kepala">
              <div>
                <span class="kp-invoice"><c:out value="${empty pesanan.noInvoice ? 'INV-BARU' : pesanan.noInvoice}" /></span>
                <h2 class="ringkas-judul">Rincian tagihan</h2>
              </div>
              <span class="lencana st-tunggu"><c:out value="${empty pesanan.status ? 'Menunggu Pembayaran' : pesanan.status}" /></span>
            </div>
            <div class="co-total-box">
              <div>
                <small>Total yang harus dibayar</small>
                <span class="co-total-porsi"><c:out value="${metodeAktif}" /></span>
              </div>
              <b class="hrg">Rp<fmt:formatNumber value="${empty pesanan.totalHarga ? 0 : pesanan.totalHarga}" type="number" maxFractionDigits="0" /></b>
            </div>
            <button type="button" class="out btn-kecil salin-btn-full" data-copy="<fmt:formatNumber value='${empty pesanan.totalHarga ? 0 : pesanan.totalHarga}' groupingUsed='false' maxFractionDigits='0' />" data-copy-label="Nominal pembayaran">Salin Nominal</button>
          </aside>
        </div>
      </div>
    </section>
  </main>

  <%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
