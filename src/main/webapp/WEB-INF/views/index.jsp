<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Beranda" />
<c:set var="extraCss" value="beranda" />
<c:set var="activeNav" value="index" />
<!DOCTYPE html>
<html lang="id" data-type="service" data-radius="soft" data-buttons="solid">
<head>
  <%@ include file="/WEB-INF/views/layout/head.jspf" %>
</head>
<body>
  <%@ include file="/WEB-INF/views/layout/navbar.jspf" %>

  <main id="utama">
    <section class="hero" data-enter>
      <div class="hero-carousel" aria-hidden="true">
        <div class="hero-slide aktif" data-caption="Hidangan catering hangat siap diantar">
          <img id="foto-hero" src="${ctx}/img/menu/hero-catering.jpeg" alt="Hidangan catering siap diantar" width="1600" height="900">
        </div>
        <div class="hero-slide" data-caption="Nasi Box Ayam Bakar favorit rapat">
          <img src="${ctx}/img/menu/nasi-box-ayam-bakar.jpg" alt="Nasi Box Ayam Bakar" width="1000" height="666" loading="lazy">
        </div>
        <div class="hero-slide" data-caption="Nasi Kuning Komplit untuk syukuran">
          <img src="${ctx}/img/menu/nasi-kuning-komplit.jpg" alt="Nasi Kuning Komplit" width="720" height="900" loading="lazy">
        </div>
        <div class="hero-slide" data-caption="Paket Rapat hemat lengkap dengan snack">
          <img src="${ctx}/img/menu/paket-rapat.jpg" alt="Paket Rapat" width="800" height="600" loading="lazy">
        </div>
      </div>
      <div class="wrap">
        <div class="hero-teks">
          <h1>Catering nasi box untuk rapat, arisan, dan hajatan</h1>
          <p>Pilih nasi box, snack, minuman, atau paket. Kami mulai memasak setelah pembayaranmu diverifikasi.</p>
          <p class="fakta">
            <span><b>Mulai <c:out value="${empty hargaMulai ? 'Rp22.000' : hargaMulai}" /></b> per nasi box</span>
            <span><b>Pesanan minimal H-1</b></span>
          </p>
          <div class="aksi-hero">
            <a class="btn" href="#menu">Lihat menu</a>
            <a class="btn out" href="#cara">Baca cara memesan</a>
          </div>
        </div>
        <div class="hero-kontrol">
          <span class="hero-caption" id="hero-caption">Hidangan catering hangat siap diantar</span>
          <div class="hero-dots" id="hero-dots" role="tablist" aria-label="Pilih foto hidangan">
            <button type="button" class="hero-dot aktif" data-slide="0" role="tab" aria-selected="true" aria-label="Slide 1"></button>
            <button type="button" class="hero-dot" data-slide="1" role="tab" aria-selected="false" aria-label="Slide 2"></button>
            <button type="button" class="hero-dot" data-slide="2" role="tab" aria-selected="false" aria-label="Slide 3"></button>
            <button type="button" class="hero-dot" data-slide="3" role="tab" aria-selected="false" aria-label="Slide 4"></button>
          </div>
        </div>
      </div>
    </section>

    <section class="seksi" id="menu">
      <div class="wrap">
        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>
        <h2>Menu nasi box, snack, minuman, dan paket</h2>
        <form class="bar katalog-bar" method="get" action="${ctx}/index#menu">
          <label class="cari">Cari menu
            <input id="cari" name="q" type="search" value="<c:out value='${keyword}' />" placeholder="Misalnya ayam bakar, risoles, atau paket" autocomplete="off">
          </label>
          <input type="hidden" name="kategori" value="<c:out value='${kategoriAktif}' />">
          <div class="kat-grup" id="kat-chip" role="group" aria-label="Filter kategori">
            <c:url var="urlSemuaKat" value="/index">
              <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
            </c:url>
            <a class="kat-chip" href="${fn:escapeXml(urlSemuaKat)}#menu" aria-pressed="${empty kategoriAktif}">Semua</a>
            <c:forEach var="kat" items="${daftarKategori}">
              <c:url var="urlKat" value="/index">
                <c:param name="kategori" value="${kat.namaKategori}" />
                <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}" /></c:if>
              </c:url>
              <a class="kat-chip" href="${fn:escapeXml(urlKat)}#menu" aria-pressed="${kategoriAktif eq kat.namaKategori}"><c:out value="${kat.namaKategori}" /></a>
            </c:forEach>
          </div>
        </form>

        <c:choose>
          <c:when test="${empty daftarMenu}">
            <div class="kosong">Menu tidak ditemukan atau belum dimuat dari server.</div>
          </c:when>
          <c:otherwise>
            <div class="grid-menu">
              <c:forEach var="m" items="${daftarMenu}">
                <c:choose>
                  <c:when test="${m.fotoUploaded}">
                    <c:url var="fotoUrl" value="/media/menu"><c:param name="file" value="${m.fotoPath}" /></c:url>
                  </c:when>
                  <c:otherwise>
                    <c:set var="fotoUrl" value="${ctx}/img/menu/${empty m.fotoPath ? 'paket-rapat.jpg' : m.fotoPath}" />
                  </c:otherwise>
                </c:choose>
                <article class="kartu-menu">
                  <div class="foto ${fn:escapeXml(m.kategori.namaKategori)}">
                    <span class="kartu-kat"><c:out value="${m.kategori.namaKategori}" /></span>
                    <img src="${fn:escapeXml(fotoUrl)}"
                         alt="<c:out value='${m.nama}' />"
                         width="800" height="600" loading="lazy"
                         data-kat="<c:out value='${m.kategori.namaKategori}' />">
                  </div>
                  <div class="isi">
                    <h3><c:out value="${m.nama}" /></h3>
                    <p class="kartu-desk"><c:out value="${m.deskripsi}" /></p>
                    <div class="kartu-meta-bar">
                      <span class="kartu-meta"><c:out value="${m.infoDetail}" /></span>
                    </div>
                    <div class="bawah">
                      <div class="hrg-grup">
                        <c:if test="${m.jenisMenu eq 'paket' and m.diskonPersen gt 0}">
                          <small class="hrg-coret" style="display:block;text-decoration:line-through;opacity:0.65;font-size:0.8em;">Rp<fmt:formatNumber value="${m.hargaSebelumDiskon}" type="number" maxFractionDigits="0" /></small>
                        </c:if>
                        <span class="hrg">Rp<fmt:formatNumber value="${m.hargaTampil}" type="number" maxFractionDigits="0" /></span>
                      </div>
                      <form method="post" action="${ctx}/keranjang">
                        <input type="hidden" name="aksi" value="tambah">
                        <input type="hidden" name="idMenu" value="<c:out value='${m.idMenu}' />">
                        <input type="hidden" name="jumlah" value="1">
                        <input type="hidden" name="redirect" value="index">
                        <button type="submit" class="kecil btn-tambah" <c:if test="${not m.bisaDipesan}">disabled</c:if>>
                          <c:out value="${m.bisaDipesan ? '+ Keranjang' : 'Stok habis'}" />
                        </button>
                      </form>
                    </div>
                  </div>
                </article>
              </c:forEach>
            </div>
          </c:otherwise>
        </c:choose>
      </div>
    </section>

    <section class="seksi" id="cara">
      <div class="wrap">
        <h2 data-reveal>Empat langkah dari pesanan sampai antaran</h2>
        <ol class="langkah">
          <li data-reveal data-delay="0"><span class="no" aria-hidden="true">1</span>
            <h3>Pilih menu</h3>
            <p>Tambahkan nasi box, snack, minuman, atau paket ke keranjang.</p>
          </li>
          <li data-reveal data-delay="80"><span class="no" aria-hidden="true">2</span>
            <h3>Bayar dan unggah bukti</h3>
            <p>Bayar lewat transfer bank atau QRIS, lalu unggah bukti pembayaran.</p>
          </li>
          <li data-reveal data-delay="160"><span class="no" aria-hidden="true">3</span>
            <h3>Kami masak</h3>
            <p>Dapur mulai memasak setelah admin memverifikasi pembayaranmu.</p>
          </li>
          <li data-reveal data-delay="240"><span class="no" aria-hidden="true">4</span>
            <h3>Kurir mengantar</h3>
            <p>Kurir kami mengantar pesanan ke alamatmu sesuai jadwal.</p>
          </li>
        </ol>
      </div>
    </section>

    <section class="seksi" id="alasan">
      <div class="wrap">
        <h2 data-reveal>Alasan memesan di Hanania Food</h2>
        <div class="alasan">
          <article class="alasan-antar" tabindex="0" data-reveal data-delay="0">
            <div class="ikon ikon-panggung">
              <span class="angin" aria-hidden="true"><span></span><span></span><span></span></span>
              <img src="${ctx}/img/brand/ikon-antar.svg" alt="Ilustrasi kurir mengantar pesanan catering" width="260" height="244" loading="lazy">
              <span class="jalan-garis" aria-hidden="true"></span>
            </div>
            <h3>Antaran tepat waktu</h3>
            <p>Pesanan dijadwalkan admin dan diantar langsung oleh kurir kami sampai ke alamatmu.</p>
          </article>
          <article class="alasan-segar" tabindex="0" data-reveal data-delay="90">
            <div class="ikon ikon-panggung">
              <span class="uap-wadah" aria-hidden="true"><span class="uap u1"></span><span class="uap u2"></span><span class="uap u3"></span></span>
              <img src="${ctx}/img/brand/ikon-segar.svg" alt="Ilustrasi masakan dimasak segar" width="260" height="244" loading="lazy">
              <span class="panci-bara" aria-hidden="true"></span>
            </div>
            <h3>Masakan selalu segar</h3>
            <p>Dimasak setelah pembayaran diverifikasi, jadi makanan tiba dalam keadaan hangat dan segar.</p>
          </article>
          <article class="alasan-acara" tabindex="0" data-reveal data-delay="180">
            <div class="ikon ikon-panggung">
              <span class="konfeti-wadah" aria-hidden="true">
                <span class="konfeti k1"></span><span class="konfeti k2"></span><span class="konfeti k3"></span><span class="konfeti k4"></span>
                <span class="konfeti k5"></span><span class="konfeti k6"></span><span class="konfeti k7"></span><span class="konfeti k8"></span>
              </span>
              <img src="${ctx}/img/brand/ikon-acara.svg" alt="Ilustrasi hidangan untuk berbagai acara" width="260" height="244" loading="lazy">
            </div>
            <h3>Siap segala acara</h3>
            <p>Rapat kantor, arisan, sampai hajatan. Tersedia nasi box, snack, minuman, dan paket hemat.</p>
          </article>
        </div>
      </div>
    </section>
  </main>

  <%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
