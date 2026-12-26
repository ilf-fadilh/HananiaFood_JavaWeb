<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Keranjang" />
<c:set var="extraCss" value="keranjang" />
<c:set var="activeNav" value="keranjang" />
<c:set var="itemsKeranjang" value="${empty keranjang ? daftarItem : keranjang.items}" />
<c:set var="totalPorsi" value="${empty keranjang ? 0 : keranjang.totalItem}" />
<c:set var="totalHargaKeranjang" value="${empty keranjang ? (empty totalKeranjang ? 0 : totalKeranjang) : keranjang.totalHarga}" />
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
        <h1>Keranjang</h1>
        <p class="sub">Atur porsi pesananmu sebelum lanjut ke checkout.</p>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <c:choose>
          <c:when test="${empty itemsKeranjang}">
            <div class="kosong kosong-keranjang">
              <img src="${ctx}/img/brand/maskot-hanania.png" alt="Maskot Hanania Food" width="140" height="196">
              <h2>Keranjang masih kosong</h2>
              <p>Pilih nasi box, snack, minuman, atau paket catering favoritmu dulu.</p>
              <a class="btn" href="${ctx}/index#menu">Lihat katalog menu</a>
            </div>
          </c:when>
          <c:otherwise>
            <div class="dua">
              <div id="isi">
                <c:forEach var="item" items="${itemsKeranjang}">
                  <c:choose>
                    <c:when test="${item.menu.fotoUploaded}">
                      <c:url var="fotoItemUrl" value="/media/menu"><c:param name="file" value="${item.menu.fotoPath}" /></c:url>
                    </c:when>
                    <c:otherwise>
                      <c:set var="fotoItemUrl" value="${ctx}/img/menu/${empty item.menu.fotoPath ? 'paket-rapat.jpg' : item.menu.fotoPath}" />
                    </c:otherwise>
                  </c:choose>
                  <article class="item">
                    <div class="k">
                      <img src="${fn:escapeXml(fotoItemUrl)}"
                           alt="<c:out value='${item.menu.nama}' />" width="78" height="78" loading="lazy"
                           data-kat="<c:out value='${fn:substring(item.menu.nama, 0, 1)}' />">
                    </div>
                    <div class="item-info">
                      <div class="item-judul">
                        <h3><c:out value="${item.menu.nama}" /></h3>
                        <span class="lencana ${item.menu.tersedia ? '' : 'r'}">
                          <c:out value="${item.menu.tersedia ? item.menu.kategori.namaKategori : 'Tidak tersedia'}" />
                        </span>
                      </div>
                      <p class="item-satuan">
                        <span class="harga-unit">Rp<fmt:formatNumber value="${item.menu.hargaTampil}" type="number" maxFractionDigits="0" /></span>
                        <span class="satuan-unit">per <c:out value="${item.menu.satuanTampil}" /></span>
                      </p>
                      <div class="item-aturan">
                        <span class="aturan-pil"><c:out value="${item.menu.infoDetail}" /></span>
                      </div>
                    </div>
                    <div class="item-stepper">
                      <div class="stepper-pil" role="group" aria-label="Jumlah <c:out value='${item.menu.nama}' />">
                        <form method="post" action="${ctx}/keranjang" style="display:inline;">
                          <input type="hidden" name="aksi" value="ubah">
                          <input type="hidden" name="idMenu" value="<c:out value='${item.menu.idMenu}' />">
                          <input type="hidden" name="jumlah" value="${item.jumlah - 1}">
                          <button type="submit" class="btn-kurang" aria-label="Kurangi jumlah">−</button>
                        </form>
                        <b class="qty-nilai"><c:out value="${item.jumlah}" /></b>
                        <form method="post" action="${ctx}/keranjang" style="display:inline;">
                          <input type="hidden" name="aksi" value="ubah">
                          <input type="hidden" name="idMenu" value="<c:out value='${item.menu.idMenu}' />">
                          <input type="hidden" name="jumlah" value="${item.jumlah + 1}">
                          <button type="submit" class="btn-tambah" aria-label="Tambah jumlah">+</button>
                        </form>
                      </div>
                      <form method="post" action="${ctx}/keranjang" style="display:inline;">
                        <input type="hidden" name="aksi" value="hapus">
                        <input type="hidden" name="idMenu" value="<c:out value='${item.menu.idMenu}' />">
                        <button type="submit" class="btn-hapus">Hapus</button>
                      </form>
                    </div>
                    <div class="item-subtotal">
                      <small>Subtotal</small>
                      <span class="subtotal-angka">Rp<fmt:formatNumber value="${item.subtotal}" type="number" maxFractionDigits="0" /></span>
                    </div>
                  </article>
                </c:forEach>
              </div>

              <aside class="box ringkas-box" id="checkout" aria-label="Ringkasan belanja">
                <h2 class="ringkas-judul">Ringkasan belanja</h2>
                <div class="ringkas-baris"><span>Jenis menu</span><b><c:out value="${fn:length(itemsKeranjang)}" /> menu</b></div>
                <div class="ringkas-baris"><span>Total porsi</span><b><c:out value="${totalPorsi}" /> porsi</b></div>
                <div class="ringkas-garis"></div>
                <div class="row sp ringkas-total">
                  <b>Total sementara</b>
                  <span class="hrg">Rp<fmt:formatNumber value="${totalHargaKeranjang}" type="number" maxFractionDigits="0" /></span>
                </div>
                <div class="info-validasi">
                  <div class="validasi-kotak ok"><b>Siap dipesan</b><span>Pastikan stok dan minimal porsi terpenuhi sebelum checkout.</span></div>
                </div>
                <a class="btn btn-lanjut" href="${ctx}/checkout">Lanjut ke checkout</a>
                <form method="post" action="${ctx}/keranjang" style="margin-top:0.75rem;"
                      data-confirm-title="Kosongkan keranjang?"
                      data-confirm="Semua item di dalam keranjang belanja Anda akan dihapus."
                      data-confirm-label="Kosongkan">
                  <input type="hidden" name="aksi" value="kosongkan">
                  <button type="submit" class="out kecil" style="width:100%;">Kosongkan keranjang</button>
                </form>
              </aside>
            </div>
          </c:otherwise>
        </c:choose>
      </div>
    </section>
  </main>

  <%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
