<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Daftar" />
<c:set var="extraCss" value="auth" />
<c:set var="isAuthPage" value="true" />
<c:set var="hideFooter" value="true" />
<!DOCTYPE html>
<html lang="id">
<head>
  <%@ include file="/WEB-INF/views/layout/head.jspf" %>
</head>
<body class="auth">
  <aside class="auth-side">
    <div class="auth-carousel" aria-hidden="true">
      <figure class="auth-slide on" data-caption="Paket nasi box dan snack siap antar tepat waktu">
        <img src="${ctx}/img/menu/nasi-kuning-komplit.jpg" alt="" width="1200" height="900">
      </figure>
      <figure class="auth-slide" data-caption="Menu lengkap untuk rapat kantor, arisan, hingga hajatan">
        <img src="${ctx}/img/menu/login-catering.jpeg" alt="" width="1600" height="900">
      </figure>
      <figure class="auth-slide" data-caption="Paket Rapat hemat sudah termasuk lauk, snack, dan minum">
        <img src="${ctx}/img/menu/paket-rapat.jpg" alt="" width="1200" height="900">
      </figure>
      <figure class="auth-slide" data-caption="Dimasak segar sesuai jadwal acara pelanggan">
        <img src="${ctx}/img/menu/hero-catering.jpeg" alt="" width="1600" height="900">
      </figure>
    </div>

    <div class="auth-brand">
      <a class="logo" href="${ctx}/index" aria-label="Hanania Food - beranda">
        <img src="${ctx}/img/brand/hanania-logo-terang.png" alt="Hanania Food" width="900" height="313">
      </a>
    </div>

    <div class="auth-showcase">
      <div class="auth-salin">
        <h2>Pesan catering tanpa ribet</h2>
        <p>Daftar sekali untuk menyimpan alamat pengiriman, memesan menu atau paket, dan memantau pengiriman kurir.</p>
        <div class="auth-poin">
          <span>Alamat tersimpan</span>
          <span>Nota otomatis</span>
          <span>Verifikasi cepat</span>
        </div>
      </div>
      <img class="auth-maskot" src="${ctx}/img/brand/maskot-hanania.png" alt="Maskot Hanania Food" width="427" height="600">
    </div>

    <div class="auth-kaki">
      <small class="auth-caption" id="auth-caption">Paket nasi box dan snack siap antar tepat waktu</small>
      <div class="auth-dots" role="group" aria-label="Pilih foto hidangan">
        <button type="button" class="auth-dot on" aria-label="Foto 1" aria-pressed="true"></button>
        <button type="button" class="auth-dot" aria-label="Foto 2" aria-pressed="false"></button>
        <button type="button" class="auth-dot" aria-label="Foto 3" aria-pressed="false"></button>
        <button type="button" class="auth-dot" aria-label="Foto 4" aria-pressed="false"></button>
      </div>
    </div>
  </aside>

  <main class="auth-main">
    <div class="auth-box auth-box-daftar">
      <a class="auth-back" href="${ctx}/index">&larr; Kembali ke menu</a>
      <h1>Buat akun</h1>
      <p class="sub">Daftar sebagai pelanggan Hanania Food. Setelah mendaftar, akun akan diverifikasi admin.</p>

      <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

      <form class="f" id="form-daftar" method="post" action="${ctx}/daftar">
        <div class="auth-grid-2">
          <label>Nama lengkap
            <input id="rn" name="nama" autocomplete="name" placeholder="Contoh: Siti Rahmawati" minlength="2" required>
          </label>
          <label>Username
            <input id="ru" name="username" autocomplete="username" placeholder="Tanpa spasi, min. 3 huruf" minlength="3" required>
          </label>
        </div>

        <label>Nomor WhatsApp / Telepon
          <input id="rt" name="noTelp" type="tel" autocomplete="tel" placeholder="Contoh: 081234567890" minlength="8" required>
        </label>

        <label>Alamat lengkap
          <textarea id="ra" name="alamat" rows="2" autocomplete="street-address" placeholder="Nama jalan, nomor rumah, kecamatan, kota" minlength="5" required></textarea>
        </label>

        <div class="auth-grid-2">
          <label>Kata sandi
            <span class="sandi-wrap">
              <input id="rp" name="password" type="password" autocomplete="new-password" placeholder="Min. 3 karakter" minlength="3" required>
              <button type="button" class="mata-btn" data-toggle-sandi="rp" aria-label="Lihat kata sandi" aria-pressed="false"></button>
            </span>
          </label>
          <label>Ulangi kata sandi
            <span class="sandi-wrap">
              <input id="rp2" name="konfirmasiPassword" type="password" autocomplete="new-password" placeholder="Ketik ulang sandi" minlength="3" required>
              <button type="button" class="mata-btn" data-toggle-sandi="rp2" aria-label="Lihat kata sandi" aria-pressed="false"></button>
            </span>
          </label>
        </div>

        <label class="cek">
          <input type="checkbox" id="rsetuju" name="setujuDataPribadi" value="true" required>
          <span>Saya menyetujui nama, nomor telepon, dan alamat saya digunakan Hanania Food untuk pemrosesan pesanan dan pengiriman.</span>
        </label>

        <button type="submit">Daftar sekarang</button>
      </form>
      <p class="auth-alt">Sudah punya akun? <a href="${ctx}/login">Masuk</a></p>
    </div>
  </main>

  <%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
