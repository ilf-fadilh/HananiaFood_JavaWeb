<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<fmt:setLocale value="id_ID" />
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Kelola Menu" />
<c:set var="extraCss" value="admin" />
<c:set var="activePage" value="menu" />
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
            <h1>Kelola menu</h1>
            <p class="sub">Tambah menu satuan atau paket catering, atur stok, minimal porsi, dan foto.</p>
          </div>
          <button type="button" id="buka-tambah">+ Tambah menu</button>
        </div>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <form class="bar toolbar" method="get" action="${ctx}/admin/menu">
          <label class="cari sr-label"><span class="sr">Cari menu</span>
            <input name="q" type="search" value="<c:out value='${keyword}' />" placeholder="Cari nama menu" autocomplete="off">
          </label>
          <div class="chip-grup" role="group" aria-label="Filter kategori">
            <a class="chip" href="${ctx}/admin/menu" aria-pressed="${empty kategoriAktif}">Semua</a>
            <a class="chip" href="${ctx}/admin/menu?kategori=Nasi+Box" aria-pressed="${kategoriAktif eq 'Nasi Box'}">Nasi Box</a>
            <a class="chip" href="${ctx}/admin/menu?kategori=Snack" aria-pressed="${kategoriAktif eq 'Snack'}">Snack</a>
            <a class="chip" href="${ctx}/admin/menu?kategori=Minuman" aria-pressed="${kategoriAktif eq 'Minuman'}">Minuman</a>
            <a class="chip" href="${ctx}/admin/menu?kategori=Paket" aria-pressed="${kategoriAktif eq 'Paket'}">Paket</a>
          </div>
        </form>

        <div class="scroll">
          <table class="tabel-menu">
            <thead>
              <tr>
                <th>Menu</th>
                <th class="kol-harga">Harga</th>
                <th>Status</th>
                <th class="kol-aksi">Aksi</th>
              </tr>
            </thead>
            <tbody>
              <c:choose>
                <c:when test="${empty daftarMenu}">
                  <tr><td colspan="4">Belum ada data menu. Tekan Tambah menu untuk mulai.</td></tr>
                </c:when>
                <c:otherwise>
                  <c:forEach var="m" items="${daftarMenu}">
                    <tr>
                      <td>
                        <div class="menu-sel">
                          <span class="thumb">
                            <img src="${ctx}/img/menu/${fn:escapeXml(empty m.fotoPath ? 'paket-rapat.jpg' : m.fotoPath)}" alt="" width="56" height="42" loading="lazy" data-kat="<c:out value='${m.kategori.namaKategori}' />">
                          </span>
                          <div>
                            <b><c:out value="${m.nama}" /></b>
                            <div class="menu-meta">
                              <span class="kat"><c:out value="${m.kategori.namaKategori}" /></span>
                              <span class="meta-pil"><c:out value="${m.infoDetail}" /></span>
                            </div>
                          </div>
                        </div>
                      </td>
                      <td class="kol-harga">Rp<fmt:formatNumber value="${m.hitungHarga()}" type="number" maxFractionDigits="0" /></td>
                      <td>
                        <form method="post" action="${ctx}/admin/menu" style="display:inline;">
                          <input type="hidden" name="aksi" value="toggle_tersedia">
                          <input type="hidden" name="idMenu" value="<c:out value='${m.idMenu}' />">
                          <button type="submit" class="kecil ${m.tersedia ? 'out' : ''}">
                            <c:out value="${m.tersedia ? 'Tersedia' : 'Kosong'}" />
                          </button>
                        </form>
                      </td>
                      <td class="kol-aksi">
                        <div class="row">
                          <button type="button" class="kecil out"
                                  data-edit-menu
                                  data-id="<c:out value='${m.idMenu}' />"
                                  data-nama="<c:out value='${m.nama}' />"
                                  data-deskripsi="<c:out value='${m.deskripsi}' />"
                                  data-kategori="<c:out value='${m.kategori.namaKategori}' />"
                                  data-harga="<c:out value='${m.hargaDasar}' />">Ubah</button>
                          <form method="post" action="${ctx}/admin/menu"
                                data-confirm-title="Hapus menu?"
                                data-confirm="Menu ${fn:escapeXml(m.nama)} akan dihapus dari katalog."
                                data-confirm-label="Hapus">
                            <input type="hidden" name="aksi" value="hapus">
                            <input type="hidden" name="idMenu" value="<c:out value='${m.idMenu}' />">
                            <button type="submit" class="kecil bahaya">Hapus</button>
                          </form>
                        </div>
                      </td>
                    </tr>
                  </c:forEach>
                </c:otherwise>
              </c:choose>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <dialog id="dlg-menu" class="dlg" aria-labelledby="dlg-judul">
      <div class="dlg-kepala">
        <h2 id="dlg-judul">Tambah menu</h2>
        <button type="button" class="out kecil ikon-saja" data-close-dlg aria-label="Tutup">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 6 6 18"/><path d="m6 6 12 12"/></svg>
        </button>
      </div>
      <form id="form-menu" class="f" method="post" action="${ctx}/admin/menu" enctype="multipart/form-data">
        <input type="hidden" id="menu-aksi" name="aksi" value="tambah">
        <input type="hidden" id="menu-id" name="idMenu" value="">
        <div class="dlg-isi">
          <label class="btn out kecil foto-pilih">Pilih foto menu (JPG/PNG/WebP)
            <input id="foto" name="foto" type="file" accept="image/jpeg,image/png,image/webp" class="sr">
          </label>
          <div class="dua-kolom">
            <label>Nama menu <input id="n" name="nama" required maxlength="100" autocomplete="off"></label>
            <label>Kategori
              <select id="k" name="kategori">
                <option value="Nasi Box">Nasi Box</option>
                <option value="Snack">Snack</option>
                <option value="Minuman">Minuman</option>
                <option value="Paket">Paket</option>
              </select>
            </label>
          </div>

          <div id="blok-satuan" class="tiga-kolom">
            <label>Harga (Rp) <input id="h" name="hargaDasar" type="number" min="500" step="100" required></label>
            <label>Satuan <input id="satuan" name="satuan" maxlength="30" placeholder="box / pcs / cup / botol" required></label>
            <label>Stok <input id="stok" name="stok" type="number" min="0" step="1" required></label>
          </div>

          <div id="blok-paket" class="paket-blok" hidden>
            <div class="dua-kolom">
              <label>Diskon paket (%) <input id="diskon" name="diskonPersen" type="number" min="0" max="80" step="1" value="10"></label>
              <label>Minimal porsi <input id="min-porsi" name="minimalPorsi" type="number" min="1" step="1" value="10"></label>
            </div>
            <div class="paket-isi-grup">
              <span class="paket-label">Pilih isi menu satuan</span>
              <div class="paket-cek-daftar">
                <c:forEach var="ms" items="${daftarMenuSatuan}">
                  <label class="paket-cek-item">
                    <input type="checkbox" class="cek-isi-paket" name="komponenIds" value="<c:out value='${ms.idMenu}' />" data-harga="<c:out value='${ms.hargaDasar}' />">
                    <span class="paket-cek-teks">
                      <b><c:out value="${ms.nama}" /></b>
                      <span class="paket-item-hrg">Rp<fmt:formatNumber value="${ms.hargaDasar}" type="number" maxFractionDigits="0" /></span>
                    </span>
                  </label>
                </c:forEach>
              </div>
            </div>
            <div class="paket-kalkulasi">
              <div><small id="pak-label-isi">Total isi (0 menu)</small><b id="pak-normal">Rp0</b></div>
              <div><small id="pak-label-diskon">Potongan 0%</small><b id="pak-potongan">Rp0</b></div>
              <div class="akhir"><small>Harga jual paket</small><b id="pak-akhir">Rp0</b></div>
            </div>
          </div>

          <label>Deskripsi <textarea id="d" name="deskripsi" maxlength="255" placeholder="Misalnya: Nasi, ayam bakar, lalapan, sambal."></textarea></label>
        </div>
        <div class="dlg-aksi">
          <button type="button" class="out" data-close-dlg>Batal</button>
          <button type="submit" id="dlg-simpan">Simpan menu</button>
        </div>
      </form>
    </dialog>
  </main>

  <%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
