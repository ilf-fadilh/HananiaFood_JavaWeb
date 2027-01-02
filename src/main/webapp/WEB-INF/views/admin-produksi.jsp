<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Produksi &amp; Pengemasan" />
<c:set var="extraCss" value="admin" />
<c:set var="activePage" value="produksi" />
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
            <h1>Produksi dan pengemasan</h1>
            <p class="sub">Pantau volume masak dapur, jadwalkan produksi, dan tandai pesanan saat siap dikirim atau diambil.</p>
          </div>
          <a class="btn out kecil" href="${ctx}/admin/kirim">Ke halaman pengiriman</a>
        </div>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <section class="box rekap-dapur-card" aria-labelledby="judul-rekap-dapur">
          <div class="rekap-dapur-kepala">
            <div>
              <h2 id="judul-rekap-dapur">Rekap kebutuhan dapur</h2>
              <p class="chart-sub">Ringkasan total porsi dari pesanan berstatus Diterima dan Diproses.</p>
            </div>
          </div>
          <c:choose>
            <c:when test="${empty rekapDapur}">
              <p class="rekap-kosong">Tidak ada antrean masak aktif saat ini.</p>
            </c:when>
            <c:otherwise>
              <div class="rekap-dapur-grid">
                <c:forEach var="r" items="${rekapDapur}">
                  <div class="rekap-item">
                    <div class="rekap-item-info"><b><c:out value="${r.key}" /></b></div>
                    <span class="rekap-item-jml"><c:out value="${r.value}" /> porsi</span>
                  </div>
                </c:forEach>
              </div>
            </c:otherwise>
          </c:choose>
        </section>

        <form class="bar toolbar-kolom" method="get" action="${ctx}/admin/produksi">
          <label class="cari">Cari invoice, pelanggan, atau menu
            <input type="search" name="q" value="<c:out value='${keyword}' />" placeholder="Misalnya INV-0001, Budi, atau Nasi Box">
          </label>
          <input type="hidden" name="status" value="<c:out value='${statusFilter}' />">
          <div class="chip-grup chip-bar-scroll" role="group" aria-label="Filter status produksi">
            <c:url var="urlProdSemua" value="/admin/produksi">
              <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
            </c:url>
            <a class="chip" href="${fn:escapeXml(urlProdSemua)}" aria-pressed="${empty statusFilter}">Semua</a>
            <c:forEach var="st" items="${daftarStatusProduksi}">
              <c:url var="urlProdSt" value="/admin/produksi">
                <c:param name="status" value="${st}" />
                <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
              </c:url>
              <a class="chip" href="${fn:escapeXml(urlProdSt)}" aria-pressed="${statusFilter eq st}"><c:out value="${st}" /></a>
            </c:forEach>
          </div>
        </form>

        <c:choose>
          <c:when test="${empty daftarProduksi}">
            <div class="kosong">Belum ada pesanan terverifikasi yang masuk ke antrean produksi.</div>
          </c:when>
          <c:otherwise>
            <c:forEach var="pr" items="${daftarProduksi}">
              <article class="box pesanan">
                <header class="kp-kepala">
                  <div class="kp-identitas">
                    <div class="kp-invoice-baris">
                      <span class="kp-invoice"><c:out value="${pr.pesanan.noInvoice}" /></span>
                      <span class="kp-tanggal-pesan">Butuh <c:out value="${pr.pesanan.tglButuhFormatted}" /> <c:out value="${pr.pesanan.jamButuhFormatted}" /></span>
                    </div>
                    <strong class="kp-pelanggan"><c:out value="${pr.pesanan.pelanggan.nama}" /> · <c:out value="${pr.pesanan.caraSerah}" /></strong>
                  </div>
                  <span class="lencana ${pr.selesai ? 'st-selesai' : 'st-olah'}"><c:out value="${pr.statusProduksi}" /></span>
                </header>

                <c:if test="${not empty pr.pesanan.detail}">
                  <div class="kp-daftar-item">
                    <c:forEach var="d" items="${pr.pesanan.detail}">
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
                    <c:when test="${pr.pesanan.status eq 'Diterima'}">
                      <form class="prod-form-panel" method="post" action="${ctx}/admin/produksi">
                        <input type="hidden" name="aksi" value="mulai">
                        <input type="hidden" name="idPesanan" value="<c:out value='${pr.pesanan.idPesanan}' />">
                        <div class="prod-form-grid">
                          <label>Tanggal produksi
                            <input type="date" name="jadwalProduksi" value="<c:out value='${empty pr.jadwalProduksiInput ? pr.pesanan.tglButuh : pr.jadwalProduksiInput}' />" required>
                          </label>
                          <label>Jam mulai masak
                            <c:set var="jamMulaiVal" value="${empty pr.jamMulaiInput ? '06:00' : pr.jamMulaiInput}" />
                            <input type="time" name="jamMulai" value="${fn:escapeXml(jamMulaiVal)}">
                          </label>
                          <label>Estimasi selesai
                            <c:set var="estSelesaiVal" value="${empty pr.estimasiSelesaiInput ? '08:30' : pr.estimasiSelesaiInput}" />
                            <input type="time" name="estimasiSelesai" value="${fn:escapeXml(estSelesaiVal)}">
                          </label>
                          <label class="prod-span-full">Catatan dapur (opsional)
                            <input type="text" name="catatanHasil" maxlength="160" value="<c:out value='${pr.catatanHasil}' />" placeholder="Contoh: tingkat pedas sedang, kemasan dipisah">
                          </label>
                        </div>
                        <button type="submit" class="btn-kecil">Mulai Produksi</button>
                      </form>
                    </c:when>
                    <c:when test="${pr.pesanan.status eq 'Diproses'}">
                      <form class="prod-form-panel" method="post" action="${ctx}/admin/produksi">
                        <input type="hidden" name="aksi" value="selesai">
                        <input type="hidden" name="idProduksi" value="<c:out value='${pr.idProduksi}' />">
                        <input type="hidden" name="idPesanan" value="<c:out value='${pr.pesanan.idPesanan}' />">
                        <p class="co-catatan-kecil">Jadwal: <c:out value="${pr.jadwalProduksiFormatted}" /> (<c:out value="${empty pr.jamMulaiInput ? '-' : pr.jamMulaiInput}" /> – <c:out value="${empty pr.estimasiSelesaiInput ? '-' : pr.estimasiSelesaiInput}" /> WIB)</p>
                        <label>Catatan hasil pengemasan (opsional)
                          <input type="text" name="catatanHasil" maxlength="160" value="<c:out value='${pr.catatanHasil}' />" placeholder="Contoh: sudah dicek lengkap &amp; tersegel">
                        </label>
                        <button type="submit" class="btn-kecil">
                          <c:out value="${pr.pesanan.caraSerah eq 'Ambil' ? 'Tandai Siap Diambil' : 'Tandai Siap Dikirim'}" />
                        </button>
                      </form>
                    </c:when>
                    <c:when test="${pr.pesanan.status eq 'Siap Diambil'}">
                      <form class="prod-form-panel" method="post" action="${ctx}/admin/produksi">
                        <input type="hidden" name="aksi" value="sudah_diambil">
                        <input type="hidden" name="idPesanan" value="<c:out value='${pr.pesanan.idPesanan}' />">
                        <button type="submit" class="btn-kecil">Tandai Sudah Diambil (Selesai)</button>
                      </form>
                    </c:when>
                    <c:when test="${pr.pesanan.status eq 'Siap Dikirim'}">
                      <a class="btn btn-kecil" href="${ctx}/admin/kirim">Tugaskan Kurir di Pengiriman</a>
                    </c:when>
                    <c:otherwise>
                      <p class="sub" style="margin:0;">Status pesanan: <b><c:out value="${pr.pesanan.status}" /></b> · Selesai dikemas: <c:out value="${pr.tglSelesaiFormatted}" /></p>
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
