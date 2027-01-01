<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Checkout" />
<c:set var="extraCss" value="keranjang" />
<c:set var="activeNav" value="keranjang" />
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
        <a class="tautan-balik" href="${ctx}/keranjang">&larr; Kembali ke keranjang</a>
        <h1>Checkout pesanan</h1>
        <p class="sub">Lengkapi jadwal acara, penerimaan, dan metode pembayaran sebelum melanjutkan ke unggah bukti bayar.</p>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <form class="dua checkout-grid" method="post" action="${ctx}/checkout">
          <div class="box checkout-form-box" data-reveal>
            <div class="co-seksi">
              <h2>1. Metode penerimaan</h2>
              <div class="opsi-kartu-grup" role="radiogroup" aria-label="Cara terima pesanan">
                <label class="opsi-kartu">
                  <input type="radio" name="caraSerah" value="Antar" checked>
                  <span>
                    <b>Diantar kurir</b>
                    <small>Pesanan dikirim ke alamat acara sesuai jadwal.</small>
                  </span>
                </label>
                <label class="opsi-kartu">
                  <input type="radio" name="caraSerah" value="Ambil">
                  <span>
                    <b>Ambil sendiri di dapur</b>
                    <small>Ambil langsung di dapur Hanania setelah status siap.</small>
                  </span>
                </label>
              </div>

              <div class="co-info-box" id="info-ambil" hidden>
                <strong>Alamat dapur Hanania Food:</strong>
                <span>Jl. Gubeng Kertajaya VII No. 24, Kertajaya, Kec. Gubeng, Surabaya, Jawa Timur 60282</span>
                <small>Pengambilan dilakukan setelah status pesanan menjadi Siap Diambil.</small>
              </div>

              <div class="co-field-grid">
                <label>Nomor WhatsApp / Telepon penerima
                  <input id="no-telp" name="noTelpPenerima" type="tel" autocomplete="tel"
                         value="<c:out value='${sessionScope.penggunaAktif.noTelp}' />"
                         placeholder="081234567890" minlength="8" required>
                </label>
                <label id="wrap-alamat" class="co-span-full">Alamat pengiriman lengkap
                  <textarea id="alamat" name="alamatKirim" rows="2" autocomplete="street-address"
                            placeholder="Nama jalan, nomor rumah/gedung, patokan, kecamatan, kota" required><c:out value="${sessionScope.penggunaAktif.role eq 'pelanggan' ? sessionScope.penggunaAktif.alamat : ''}" /></textarea>
                </label>
              </div>
            </div>

            <div class="co-seksi">
              <h2>2. Jadwal dibutuhkan</h2>
              <div class="co-field-grid">
                <label>Tanggal acara / kirim
                  <input type="date" id="tgl" name="tglButuh" min="<c:out value='${tglMinimal}' />" value="<c:out value='${empty tglDefault ? tglMinimal : tglDefault}' />" required>
                </label>
                <label>Jam dibutuhkan (WIB)
                  <input type="time" id="jam" name="jamButuh" min="08:00" max="17:00" value="09:00" required>
                </label>
              </div>
              <p class="co-catatan-kecil">Pesanan minimal H-1, Senin – Sabtu, pukul 08:00 – 17:00 WIB (Minggu libur).</p>
            </div>

            <div class="co-seksi">
              <h2>3. Metode pembayaran</h2>
              <div class="opsi-kartu-grup" role="radiogroup" aria-label="Metode pembayaran">
                <label class="opsi-kartu">
                  <input type="radio" name="metode" value="Transfer BCA" checked>
                  <span>
                    <b>Transfer BCA</b>
                    <small>Rekening BCA 1234567890 a.n. Hanania Food</small>
                  </span>
                </label>
                <label class="opsi-kartu">
                  <input type="radio" name="metode" value="QRIS">
                  <span>
                    <b>QRIS</b>
                    <small>Pindai kode QRIS resmi Hanania Food</small>
                  </span>
                </label>
              </div>
            </div>

            <div class="co-seksi">
              <label>Catatan pesanan (opsional)
                <textarea id="catatan-pesanan" name="catatanPesanan" rows="2" maxlength="180" placeholder="Contoh: pisahkan sambal, kirim lewat gerbang selatan, dll."></textarea>
              </label>
            </div>
          </div>

          <aside class="box ringkas-box" id="checkout" data-reveal data-delay="70">
            <div class="co-ringkas-kepala">
              <h2 class="ringkas-judul">Ringkasan pesanan</h2>
              <a class="co-ubah-link" href="${ctx}/keranjang">Ubah isi</a>
            </div>
            <div class="co-daftar">
              <c:forEach var="item" items="${daftarItem}">
                <c:choose>
                  <c:when test="${item.menu.fotoUploaded}">
                    <c:url var="fotoCoUrl" value="/media/menu"><c:param name="file" value="${item.menu.fotoPath}" /></c:url>
                  </c:when>
                  <c:otherwise>
                    <c:set var="fotoCoUrl" value="${ctx}/img/menu/${empty item.menu.fotoPath ? 'paket-rapat.jpg' : item.menu.fotoPath}" />
                  </c:otherwise>
                </c:choose>
                <div class="co-item">
                  <div class="co-thumb">
                    <img src="${fn:escapeXml(fotoCoUrl)}" alt="" width="56" height="56" data-kat="<c:out value='${fn:substring(item.menu.nama, 0, 1)}' />">
                  </div>
                  <div class="co-info">
                    <b><c:out value="${item.menu.nama}" /></b>
                    <div class="co-item-meta">
                      <span class="aturan-pil"><c:out value="${item.jumlah}" /> <c:out value="${item.menu.satuanTampil}" /></span>
                      <span class="co-harga-unit">Rp<fmt:formatNumber value="${item.menu.hargaTampil}" type="number" maxFractionDigits="0" /> / <c:out value="${item.menu.satuanTampil}" /></span>
                    </div>
                  </div>
                  <div class="co-sub">
                    <small>Subtotal</small>
                    <b>Rp<fmt:formatNumber value="${item.subtotal}" type="number" maxFractionDigits="0" /></b>
                  </div>
                </div>
              </c:forEach>
            </div>
            <div class="co-total-box">
              <div>
                <small>Total tagihan</small>
                <span class="co-total-porsi"><c:out value="${fn:length(daftarItem)}" /> menu</span>
              </div>
              <span class="hrg">Rp<fmt:formatNumber value="${empty totalKeranjang ? 0 : totalKeranjang}" type="number" maxFractionDigits="0" /></span>
            </div>
            <button type="submit" class="btn-lanjut">Buat Pesanan &amp; Lanjut Bayar</button>
          </aside>
        </form>
      </div>
    </section>
  </main>

  <%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
