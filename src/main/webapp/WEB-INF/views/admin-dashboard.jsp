<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Dashboard Admin" />
<c:set var="extraCss" value="admin" />
<c:set var="activePage" value="dashboard" />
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
            <h1>Dashboard admin</h1>
            <p class="sub">Pantau performa pendapatan, antrean operasional harian, menu terlaris, dan distribusi status pesanan.</p>
          </div>
          <a class="btn kecil" href="${ctx}/admin/pesanan">Kelola semua pesanan</a>
        </div>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <div class="box stat" data-reveal>
          <a class="kpi k-hijau kpi-tautan" href="${ctx}/admin/pesanan">
            <div><small>Total pesanan</small><b><c:out value="${empty kpiTotalPesanan ? 0 : kpiTotalPesanan}" /></b></div>
          </a>
          <a class="kpi k-jingga kpi-tautan" href="${ctx}/admin/pesanan">
            <div><small>Menunggu tindakan</small><b><c:out value="${empty kpiMenungguTindakan ? 0 : kpiMenungguTindakan}" /></b></div>
          </a>
          <a class="kpi k-merah kpi-tautan" href="${ctx}/admin/laporan">
            <div><small>Pendapatan terverifikasi</small><b>Rp<fmt:formatNumber value="${empty kpiPendapatan ? 0 : kpiPendapatan}" type="number" maxFractionDigits="0" /></b></div>
          </a>
          <a class="kpi k-kuning kpi-tautan" href="${ctx}/admin/pelanggan">
            <div><small>Pelanggan aktif</small><b><c:out value="${empty kpiPelangganAktif ? 0 : kpiPelangganAktif}" /></b></div>
          </a>
        </div>

        <section class="dash-seksi" aria-labelledby="judul-antrean" data-reveal data-delay="50">
          <div class="dash-seksi-kepala">
            <h2 id="judul-antrean">Antrean prioritas hari ini</h2>
            <span class="dash-ket">Klik kartu untuk langsung memproses tahap terkait</span>
          </div>
          <div class="antrean-grid">
            <a class="antrean-kartu ant-jingga" href="${ctx}/admin/bayar">
              <div class="antrean-teks"><b>Verifikasi pembayaran</b><small>Bukti bayar menunggu dicek admin</small></div>
              <span class="antrean-angka"><c:out value="${empty antreBayar ? 0 : antreBayar}" /></span>
            </a>
            <a class="antrean-kartu ant-kuning" href="${ctx}/admin/produksi">
              <div class="antrean-teks"><b>Jadwal &amp; produksi dapur</b><small>Pesanan diterima untuk dimasak</small></div>
              <span class="antrean-angka"><c:out value="${empty antreProduksi ? 0 : antreProduksi}" /></span>
            </a>
            <a class="antrean-kartu ant-biru" href="${ctx}/admin/kirim">
              <div class="antrean-teks"><b>Pengiriman &amp; serah terima</b><small>Tugaskan kurir atau verifikasi bukti antar</small></div>
              <span class="antrean-angka"><c:out value="${empty antreKirim ? 0 : antreKirim}" /></span>
            </a>
            <a class="antrean-kartu ant-hijau" href="${ctx}/admin/pelanggan?status=nonaktif">
              <div class="antrean-teks"><b>Aktivasi pelanggan baru</b><small>Akun baru menunggu verifikasi admin</small></div>
              <span class="antrean-angka"><c:out value="${empty antrePelanggan ? 0 : antrePelanggan}" /></span>
            </a>
          </div>
        </section>

        <div class="dash-grid-2">
          <section class="box chart-card" aria-labelledby="judul-mingguan" data-reveal data-delay="90">
            <div class="chart-kepala">
              <div>
                <h2 id="judul-mingguan">Penjualan mingguan</h2>
                <p class="chart-sub">Akumulasi omzet pesanan terverifikasi per hari (7 hari terakhir)</p>
              </div>
              <a class="dash-tautan" href="${ctx}/admin/laporan">Lihat laporan</a>
            </div>
            <c:choose>
              <c:when test="${empty penjualanMingguan}">
                <div class="kosong">Belum ada data penjualan mingguan.</div>
              </c:when>
              <c:otherwise>
                <div class="laris-daftar">
                  <c:forEach var="entry" items="${penjualanMingguan}">
                    <div class="laris-baris">
                      <div class="laris-kepala">
                        <b><c:out value="${entry.key}" /></b>
                        <b>Rp<fmt:formatNumber value="${entry.value}" type="number" maxFractionDigits="0" /></b>
                      </div>
                    </div>
                  </c:forEach>
                </div>
              </c:otherwise>
            </c:choose>
          </section>

          <section class="box chart-card" aria-labelledby="judul-bulanan" data-reveal data-delay="120">
            <div class="chart-kepala">
              <div>
                <h2 id="judul-bulanan">Transaksi bulanan</h2>
                <p class="chart-sub">Jumlah transaksi satu bulan terakhir per status</p>
              </div>
              <a class="dash-tautan" href="${ctx}/admin/pesanan">Lihat detail</a>
            </div>
            <c:choose>
              <c:when test="${empty transaksiBulanan}">
                <div class="kosong">Belum ada data transaksi bulanan.</div>
              </c:when>
              <c:otherwise>
                <div class="laris-daftar">
                  <c:forEach var="entry" items="${transaksiBulanan}">
                    <div class="laris-baris">
                      <div class="laris-kepala">
                        <b><c:out value="${entry.key}" /></b>
                        <span class="kp-qty-pil"><c:out value="${entry.value}" /> pesanan</span>
                      </div>
                    </div>
                  </c:forEach>
                </div>
              </c:otherwise>
            </c:choose>
          </section>
        </div>

        <section class="box chart-card dash-terbaru-card" aria-labelledby="judul-terbaru" data-reveal data-delay="160">
          <div class="chart-kepala">
            <div>
              <h2 id="judul-terbaru">Pesanan terbaru</h2>
              <p class="chart-sub">Pesanan terakhir yang masuk ke sistem</p>
            </div>
            <a class="dash-tautan" href="${ctx}/admin/pesanan">Semua pesanan &rarr;</a>
          </div>
          <c:choose>
            <c:when test="${empty pesananTerbaru}">
              <div class="kosong">Belum ada pesanan yang masuk.</div>
            </c:when>
            <c:otherwise>
              <div class="dash-pesanan-daftar">
                <c:forEach var="p" items="${pesananTerbaru}">
                  <article class="dash-pesanan-item">
                    <div class="dash-pesanan-kiri">
                      <div class="dash-pesanan-atas">
                        <span class="kp-invoice"><c:out value="${p.noInvoice}" /></span>
                        <b><c:out value="${p.pelanggan.nama}" /></b>
                        <span class="lencana st-tunggu"><c:out value="${p.status}" /></span>
                      </div>
                      <div class="dash-pesanan-meta">
                        <span class="aturan-pil"><c:out value="${p.caraSerah}" /></span>
                        <span class="aturan-pil"><c:out value="${p.tglButuh}" /></span>
                      </div>
                    </div>
                    <div class="dash-pesanan-kanan">
                      <b class="dash-pesanan-total">Rp<fmt:formatNumber value="${p.totalHarga}" type="number" maxFractionDigits="0" /></b>
                      <a class="btn out btn-kecil" href="${ctx}/admin/pesanan?q=${fn:escapeXml(p.noInvoice)}">Detail</a>
                    </div>
                  </article>
                </c:forEach>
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
