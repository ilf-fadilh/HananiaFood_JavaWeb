<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Pengiriman &amp; Kurir" />
<c:set var="extraCss" value="admin" />
<c:set var="activePage" value="kirim" />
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
            <h1>Pengiriman &amp; serah terima</h1>
            <p class="sub">Tugaskan kurir untuk pesanan siap kirim, pantau pengiriman aktif, dan verifikasi foto bukti antar.</p>
          </div>
          <a class="btn out kecil" href="${ctx}/admin/produksi">Ke halaman produksi</a>
        </div>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <form class="bar toolbar-kolom" method="get" action="${ctx}/admin/kirim">
          <label class="cari">Cari invoice, pelanggan, alamat, atau kurir
            <input type="search" name="q" value="<c:out value='${keyword}' />" placeholder="Misalnya INV-0001, Budi, atau Rudi">
          </label>
          <input type="hidden" name="status" value="<c:out value='${statusFilter}' />">
          <div class="chip-grup chip-bar-scroll" role="group" aria-label="Filter status pengiriman">
            <c:url var="urlKirimSemua" value="/admin/kirim">
              <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
            </c:url>
            <c:url var="urlKirimVerif" value="/admin/kirim">
              <c:param name="status" value="verifikasi" />
              <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
            </c:url>
            <a class="chip" href="${fn:escapeXml(urlKirimSemua)}" aria-pressed="${empty statusFilter}">Semua</a>
            <a class="chip" href="${fn:escapeXml(urlKirimVerif)}" aria-pressed="${statusFilter eq 'verifikasi'}">Perlu Cek Bukti</a>
            <c:forEach var="st" items="${daftarStatusKirim}">
              <c:url var="urlKirimSt" value="/admin/kirim">
                <c:param name="status" value="${st}" />
                <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
              </c:url>
              <a class="chip" href="${fn:escapeXml(urlKirimSt)}" aria-pressed="${statusFilter eq st}"><c:out value="${st}" /></a>
            </c:forEach>
          </div>
        </form>

        <c:choose>
          <c:when test="${empty daftarPengiriman}">
            <div class="kosong">Belum ada pesanan yang siap dikirim atau sedang dalam pengiriman.</div>
          </c:when>
          <c:otherwise>
            <c:forEach var="k" items="${daftarPengiriman}">
              <article class="box pesanan">
                <header class="kp-kepala">
                  <div class="kp-identitas">
                    <div class="kp-invoice-baris">
                      <span class="kp-invoice"><c:out value="${k.pesanan.noInvoice}" /></span>
                      <span class="kp-tanggal-pesan">Jadwal <c:out value="${k.pesanan.tglButuhFormatted}" /> <c:out value="${k.pesanan.jamButuhFormatted}" /></span>
                    </div>
                    <strong class="kp-pelanggan"><c:out value="${k.pesanan.pelanggan.nama}" /> · <c:out value="${k.pesanan.alamatKirim}" /></strong>
                  </div>
                  <span class="lencana ${k.statusKirim eq 'Selesai' or k.statusKirim eq 'Terkirim' ? 'st-selesai' : 'st-jalan'}"><c:out value="${k.statusKirim}" /></span>
                </header>

                <c:if test="${not empty k.pesanan.detail}">
                  <div class="kp-daftar-item">
                    <c:forEach var="d" items="${k.pesanan.detail}">
                      <div class="kp-item">
                        <div class="kp-item-info">
                          <b><c:out value="${d.namaMenuSnapshot}" /></b>
                          <div class="kp-item-meta">
                            <span class="kp-qty-pil"><c:out value="${d.jumlah}" /> <c:out value="${d.satuanSnapshot}" /></span>
                          </div>
                        </div>
                      </div>
                    </c:forEach>
                  </div>
                </c:if>

                <div class="kp-aksi">
                  <c:choose>
                    <c:when test="${k.pesanan.status eq 'Siap Dikirim'}">
                      <form class="kirim-form-panel" method="post" action="${ctx}/admin/kirim">
                        <input type="hidden" name="aksi" value="tugaskan">
                        <input type="hidden" name="idPesanan" value="<c:out value='${k.pesanan.idPesanan}' />">
                        <div class="prod-form-grid">
                          <label>Pilih kurir bertugas
                            <select name="idKurir" required>
                              <c:forEach var="kur" items="${daftarKurir}">
                                <option value="<c:out value='${kur.idPengguna}' />">
                                  <c:out value="${kur.nama}" /> · <c:out value="${kur.kendaraan}" />
                                </option>
                              </c:forEach>
                            </select>
                          </label>
                          <label>Tanggal antar
                            <input type="date" name="jadwalKirim" value="<c:out value='${k.pesanan.tglButuh}' />" required>
                          </label>
                          <label>Estimasi tiba (WIB)
                            <input type="time" name="estimasiTiba" value="<c:out value='${empty k.estimasiTibaInput ? k.pesanan.jamButuhFormatted : k.estimasiTibaInput}' />" required>
                          </label>
                          <label class="prod-span-full">Catatan pengiriman (opsional)
                            <input type="text" name="catatanKirim" maxlength="160" placeholder="Contoh: hubungi penerima 15 menit sebelum tiba">
                          </label>
                        </div>
                        <button type="submit" class="btn-kecil">Tugaskan Kurir &amp; Kirim</button>
                      </form>
                    </c:when>

                    <c:when test="${k.menungguVerifikasi}">
                      <div class="verif-panel">
                        <div class="verif-bukti-box">
                          <button type="button" class="verif-thumb-btn"
                                  data-lightbox-src="${ctx}/bukti-antar?id=<c:out value='${k.idPengiriman}' />"
                                  data-lightbox-title="Bukti Pengiriman <c:out value='${k.pesanan.noInvoice}' />">
                            <img src="${ctx}/bukti-antar?id=<c:out value='${k.idPengiriman}' />" alt="Bukti pengiriman <c:out value='${k.pesanan.noInvoice}' />">
                            <span class="verif-zoom-badge">Perbesar</span>
                          </button>
                        </div>
                        <div class="verif-detail-box">
                          <p><b>Kurir:</b> <c:out value="${empty k.kurir ? '-' : k.kurir.nama}" /> · <b>Catatan:</b> <c:out value="${empty k.catatanSerahTerima ? '-' : k.catatanSerahTerima}" /></p>
                          <p class="co-catatan-kecil">Diunggah pada <c:out value="${k.tglUnggahBuktiFormatted}" /></p>
                          <div class="row">
                            <form method="post" action="${ctx}/admin/kirim" data-confirm-title="Verifikasi bukti antar?" data-confirm="Status pesanan ${fn:escapeXml(k.pesanan.noInvoice)} akan berubah menjadi Terkirim." data-confirm-label="Ya, verifikasi">
                              <input type="hidden" name="aksi" value="verifikasi_terima">
                              <input type="hidden" name="idPengiriman" value="<c:out value='${k.idPengiriman}' />">
                              <button type="submit" class="btn-kecil">Verifikasi Terkirim</button>
                            </form>
                            <form method="post" action="${ctx}/admin/kirim" style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
                              <input type="hidden" name="aksi" value="verifikasi_tolak">
                              <input type="hidden" name="idPengiriman" value="<c:out value='${k.idPengiriman}' />">
                              <input type="text" name="alasanTolak" placeholder="Alasan unggah ulang" minlength="3" required style="width:190px;min-height:36px;">
                              <button type="submit" class="bahaya btn-kecil">Minta Ulang</button>
                            </form>
                          </div>
                        </div>
                      </div>
                    </c:when>

                    <c:when test="${k.pesanan.status eq 'Terkirim' or k.pesanan.status eq 'Siap Diambil'}">
                      <div class="row" style="align-items:center;">
                        <c:if test="${not empty k.buktiAntarPath}">
                          <button type="button" class="out btn-kecil"
                                  data-lightbox-src="${ctx}/bukti-antar?id=<c:out value='${k.idPengiriman}' />"
                                  data-lightbox-title="Bukti Pengiriman <c:out value='${k.pesanan.noInvoice}' />">Lihat Bukti Antar</button>
                        </c:if>
                        <form method="post" action="${ctx}/admin/kirim">
                          <input type="hidden" name="aksi" value="selesai">
                          <input type="hidden" name="idPesanan" value="<c:out value='${k.pesanan.idPesanan}' />">
                          <button type="submit" class="btn-kecil">Tandai Selesai</button>
                        </form>
                      </div>
                    </c:when>

                    <c:otherwise>
                      <p class="sub" style="margin:0;">Kurir bertugas: <b><c:out value="${empty k.kurir ? '-' : k.kurir.nama}" /></b> · Jadwal: <c:out value="${k.jadwalKirimFormatted}" /> · Estimasi tiba: <c:out value="${empty k.estimasiTibaInput ? '-' : k.estimasiTibaInput}" /> WIB</p>
                      <c:if test="${not empty k.alasanTolakBukti}">
                        <div class="verif-tolak-banner" style="margin-top:0.5rem;"><b>Bukti sebelumnya ditolak:</b> <span><c:out value="${k.alasanTolakBukti}" /> (menunggu unggah ulang kurir)</span></div>
                      </c:if>
                    </c:otherwise>
                  </c:choose>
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
