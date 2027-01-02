<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Tugas Antar Kurir" />
<c:set var="extraCss" value="keranjang" />
<c:set var="activeNav" value="kurir" />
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
            <h1>Tugas antar kurir</h1>
            <p class="sub">
              <c:out value="${sessionScope.penggunaAktif.nama}" />
              <c:if test="${sessionScope.penggunaAktif.role eq 'kurir'}">
                · Kendaraan: <c:out value="${sessionScope.penggunaAktif.kendaraan}" />
              </c:if>
            </p>
          </div>
        </div>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <div class="kurir-kpi-grid">
          <div class="kpi k-jingga"><div><small>Tugas aktif</small><b><c:out value="${empty countAktif ? 0 : countAktif}" /></b></div></div>
          <div class="kpi k-kuning"><div><small>Menunggu cek admin</small><b><c:out value="${empty countMenunggu ? 0 : countMenunggu}" /></b></div></div>
          <div class="kpi k-hijau"><div><small>Selesai antar</small><b><c:out value="${empty countSelesai ? 0 : countSelesai}" /></b></div></div>
        </div>

        <div class="chip-bar" role="group" aria-label="Filter tugas kurir">
          <a class="chip" href="${ctx}/kurir?tab=aktif" aria-pressed="${empty tabAktif or tabAktif eq 'aktif'}">Aktif</a>
          <a class="chip" href="${ctx}/kurir?tab=menunggu" aria-pressed="${tabAktif eq 'menunggu'}">Menunggu Cek</a>
          <a class="chip" href="${ctx}/kurir?tab=riwayat" aria-pressed="${tabAktif eq 'riwayat'}">Riwayat</a>
        </div>

        <c:choose>
          <c:when test="${empty daftarTugas}">
            <div class="kosong kosong-pesanan">
              <img src="${ctx}/img/brand/stiker-tudung-saji.png" alt="Ilustrasi pengantaran Hanania Food" width="110" height="110">
              <h2>Belum ada tugas antar</h2>
              <p>Tugas baru akan muncul di sini saat admin menugaskanmu mengantar pesanan.</p>
            </div>
          </c:when>
          <c:otherwise>
            <c:forEach var="t" items="${daftarTugas}">
              <article class="box pesanan kurir-tugas-kartu">
                <header class="kp-kepala">
                  <div class="kp-identitas">
                    <div class="kp-invoice-baris">
                      <span class="kp-invoice"><c:out value="${t.pesanan.noInvoice}" /></span>
                      <span class="kp-tanggal-pesan"><c:out value="${t.jadwalKirimFormatted}" /> · Est. <c:out value="${empty t.estimasiTibaInput ? '-' : t.estimasiTibaInput}" /> WIB</span>
                    </div>
                    <strong class="kp-pelanggan"><c:out value="${t.pesanan.pelanggan.nama}" /></strong>
                  </div>
                  <span class="lencana ${t.statusKirim eq 'Selesai' or t.statusKirim eq 'Terkirim' ? 'st-selesai' : 'st-jalan'}"><c:out value="${t.statusKirim}" /></span>
                </header>

                <c:if test="${not empty t.pesanan.detail}">
                  <div class="kp-daftar-item">
                    <c:forEach var="d" items="${t.pesanan.detail}">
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

                <div class="kurir-pelanggan-box">
                  <div class="kurir-alamat">
                    <small>Alamat tujuan</small>
                    <b><c:out value="${t.pesanan.alamatKirim}" /></b>
                    <span>Telp: <c:out value="${t.pesanan.noTelpPenerima}" /></span>
                    <c:if test="${not empty t.catatanKirim}">
                      <span>Catatan admin: <c:out value="${t.catatanKirim}" /></span>
                    </c:if>
                  </div>
                  <div class="kurir-aksi-cepat">
                    <c:if test="${not empty t.noTelpWa}">
                      <c:url var="waKurirUrl" value="https://wa.me/${t.noTelpWa}">
                        <c:param name="text" value="Halo ${t.pesanan.pelanggan.nama}, saya kurir Hanania Food sedang mengantar pesanan ${t.pesanan.noInvoice}." />
                      </c:url>
                      <a class="btn out btn-kecil" href="${fn:escapeXml(waKurirUrl)}" target="_blank" rel="noopener">WhatsApp Pelanggan</a>
                    </c:if>
                    <c:url var="mapsUrl" value="https://www.google.com/maps/search/">
                      <c:param name="api" value="1" />
                      <c:param name="query" value="${t.pesanan.alamatKirim}" />
                    </c:url>
                    <a class="btn out btn-kecil" href="${fn:escapeXml(mapsUrl)}" target="_blank" rel="noopener">Buka Maps</a>
                  </div>
                </div>

                <div class="kp-aksi">
                  <c:if test="${not empty t.alasanTolakBukti}">
                    <div class="bayar-tolak-banner" role="alert">
                      <div>
                        <b>Admin meminta unggah ulang bukti antar</b>
                        <p><c:out value="${t.alasanTolakBukti}" /></p>
                      </div>
                    </div>
                  </c:if>

                  <c:if test="${t.bisaUnggahBukti}">
                    <form class="kurir-estimasi-form" method="post" action="${ctx}/kurir">
                      <input type="hidden" name="aksi" value="estimasi">
                      <input type="hidden" name="idPengiriman" value="<c:out value='${t.idPengiriman}' />">
                      <label>Estimasi tiba (WIB)
                        <input type="time" name="estimasiTiba" value="<c:out value='${t.estimasiTibaInput}' />" required>
                      </label>
                      <button type="submit" class="out btn-kecil">Perbarui estimasi</button>
                    </form>
                  </c:if>

                  <c:if test="${not empty t.buktiAntarPath}">
                    <button type="button" class="out btn-kecil"
                            data-lightbox-src="${ctx}/bukti-antar?id=<c:out value='${t.idPengiriman}' />"
                            data-lightbox-title="Bukti Pengiriman <c:out value='${t.pesanan.noInvoice}' />">Lihat Bukti Terunggah</button>
                  </c:if>

                  <c:if test="${t.bisaUnggahBukti}">
                    <form class="kurir-upload-box" method="post" action="${ctx}/kurir" enctype="multipart/form-data">
                      <input type="hidden" name="aksi" value="upload_bukti">
                      <input type="hidden" name="idPengiriman" value="<c:out value='${t.idPengiriman}' />">
                      <div class="dropzone" data-compress-upload data-max-dim="1080">
                        <input type="file" name="buktiAntar" accept="image/*" capture="environment" hidden required>
                        <div class="dropzone-kosong">
                          <b>Ambil atau pilih foto bukti pengiriman</b>
                          <small>Foto serah terima di lokasi tujuan (otomatis dikompresi)</small>
                          <button type="button" class="out btn-kecil" data-pick-file>Pilih / Ambil Foto</button>
                        </div>
                        <div class="dropzone-pratinjau" hidden>
                          <img class="dropzone-preview-img" alt="Pratinjau bukti pengiriman">
                          <div class="dropzone-meta">
                            <div><b class="dropzone-preview-name"></b><small>Siap dikirim ke admin</small></div>
                            <button type="button" class="out btn-kecil" data-pick-file>Ganti foto</button>
                          </div>
                        </div>
                      </div>
                      <label>Catatan serah terima (opsional)
                        <input type="text" name="catatanSerahTerima" maxlength="140" value="<c:out value='${t.catatanSerahTerima}' />" placeholder="Contoh: diterima oleh Ibu Rina di resepsionis">
                      </label>
                      <button type="submit" class="kurir-submit-btn">Kirim Bukti Pengiriman</button>
                    </form>
                  </c:if>
                  <c:if test="${t.terverifikasi}">
                    <p class="sub" style="margin:0;">Bukti antar terverifikasi pada <c:out value="${t.tglVerifikasiAntarFormatted}" />.</p>
                  </c:if>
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
