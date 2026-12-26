<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Laporan Penjualan" />
<c:set var="extraCss" value="admin" />
<c:set var="activePage" value="laporan" />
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
        <div class="lap-kop-cetak">
          <div class="inv-brand">
            <img class="inv-logo" src="${ctx}/img/brand/hanania-logo.png" alt="Hanania Food" width="900" height="315">
            <p class="inv-kontak">Jl. Gubeng Kertajaya VII No. 24, Surabaya · WhatsApp 0812-3456-7890 · halo@hanania-food.id</p>
          </div>
          <div class="inv-kode-blok">
            <small>LAPORAN PENJUALAN RESMI</small>
            <h2>Hanania Food Catering</h2>
            <span><c:out value="${empty judulLaporan ? 'Periode Laporan' : judulLaporan}" /></span>
          </div>
        </div>

        <div class="kepala no-print">
          <div>
            <h1>Laporan penjualan</h1>
            <p class="sub">Analisis omzet, kontribusi menu, metode bayar, ekspor CSV, dan cetak laporan periode.</p>
          </div>
          <div class="row">
            <a class="btn out btn-kecil" href="${ctx}/admin/laporan?export=csv&amp;periode=${fn:escapeXml(periode)}&amp;dari=${fn:escapeXml(dari)}&amp;sampai=${fn:escapeXml(sampai)}">Ekspor CSV</a>
            <button type="button" class="btn-kecil" data-print>Cetak / Simpan PDF</button>
          </div>
        </div>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <form class="bar toolbar-kolom no-print" method="get" action="${ctx}/admin/laporan">
          <div class="lap-preset-grup" role="group" aria-label="Preset periode">
            <a class="preset-btn" href="${ctx}/admin/laporan?periode=harian" aria-pressed="${periode eq 'harian'}">Harian</a>
            <a class="preset-btn" href="${ctx}/admin/laporan?periode=mingguan" aria-pressed="${periode eq 'mingguan'}">Mingguan</a>
            <a class="preset-btn" href="${ctx}/admin/laporan?periode=bulanan" aria-pressed="${empty periode or periode eq 'bulanan'}">Bulanan</a>
            <a class="preset-btn" href="${ctx}/admin/laporan?periode=kustom" aria-pressed="${periode eq 'kustom'}">Kustom</a>
          </div>
          <div class="lap-filter-grid">
            <input type="hidden" name="periode" value="${fn:escapeXml(empty periode ? 'kustom' : periode)}">
            <label>Dari tanggal <input type="date" name="dari" value="<c:out value='${dari}' />"></label>
            <label>Sampai tanggal <input type="date" name="sampai" value="<c:out value='${sampai}' />"></label>
            <label>Status pesanan
              <select name="status">
                <option value="selesai" <c:if test="${statusFilter eq 'selesai'}">selected</c:if>>Hanya Selesai</option>
                <option value="terverifikasi" <c:if test="${statusFilter eq 'terverifikasi'}">selected</c:if>>Semua Terverifikasi</option>
              </select>
            </label>
            <label>Metode pembayaran
              <select name="metode">
                <option value="">Semua Metode</option>
                <option value="Transfer BCA" <c:if test="${metodeFilter eq 'Transfer BCA'}">selected</c:if>>Transfer BCA</option>
                <option value="QRIS" <c:if test="${metodeFilter eq 'QRIS'}">selected</c:if>>QRIS</option>
              </select>
            </label>
          </div>
          <button type="submit" class="btn-kecil">Terapkan filter</button>
        </form>

        <div class="box stat" data-reveal>
          <div class="kpi k-hijau"><div><small>Total pendapatan</small><b>Rp<fmt:formatNumber value="${empty totalPenjualan ? 0 : totalPenjualan}" type="number" maxFractionDigits="0" /></b></div></div>
          <div class="kpi k-kuning"><div><small>Jumlah pesanan</small><b><c:out value="${empty jumlahPesanan ? 0 : jumlahPesanan}" /></b></div></div>
          <div class="kpi k-jingga"><div><small>Total porsi terjual</small><b><c:out value="${empty totalPorsi ? 0 : totalPorsi}" /></b></div></div>
          <div class="kpi k-merah"><div><small>Rata-rata transaksi</small><b>Rp<fmt:formatNumber value="${empty rataRata ? 0 : rataRata}" type="number" maxFractionDigits="0" /></b></div></div>
        </div>

        <section class="box chart-card" aria-labelledby="judul-lap-rincian" data-reveal data-delay="90">
          <div class="chart-kepala">
            <div>
              <h2 id="judul-lap-rincian">Rincian transaksi</h2>
              <p class="chart-sub"><c:out value="${empty judulLaporan ? 'Rekap pesanan selesai' : judulLaporan}" /></p>
            </div>
          </div>
          <c:choose>
            <c:when test="${empty daftarTransaksi}">
              <div class="kosong">Belum ada transaksi yang sesuai dengan filter laporan.</div>
            </c:when>
            <c:otherwise>
              <div class="scroll tabel-kartu">
                <table>
                  <thead>
                    <tr>
                      <th>Invoice</th>
                      <th>Tanggal</th>
                      <th>Pelanggan</th>
                      <th>Cara Serah</th>
                      <th>Status</th>
                      <th>Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    <c:forEach var="t" items="${daftarTransaksi}">
                      <tr>
                        <td data-label="Invoice"><span class="kp-invoice"><c:out value="${t.noInvoice}" /></span></td>
                        <td data-label="Tanggal"><c:out value="${t.tglButuh}" /></td>
                        <td data-label="Pelanggan"><b><c:out value="${t.pelanggan.nama}" /></b></td>
                        <td data-label="Cara Serah"><c:out value="${t.caraSerah}" /></td>
                        <td data-label="Status"><span class="lencana st-selesai"><c:out value="${t.status}" /></span></td>
                        <td data-label="Total"><b>Rp<fmt:formatNumber value="${t.totalHarga}" type="number" maxFractionDigits="0" /></b></td>
                      </tr>
                    </c:forEach>
                  </tbody>
                  <tfoot>
                    <tr>
                      <th colspan="5">Total (<c:out value="${jumlahPesanan}" /> pesanan)</th>
                      <th>Rp<fmt:formatNumber value="${totalPenjualan}" type="number" maxFractionDigits="0" /></th>
                    </tr>
                  </tfoot>
                </table>
              </div>
            </c:otherwise>
          </c:choose>
        </section>
      </div>
    </section>
  </main>

  <%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
