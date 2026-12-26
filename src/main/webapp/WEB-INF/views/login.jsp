<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Masuk" />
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
      <figure class="auth-slide on" data-caption="Hidangan siap saji hangat untuk setiap acara">
        <img src="${ctx}/img/menu/login-catering.jpeg" alt="" width="1600" height="900">
      </figure>
      <figure class="auth-slide" data-caption="Nasi box ayam bakar dengan sambal dan lalapan segar">
        <img src="${ctx}/img/menu/nasi-box-ayam-bakar.jpg" alt="" width="1200" height="900">
      </figure>
      <figure class="auth-slide" data-caption="Paket rapat praktis dengan lauk lengkap dan minuman">
        <img src="${ctx}/img/menu/paket-rapat.jpg" alt="" width="1200" height="900">
      </figure>
      <figure class="auth-slide" data-caption="Sajian prasmanan dan nasi kuning untuk momen spesial">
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
        <h2>Selamat datang kembali</h2>
        <p>Masuk untuk memesan nasi box, snack, dan paket acara, lalu pantau prosesnya sampai tiba di lokasi.</p>
        <div class="auth-poin">
          <span>Pesan H-1</span>
          <span>Bayar aman</span>
          <span>Lacak kurir</span>
        </div>
      </div>
      <img class="auth-maskot" src="${ctx}/img/brand/maskot-hanania.png" alt="Maskot Hanania Food" width="427" height="600">
    </div>

    <div class="auth-kaki">
      <small class="auth-caption" id="auth-caption">Hidangan siap saji hangat untuk setiap acara</small>
      <div class="auth-dots" role="group" aria-label="Pilih foto hidangan">
        <button type="button" class="auth-dot on" aria-label="Foto 1" aria-pressed="true"></button>
        <button type="button" class="auth-dot" aria-label="Foto 2" aria-pressed="false"></button>
        <button type="button" class="auth-dot" aria-label="Foto 3" aria-pressed="false"></button>
        <button type="button" class="auth-dot" aria-label="Foto 4" aria-pressed="false"></button>
      </div>
    </div>
  </aside>

  <main class="auth-main">
    <div class="auth-box">
      <a class="auth-back" href="${ctx}/index">&larr; Kembali ke menu</a>
      <h1>Masuk</h1>
      <p class="sub">Gunakan akun Hanania Food yang sudah kamu daftarkan.</p>

      <%@ include file="/WEB-INF/views/layout/flash.jspf" %>

      <form class="f" id="form-login" method="post" action="${ctx}/login">
        <label>Username
          <input id="lu" name="username" autocomplete="username" placeholder="Masukkan username" required>
        </label>
        <label>Kata sandi
          <span class="sandi-wrap">
            <input id="lp" name="password" type="password" autocomplete="current-password" placeholder="Masukkan kata sandi" required>
            <button type="button" class="mata-btn" data-toggle-sandi="lp" aria-label="Lihat kata sandi" aria-pressed="false"></button>
          </span>
        </label>
        <button type="submit">Masuk</button>
        <button type="button" class="tautan" id="btn-lupa">Lupa kata sandi? Hubungi admin lewat WhatsApp</button>
      </form>
      <p class="auth-alt">Belum punya akun? <a href="${ctx}/daftar">Daftar sekarang</a></p>
      <div class="demo-box">
        <small>Akun demo cepat (klik untuk mengisi):</small>
        <div class="demo-chips">
          <button type="button" class="demo-chip" data-demo-user="budi">Pelanggan (budi / 123)</button>
          <button type="button" class="demo-chip" data-demo-user="admin">Admin (admin / 123)</button>
          <button type="button" class="demo-chip" data-demo-user="kurir">Kurir (kurir / 123)</button>
        </div>
      </div>
    </div>
  </main>

  <%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
