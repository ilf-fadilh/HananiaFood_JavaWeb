<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Kelola Pelanggan" />
<c:set var="extraCss" value="admin" />
<c:set var="activePage" value="pelanggan" />
<c:set var="hideFooter" value="true" />
<c:set var="jmlTotal" value="${fn:length(daftarPelanggan)}" />
<c:set var="jmlAktif" value="0" />
<c:set var="jmlNonaktif" value="0" />
<c:forEach var="plItem" items="${daftarPelanggan}">
  <c:choose>
    <c:when test="${plItem.aktif}"><c:set var="jmlAktif" value="${jmlAktif + 1}" /></c:when>
    <c:otherwise><c:set var="jmlNonaktif" value="${jmlNonaktif + 1}" /></c:otherwise>
  </c:choose>
</c:forEach>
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
        <h1>Kelola pelanggan</h1>
        <p class="sub">Aktifkan akun baru, periksa kontak pelanggan, dan bantu reset kata sandi jika diperlukan.</p>

        <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

        <div class="box stat">
          <div class="kpi k-hijau">
            <span class="kpi-ikon"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg></span>
            <div><small>Total ditampilkan</small><b><c:out value="${jmlTotal}" /></b></div>
          </div>
          <div class="kpi k-jingga">
            <span class="kpi-ikon"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg></span>
            <div><small>Menunggu / Nonaktif</small><b><c:out value="${jmlNonaktif}" /></b></div>
          </div>
          <div class="kpi k-kuning">
            <span class="kpi-ikon"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><path d="m9 11 3 3L22 4"/></svg></span>
            <div><small>Akun aktif</small><b><c:out value="${jmlAktif}" /></b></div>
          </div>
        </div>

        <form class="bar row toolbar" method="get" action="${ctx}/admin/pelanggan">
          <label class="cari">Cari pelanggan
            <input id="cari-pelanggan" name="q" type="search" value="<c:out value='${keyword}' />" placeholder="Cari nama, username, nomor telepon, atau alamat...">
          </label>
          <input type="hidden" name="status" value="${fn:escapeXml(empty statusFilter ? 'semua' : statusFilter)}">
          <div class="chip-grup" role="group" aria-label="Filter status akun">
            <a class="chip" href="${ctx}/admin/pelanggan?status=semua&amp;q=${fn:escapeXml(keyword)}" aria-pressed="${empty statusFilter or statusFilter eq 'semua'}">Semua</a>
            <a class="chip" href="${ctx}/admin/pelanggan?status=aktif&amp;q=${fn:escapeXml(keyword)}" aria-pressed="${statusFilter eq 'aktif'}">Aktif</a>
            <a class="chip" href="${ctx}/admin/pelanggan?status=nonaktif&amp;q=${fn:escapeXml(keyword)}" aria-pressed="${statusFilter eq 'nonaktif'}">Menunggu / Nonaktif</a>
          </div>
          <button type="submit" class="out btn-kecil">Cari</button>
        </form>

        <div class="pelanggan-daftar" aria-live="polite">
          <c:choose>
            <c:when test="${empty daftarPelanggan}">
              <div class="kosong">Tidak ada pelanggan yang cocok dengan pencarian atau filter saat ini.</div>
            </c:when>
            <c:otherwise>
              <c:forEach var="p" items="${daftarPelanggan}">
                <article class="pelanggan-kartu ${p.aktif ? '' : 'nonaktif'}">
                  <div class="pelanggan-identitas">
                    <span class="avatar avatar-pelanggan av-0" aria-hidden="true"><c:out value="${fn:toUpperCase(fn:substring(p.nama, 0, 1))}" /></span>
                    <div class="pelanggan-nama-blok">
                      <div class="pelanggan-baris-nama">
                        <b><c:out value="${p.nama}" /></b>
                        <span class="pelanggan-user">@<c:out value="${p.username}" /></span>
                      </div>
                      <span class="lencana ${p.aktif ? 'st-siap' : 'st-tunggu'}">
                        <c:out value="${p.aktif ? 'Aktif' : 'Menunggu / Nonaktif'}" />
                      </span>
                    </div>
                  </div>

                  <div class="pelanggan-meta">
                    <div class="pelanggan-info">
                      <span class="pelanggan-ik" aria-hidden="true"><svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"/></svg></span>
                      <div>
                        <small>WhatsApp / Telepon</small>
                        <span>
                          <c:choose>
                            <c:when test="${not empty p.noTelp}"><c:out value="${p.noTelp}" /></c:when>
                            <c:otherwise><span class="redup">Belum diisi</span></c:otherwise>
                          </c:choose>
                        </span>
                      </div>
                    </div>
                    <div class="pelanggan-info">
                      <span class="pelanggan-ik" aria-hidden="true"><svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/></svg></span>
                      <div>
                        <small>Alamat pengiriman</small>
                        <span>
                          <c:choose>
                            <c:when test="${not empty p.alamat}"><c:out value="${p.alamat}" /></c:when>
                            <c:otherwise><span class="redup">Belum diisi</span></c:otherwise>
                          </c:choose>
                        </span>
                      </div>
                    </div>
                  </div>

                  <div class="pelanggan-aksi">
                    <c:choose>
                      <c:when test="${p.aktif}">
                        <form method="post" action="${ctx}/admin/pelanggan"
                              data-confirm-title="Nonaktifkan akun?"
                              data-confirm="Akun @${fn:escapeXml(p.username)} tidak akan dapat masuk sampai diaktifkan kembali."
                              data-confirm-label="Nonaktifkan">
                          <input type="hidden" name="aksi" value="nonaktifkan">
                          <input type="hidden" name="idPelanggan" value="<c:out value='${p.idPengguna}' />">
                          <button type="submit" class="bahaya btn-kecil">Nonaktifkan</button>
                        </form>
                      </c:when>
                      <c:otherwise>
                        <form method="post" action="${ctx}/admin/pelanggan">
                          <input type="hidden" name="aksi" value="aktivasi">
                          <input type="hidden" name="idPelanggan" value="<c:out value='${p.idPengguna}' />">
                          <button type="submit" class="btn-kecil">Aktifkan Akun</button>
                        </form>
                      </c:otherwise>
                    </c:choose>

                    <button type="button" class="out btn-kecil"
                            data-open-reset
                            data-id="<c:out value='${p.idPengguna}' />"
                            data-nama="<c:out value='${p.nama}' />"
                            data-username="<c:out value='${p.username}' />">
                      <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="7.5" cy="15.5" r="5.5"/><path d="m21 2-9.6 9.6"/><path d="m15.5 7.5 3 3L22 7l-3-3"/></svg>
                      <span>Reset sandi</span>
                    </button>
                  </div>
                </article>
              </c:forEach>
            </c:otherwise>
          </c:choose>
        </div>
      </div>
    </section>
  </main>

  <dialog class="dlg" id="dlg-reset" aria-labelledby="dlg-reset-judul">
    <div class="dlg-kepala">
      <h2 id="dlg-reset-judul">Reset kata sandi</h2>
      <button type="button" class="out ikon-saja" data-close-dlg aria-label="Tutup dialog">
        <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 6 6 18"/><path d="m6 6 12 12"/></svg>
      </button>
    </div>
    <form class="f" id="form-reset" method="post" action="${ctx}/admin/pelanggan">
      <div class="dlg-isi">
        <input type="hidden" name="aksi" value="reset_password">
        <input type="hidden" name="idPelanggan" id="rs-id" value="">
        <div class="dlg-target-user">
          <div>
            <b id="rs-target-nama"></b>
            <small id="rs-target-meta"></small>
          </div>
        </div>
        <label>Kata sandi baru
          <span class="sandi-wrap">
            <input id="rs-baru" name="passwordBaru" type="password" autocomplete="new-password" minlength="3" placeholder="Minimal 3 karakter" required>
            <button type="button" class="mata-btn" data-toggle-sandi="rs-baru" aria-label="Lihat kata sandi" aria-pressed="false"></button>
          </span>
        </label>
        <label>Ulangi kata sandi baru
          <span class="sandi-wrap">
            <input id="rs-baru2" type="password" autocomplete="new-password" minlength="3" placeholder="Ketik ulang kata sandi baru" required>
            <button type="button" class="mata-btn" data-toggle-sandi="rs-baru2" aria-label="Lihat kata sandi" aria-pressed="false"></button>
          </span>
        </label>
      </div>
      <div class="dlg-aksi">
        <button type="button" class="out" data-close-dlg>Batal</button>
        <button type="submit">Simpan kata sandi</button>
      </div>
    </form>
  </dialog>

  <%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
