/* Helper UI murni Hanania Food (Server-Side MVC JSP/JSTL).
 * Menangani interaksi antarmuka sisi klien tanpa penyimpanan klien atau panggilan REST. */
(function () {
  "use strict";

  var ICON_PATHS = {
    mata: '<path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/>',
    mataTutup: '<path d="M9.88 9.88a3 3 0 1 0 4.24 4.24"/><path d="M10.73 5.08A10.43 10.43 0 0 1 12 5c7 0 10 7 10 7a13.16 13.16 0 0 1-1.67 2.68"/><path d="M6.61 6.61A13.526 13.526 0 0 0 2 12s3 7 10 7a9.74 9.74 0 0 0 5.39-1.61"/><line x1="2" x2="22" y1="2" y2="22"/>',
    hamburger: '<line x1="4" x2="20" y1="6" y2="6"/><line x1="4" x2="20" y1="12" y2="12"/><line x1="4" x2="20" y1="18" y2="18"/>',
    tutup: '<path d="M18 6 6 18"/><path d="m6 6 12 12"/>',
    zoom: '<circle cx="11" cy="11" r="8"/><line x1="21" x2="16.65" y1="21" y2="16.65"/><line x1="11" x2="11" y1="8" y2="14"/><line x1="8" x2="14" y1="11" y2="11"/>',
    sukses: '<circle cx="12" cy="12" r="10"/><path d="m9 12 2 2 4-4"/>',
    peringatan: '<path d="m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3Z"/><path d="M12 9v4"/><path d="M12 17h.01"/>',
    info: '<circle cx="12" cy="12" r="10"/><path d="M12 16v-4"/><path d="M12 8h.01"/>',
    galat: '<circle cx="12" cy="12" r="10"/><path d="m15 9-6 6"/><path d="m9 9 6 6"/>'
  };

  function svgIcon(name, size) {
    var sz = size || 18;
    var path = ICON_PATHS[name] || ICON_PATHS.info;
    return '<svg viewBox="0 0 24 24" width="' + sz + '" height="' + sz +
      '" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
      path + '</svg>';
  }

  function prefersReducedMotion() {
    return typeof window !== "undefined" &&
      window.matchMedia &&
      window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  }

  function escText(str) {
    return String(str == null ? "" : str).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
    });
  }

  /* 1. Toast notification */
  var toastTimer = null;
  function showToast(message, kind) {
    var el = document.getElementById("toast");
    if (!el || !message) return;
    var type = (kind === "sukses" || kind === "galat" || kind === "peringatan" || kind === "info") ? kind : "info";
    el.className = "toast-" + type;
    el.innerHTML = '<svg class="toast-ik" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
      (ICON_PATHS[type] || ICON_PATHS.info) + '</svg><span>' + escText(message) + '</span>';
    void el.offsetWidth;
    el.classList.add("on");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { el.classList.remove("on"); }, 3600);
  }

  function initFlashToasts() {
    var flashEl = document.querySelector("[data-flash-toast]");
    if (!flashEl) return;
    var msg = flashEl.getAttribute("data-flash-toast");
    var kind = flashEl.getAttribute("data-flash-kind") || "info";
    if (msg) showToast(msg, kind);
  }

  /* 2. Toggle lihat/sembunyikan kata sandi */
  function initPasswordToggles(root) {
    var buttons = (root || document).querySelectorAll("[data-toggle-sandi]");
    buttons.forEach(function (btn) {
      if (btn.dataset.ready === "1") return;
      btn.dataset.ready = "1";
      if (!btn.innerHTML.trim()) btn.innerHTML = svgIcon("mata", 18);
      btn.addEventListener("click", function () {
        var target = document.getElementById(btn.getAttribute("data-toggle-sandi"));
        if (!target) return;
        var reveal = target.type === "password";
        target.type = reveal ? "text" : "password";
        btn.setAttribute("aria-pressed", String(reveal));
        btn.setAttribute("aria-label", reveal ? "Sembunyikan kata sandi" : "Lihat kata sandi");
        btn.innerHTML = svgIcon(reveal ? "mataTutup" : "mata", 18);
      });
    });
  }

  /* 3. Carousel auth & hero parallax */
  function initAuthCarousel() {
    var panel = document.querySelector(".auth-side");
    if (!panel) return;
    var slides = Array.prototype.slice.call(panel.querySelectorAll(".auth-slide"));
    if (slides.length === 0) return;
    var dots = Array.prototype.slice.call(panel.querySelectorAll(".auth-dot"));
    var caption = panel.querySelector("#auth-caption");
    var active = 0;
    var timer = null;

    function setSlide(idx) {
      active = (idx + slides.length) % slides.length;
      slides.forEach(function (s, i) { s.classList.toggle("on", i === active); });
      dots.forEach(function (d, i) {
        var on = i === active;
        d.classList.toggle("on", on);
        d.setAttribute("aria-pressed", String(on));
      });
      if (caption) caption.textContent = slides[active].getAttribute("data-caption") || "";
    }

    function startTimer() {
      if (prefersReducedMotion() || slides.length < 2) return;
      clearInterval(timer);
      timer = setInterval(function () {
        if (!document.hidden) setSlide(active + 1);
      }, 4800);
    }

    dots.forEach(function (d, i) {
      d.addEventListener("click", function () {
        setSlide(i);
        startTimer();
      });
    });
    panel.addEventListener("mouseenter", function () { clearInterval(timer); });
    panel.addEventListener("mouseleave", startTimer);
    setSlide(0);
    startTimer();
  }

  function initHeroCarousel() {
    var hero = document.querySelector(".hero");
    if (!hero) return;
    var carousel = hero.querySelector(".hero-carousel");
    var slides = Array.prototype.slice.call(hero.querySelectorAll(".hero-slide"));
    var dots = Array.prototype.slice.call(hero.querySelectorAll(".hero-dot"));
    var caption = document.getElementById("hero-caption");
    var active = 0;
    var timer = null;

    function setSlide(idx) {
      if (slides.length === 0) return;
      active = (idx + slides.length) % slides.length;
      slides.forEach(function (s, i) { s.classList.toggle("aktif", i === active); });
      dots.forEach(function (d, i) {
        var on = i === active;
        d.classList.toggle("aktif", on);
        d.setAttribute("aria-selected", String(on));
      });
      if (caption) caption.textContent = slides[active].getAttribute("data-caption") || "";
    }

    function startTimer() {
      if (prefersReducedMotion() || slides.length < 2) return;
      clearInterval(timer);
      timer = setInterval(function () {
        if (!document.hidden) setSlide(active + 1);
      }, 5200);
    }

    dots.forEach(function (d) {
      d.addEventListener("click", function () {
        setSlide(Number(d.getAttribute("data-slide")) || 0);
        startTimer();
      });
    });
    hero.addEventListener("mouseenter", function () { clearInterval(timer); });
    hero.addEventListener("mouseleave", startTimer);
    startTimer();

    if (carousel && !prefersReducedMotion()) {
      var ticking = false;
      window.addEventListener("scroll", function () {
        if (ticking) return;
        ticking = true;
        requestAnimationFrame(function () {
          ticking = false;
          var rect = hero.getBoundingClientRect();
          if (rect.bottom <= 0) return;
          var offset = Math.min(72, Math.max(0, -rect.top * 0.24));
          carousel.style.transform = "translate3d(0, " + offset + "px, 0)";
        });
      }, { passive: true });
    }
  }

  /* 4. Navigasi mobile & drawer admin */
  function initMobileNav() {
    var btn = document.querySelector(".menu-btn");
    if (!btn) return;
    var targetId = btn.getAttribute("aria-controls") || "nav";
    var panel = document.getElementById(targetId);
    var backdrop = document.querySelector(".sisi-latar");

    function setOpen(open) {
      var active = Boolean(open);
      document.body.classList.toggle("menu-buka", active);
      document.body.classList.toggle("nav-buka", active);
      btn.setAttribute("aria-expanded", String(active));
      btn.setAttribute("aria-label", active ? "Tutup navigasi" : "Buka navigasi");
      btn.innerHTML = svgIcon(active ? "tutup" : "hamburger", 20);
    }

    btn.addEventListener("click", function () {
      setOpen(btn.getAttribute("aria-expanded") !== "true");
    });
    if (panel) {
      panel.addEventListener("click", function (e) {
        if (e.target.closest("a")) setOpen(false);
      });
    }
    if (backdrop) {
      backdrop.addEventListener("click", function () { setOpen(false); });
    }
    document.addEventListener("keydown", function (e) {
      if (e.key === "Escape") setOpen(false);
    });
    if (window.matchMedia) {
      var mq = window.matchMedia("(min-width: 961px)");
      if (mq.addEventListener) {
        mq.addEventListener("change", function (e) { if (e.matches) setOpen(false); });
      }
    }
  }

  /* 5. Scroll reveal */
  function initReveal() {
    var items = Array.prototype.slice.call(document.querySelectorAll("[data-reveal]"));
    if (items.length === 0) return;
    if (prefersReducedMotion() || typeof IntersectionObserver === "undefined") {
      items.forEach(function (el) { el.classList.add("terlihat"); });
      return;
    }
    var obs = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (!entry.isIntersecting) return;
        var delay = Number(entry.target.getAttribute("data-delay")) || 0;
        if (delay > 0) entry.target.style.transitionDelay = delay + "ms";
        entry.target.classList.add("terlihat");
        obs.unobserve(entry.target);
      });
    }, { threshold: 0.12, rootMargin: "0px 0px -24px 0px" });
    items.forEach(function (el) { obs.observe(el); });
  }

  /* 6. Fallback foto cadangan */
  function initImageFallbacks() {
    document.querySelectorAll("img[data-kat]").forEach(function (img) {
      function replace() {
        var span = document.createElement("span");
        span.className = "stand";
        span.textContent = img.getAttribute("data-kat") || "Menu";
        img.replaceWith(span);
      }
      if (img.complete && img.naturalWidth === 0) {
        replace();
      } else {
        img.addEventListener("error", replace, { once: true });
      }
    });
  }

  /* 7. Modal konfirmasi form POST */
  function openConfirmDialog(title, message, confirmLabel, onConfirm) {
    var backdrop = document.createElement("div");
    backdrop.className = "popup-latar";
    backdrop.innerHTML =
      '<div class="popup" role="alertdialog" aria-modal="true" aria-labelledby="kf-judul" aria-describedby="kf-teks">' +
      '<h2 id="kf-judul">' + escText(title) + '</h2>' +
      '<p id="kf-teks">' + escText(message) + '</p>' +
      '<div class="row">' +
      '<button type="button" id="kf-ya">' + escText(confirmLabel || "Ya, lanjutkan") + '</button>' +
      '<button type="button" class="out" id="kf-tidak">Batal</button>' +
      '</div></div>';
    document.body.appendChild(backdrop);

    function close() {
      document.removeEventListener("keydown", onEsc);
      backdrop.remove();
    }
    function onEsc(e) { if (e.key === "Escape") close(); }
    document.addEventListener("keydown", onEsc);
    backdrop.addEventListener("click", function (e) { if (e.target === backdrop) close(); });
    backdrop.querySelector("#kf-tidak").addEventListener("click", close);
    backdrop.querySelector("#kf-ya").addEventListener("click", function () {
      close();
      onConfirm();
    });
    backdrop.querySelector("#kf-tidak").focus();
  }

  function initConfirmForms() {
    document.addEventListener("submit", function (e) {
      var form = e.target;
      if (!form || !form.matches || !form.matches("form[data-confirm]")) return;
      if (form.dataset.confirmed === "1") {
        form.dataset.confirmed = "0";
        return;
      }
      e.preventDefault();
      var title = form.getAttribute("data-confirm-title") || "Konfirmasi tindakan";
      var msg = form.getAttribute("data-confirm") || "Lanjutkan tindakan ini?";
      var label = form.getAttribute("data-confirm-label") || "Ya, lanjutkan";
      openConfirmDialog(title, msg, label, function () {
        form.dataset.confirmed = "1";
        if (typeof form.requestSubmit === "function") form.requestSubmit();
        else form.submit();
      });
    });
  }

  /* 8. Lightbox pratinjau foto bukti */
  function openLightbox(src, title, meta) {
    var old = document.getElementById("modal-lightbox-latar");
    if (old) old.remove();
    var backdrop = document.createElement("div");
    backdrop.className = "popup-latar";
    backdrop.id = "modal-lightbox-latar";
    backdrop.innerHTML =
      '<div class="popup popup-lightbox" role="dialog" aria-modal="true" aria-labelledby="lb-judul">' +
      '<div class="lightbox-bar"><div>' +
      '<h2 id="lb-judul">' + escText(title || "Pratinjau bukti") + '</h2>' +
      (meta ? '<p class="sub">' + escText(meta) + '</p>' : '') +
      '</div><div class="lightbox-aksi">' +
      '<button type="button" class="out btn-kecil" id="lb-zoom">' + svgIcon("zoom", 16) + '<span>Perbesar</span></button>' +
      '<button type="button" class="out ikon-saja popup-tutup" id="lb-tutup" aria-label="Tutup pratinjau">' + svgIcon("tutup", 18) + '</button>' +
      '</div></div>' +
      '<div class="lightbox-img-wrap"><img src="' + escText(src) + '" alt="' + escText(title || "Pratinjau bukti") + '" id="lb-img"></div>' +
      '</div>';
    document.body.appendChild(backdrop);

    function close() {
      document.removeEventListener("keydown", onEsc);
      backdrop.remove();
    }
    function onEsc(e) { if (e.key === "Escape") close(); }
    document.addEventListener("keydown", onEsc);
    backdrop.addEventListener("click", function (e) { if (e.target === backdrop) close(); });
    backdrop.querySelector("#lb-tutup").addEventListener("click", close);

    var btnZoom = backdrop.querySelector("#lb-zoom");
    var img = backdrop.querySelector("#lb-img");
    if (btnZoom && img) {
      btnZoom.addEventListener("click", function () {
        var zoomed = img.classList.toggle("zoom");
        var label = btnZoom.querySelector("span");
        if (label) label.textContent = zoomed ? "Ukuran normal" : "Perbesar";
      });
    }
    backdrop.querySelector("#lb-tutup").focus();
  }

  function initLightboxes() {
    document.addEventListener("click", function (e) {
      var trigger = e.target.closest("[data-lightbox-src]");
      if (!trigger) return;
      e.preventDefault();
      openLightbox(
        trigger.getAttribute("data-lightbox-src"),
        trigger.getAttribute("data-lightbox-title"),
        trigger.getAttribute("data-lightbox-meta")
      );
    });
  }

  /* 9. Salin teks ke clipboard */
  function initCopyButtons() {
    document.addEventListener("click", function (e) {
      var btn = e.target.closest("[data-copy]");
      if (!btn) return;
      var value = btn.getAttribute("data-copy") || "";
      var label = btn.getAttribute("data-copy-label") || "Teks";
      if (!value) return;

      function fallbackCopy() {
        var ta = document.createElement("textarea");
        ta.value = value;
        ta.setAttribute("readonly", "");
        ta.style.position = "fixed";
        ta.style.opacity = "0";
        document.body.appendChild(ta);
        ta.select();
        try {
          document.execCommand("copy");
          showToast(label + " disalin.", "sukses");
        } catch (err) {
          showToast("Gagal menyalin " + label.toLowerCase() + ".", "galat");
        }
        ta.remove();
      }

      if (navigator.clipboard && typeof navigator.clipboard.writeText === "function") {
        navigator.clipboard.writeText(value).then(
          function () { showToast(label + " disalin.", "sukses"); },
          fallbackCopy
        );
      } else {
        fallbackCopy();
      }
    });
  }

  /* 10. Cetak halaman/invoice */
  function initPrintButtons() {
    document.addEventListener("click", function (e) {
      if (e.target.closest("[data-print]")) {
        e.preventDefault();
        window.print();
      }
    });
  }

  /* 11. Drag-drop preview & kompresi foto canvas sebelum submit multipart */
  function compressImageFile(file, maxDim, quality) {
    return new Promise(function (resolve, reject) {
      var reader = new FileReader();
      reader.onerror = function () { reject(new Error("Gagal membaca berkas.")); };
      reader.onload = function () {
        var img = new Image();
        img.onerror = function () { reject(new Error("Berkas gambar tidak valid.")); };
        img.onload = function () {
          var w = img.naturalWidth || img.width;
          var h = img.naturalHeight || img.height;
          if (w > maxDim || h > maxDim) {
            var scale = Math.min(maxDim / w, maxDim / h);
            w = Math.round(w * scale);
            h = Math.round(h * scale);
          }
          var canvas = document.createElement("canvas");
          canvas.width = w;
          canvas.height = h;
          var ctx = canvas.getContext("2d");
          ctx.fillStyle = "#ffffff";
          ctx.fillRect(0, 0, w, h);
          ctx.drawImage(img, 0, 0, w, h);
          canvas.toBlob(function (blob) {
            if (!blob) { reject(new Error("Kompresi gagal.")); return; }
            var safeName = file.name.replace(/\.[^.]+$/, "") + ".jpg";
            try {
              var compressed = new File([blob], safeName, { type: "image/jpeg" });
              resolve({ file: compressed, previewUrl: canvas.toDataURL("image/jpeg", quality) });
            } catch (err) {
              resolve({ file: file, previewUrl: reader.result });
            }
          }, "image/jpeg", quality);
        };
        img.src = reader.result;
      };
      reader.readAsDataURL(file);
    });
  }

  function initCompressUploads() {
    document.querySelectorAll("[data-compress-upload]").forEach(function (zone) {
      var input = zone.querySelector('input[type="file"]');
      if (!input) return;
      var emptyBox = zone.querySelector(".dropzone-kosong");
      var previewBox = zone.querySelector(".dropzone-pratinjau");
      var previewImg = zone.querySelector(".dropzone-preview-img");
      var previewName = zone.querySelector(".dropzone-preview-name");
      var maxDim = Number(zone.getAttribute("data-max-dim")) || 1200;

      zone.querySelectorAll("[data-pick-file]").forEach(function (btn) {
        btn.addEventListener("click", function () { input.click(); });
      });

      function applyFile(file) {
        if (!file) return;
        if (!file.type || file.type.indexOf("image/") !== 0) {
          if (previewName) previewName.textContent = file.name;
          if (emptyBox) emptyBox.hidden = true;
          if (previewBox) previewBox.hidden = false;
          return;
        }
        if (file.size > 8 * 1024 * 1024) {
          showToast("Ukuran foto maksimal 8 MB sebelum kompresi.", "peringatan");
          input.value = "";
          return;
        }
        compressImageFile(file, maxDim, 0.8).then(function (result) {
          if (typeof DataTransfer !== "undefined" && result.file) {
            try {
              var dt = new DataTransfer();
              dt.items.add(result.file);
              input.files = dt.files;
            } catch (err) {
              // Tetap gunakan berkas asli jika browser membatasi penggantian input.files.
            }
          }
          if (previewImg) previewImg.src = result.previewUrl;
          if (previewName) previewName.textContent = file.name;
          if (emptyBox) emptyBox.hidden = true;
          if (previewBox) previewBox.hidden = false;
        }).catch(function () {
          showToast("Gagal memproses pratinjau gambar.", "peringatan");
        });
      }

      input.addEventListener("change", function () {
        if (input.files && input.files[0]) applyFile(input.files[0]);
      });

      zone.addEventListener("dragover", function (e) {
        e.preventDefault();
        zone.classList.add("dropzone-aktif");
      });
      zone.addEventListener("dragleave", function () {
        zone.classList.remove("dropzone-aktif");
      });
      zone.addEventListener("drop", function (e) {
        e.preventDefault();
        zone.classList.remove("dropzone-aktif");
        if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files[0]) {
          applyFile(e.dataTransfer.files[0]);
        }
      });
    });
  }

  /* 12. Helper spesifik halaman */
  function initLoginHelpers() {
    var userInput = document.getElementById("lu");
    var passInput = document.getElementById("lp");
    document.querySelectorAll("[data-demo-user]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        if (userInput) userInput.value = btn.getAttribute("data-demo-user") || "";
        if (passInput) {
          passInput.value = "123";
          passInput.focus();
        }
        showToast("Akun demo " + (btn.getAttribute("data-demo-user") || "") + " diisikan.", "info");
      });
    });

    var btnForgot = document.getElementById("btn-lupa");
    if (btnForgot) {
      btnForgot.addEventListener("click", function () {
        var typed = userInput ? userInput.value.trim() : "";
        var msg = typed
          ? 'Halo admin Hanania Food, saya lupa kata sandi untuk akun "' + typed + '". Mohon bantu reset kata sandi saya.'
          : "Halo admin Hanania Food, saya lupa kata sandi akun pelanggan saya. Mohon bantu reset kata sandi.";
        window.open("https://wa.me/6281234567890?text=" + encodeURIComponent(msg), "_blank", "noopener");
      });
    }
  }

  function initCheckoutToggle() {
    var radios = document.querySelectorAll('input[name="caraSerah"]');
    if (radios.length === 0) return;
    var wrapAlamat = document.getElementById("wrap-alamat");
    var inputAlamat = document.getElementById("alamat");
    var infoAmbil = document.getElementById("info-ambil");

    function sync() {
      var checked = document.querySelector('input[name="caraSerah"]:checked');
      var ambil = checked && checked.value === "Ambil";
      if (wrapAlamat) wrapAlamat.hidden = Boolean(ambil);
      if (inputAlamat) inputAlamat.required = !ambil;
      if (infoAmbil) infoAmbil.hidden = !ambil;
    }

    radios.forEach(function (r) { r.addEventListener("change", sync); });
    sync();
  }

  function initPaymentTabs() {
    var tabs = document.querySelectorAll("[data-metode-tab]");
    if (tabs.length === 0) return;
    var hiddenInput = document.getElementById("input-metode");
    var panels = document.querySelectorAll("[data-metode-panel]");

    function select(method) {
      tabs.forEach(function (t) {
        t.setAttribute("aria-selected", String(t.getAttribute("data-metode-tab") === method));
      });
      panels.forEach(function (p) {
        p.hidden = p.getAttribute("data-metode-panel") !== method;
      });
      if (hiddenInput) hiddenInput.value = method;
    }

    tabs.forEach(function (t) {
      t.addEventListener("click", function () {
        select(t.getAttribute("data-metode-tab"));
      });
    });
  }

  function initResetPasswordDialog() {
    var dlg = document.getElementById("dlg-reset");
    if (!dlg) return;
    var idInput = document.getElementById("rs-id");
    var targetLabel = document.getElementById("rs-target-nama");
    var targetMeta = document.getElementById("rs-target-meta");
    var form = document.getElementById("form-reset");
    var pass1 = document.getElementById("rs-baru");
    var pass2 = document.getElementById("rs-baru2");

    function closeDlg() {
      if (typeof dlg.close === "function") dlg.close();
      else dlg.removeAttribute("open");
    }

    document.addEventListener("click", function (e) {
      var btn = e.target.closest("[data-open-reset]");
      if (!btn) return;
      if (idInput) idInput.value = btn.getAttribute("data-id") || "";
      if (targetLabel) targetLabel.textContent = btn.getAttribute("data-nama") || "";
      if (targetMeta) targetMeta.textContent = "@" + (btn.getAttribute("data-username") || "");
      if (form) form.reset();
      if (idInput) idInput.value = btn.getAttribute("data-id") || "";
      if (typeof dlg.showModal === "function") dlg.showModal();
      else dlg.setAttribute("open", "");
      if (pass1) pass1.focus();
    });

    dlg.querySelectorAll("[data-close-dlg]").forEach(function (b) {
      b.addEventListener("click", closeDlg);
    });
    dlg.addEventListener("click", function (e) {
      if (e.target === dlg) closeDlg();
    });

    if (form && pass1 && pass2) {
      form.addEventListener("submit", function (e) {
        if (pass1.value.length < 3) {
          e.preventDefault();
          showToast("Kata sandi baru minimal 3 karakter.", "peringatan");
          pass1.focus();
          return;
        }
        if (pass1.value !== pass2.value) {
          e.preventDefault();
          showToast("Ulangi kata sandi baru tidak sama.", "galat");
          pass2.focus();
        }
      });
    }
  }

  function formatRupiah(num) {
    return "Rp" + Math.round(Number(num) || 0).toLocaleString("id-ID");
  }

  function initAdminMenuDialog() {
    var dlg = document.getElementById("dlg-menu");
    if (!dlg) return;
    var form = document.getElementById("form-menu");
    var titleEl = document.getElementById("dlg-judul");
    var submitEl = document.getElementById("dlg-simpan");
    var idInput = document.getElementById("menu-id");
    var actionInput = document.getElementById("menu-aksi");
    var katSelect = document.getElementById("k");
    var blokSatuan = document.getElementById("blok-satuan");
    var blokPaket = document.getElementById("blok-paket");
    var inputDiskon = document.getElementById("diskon");

    function updatePackagePreview() {
      var checked = dlg.querySelectorAll(".cek-isi-paket:checked");
      var sum = 0;
      checked.forEach(function (cb) {
        sum += Number(cb.getAttribute("data-harga")) || 0;
      });
      var diskon = Math.min(80, Math.max(0, Number(inputDiskon ? inputDiskon.value : 0) || 0));
      var potongan = sum * (diskon / 100);
      var akhir = sum - potongan;
      var lIsi = document.getElementById("pak-label-isi");
      var lDis = document.getElementById("pak-label-diskon");
      var nNormal = document.getElementById("pak-normal");
      var nPot = document.getElementById("pak-potongan");
      var nAkhir = document.getElementById("pak-akhir");
      if (lIsi) lIsi.textContent = "Total isi (" + checked.length + " menu)";
      if (lDis) lDis.textContent = "Potongan " + diskon + "%";
      if (nNormal) nNormal.textContent = formatRupiah(sum);
      if (nPot) nPot.textContent = formatRupiah(potongan);
      if (nAkhir) nAkhir.textContent = formatRupiah(akhir);
    }

    function syncMode() {
      var isPaket = katSelect && katSelect.value === "Paket";
      if (blokSatuan) blokSatuan.hidden = Boolean(isPaket);
      if (blokPaket) blokPaket.hidden = !isPaket;
      var h = document.getElementById("h");
      var sat = document.getElementById("satuan");
      var stok = document.getElementById("stok");
      if (h) h.required = !isPaket;
      if (sat) sat.required = !isPaket;
      if (stok) stok.required = !isPaket;
      if (isPaket) updatePackagePreview();
    }

    function openDlg() {
      if (typeof dlg.showModal === "function") dlg.showModal();
      else dlg.setAttribute("open", "");
    }
    function closeDlg() {
      if (typeof dlg.close === "function") dlg.close();
      else dlg.removeAttribute("open");
    }

    var btnAdd = document.getElementById("buka-tambah");
    if (btnAdd) {
      btnAdd.addEventListener("click", function () {
        if (form) form.reset();
        if (idInput) idInput.value = "";
        if (actionInput) actionInput.value = "tambah";
        if (titleEl) titleEl.textContent = "Tambah menu";
        if (submitEl) submitEl.textContent = "Simpan menu";
        dlg.querySelectorAll(".cek-isi-paket").forEach(function (cb) { cb.checked = false; });
        syncMode();
        openDlg();
      });
    }

    document.addEventListener("click", function (e) {
      var btn = e.target.closest("[data-edit-menu]");
      if (!btn) return;
      if (form) form.reset();
      if (idInput) idInput.value = btn.getAttribute("data-id") || "";
      if (actionInput) actionInput.value = "ubah";
      if (titleEl) titleEl.textContent = "Ubah menu";
      if (submitEl) submitEl.textContent = "Simpan perubahan";
      var n = document.getElementById("n");
      var d = document.getElementById("d");
      var h = document.getElementById("h");
      var sat = document.getElementById("satuan");
      var stok = document.getElementById("stok");
      var mp = document.getElementById("min-porsi");
      if (n) n.value = btn.getAttribute("data-nama") || "";
      if (d) d.value = btn.getAttribute("data-deskripsi") || "";
      if (katSelect) katSelect.value = btn.getAttribute("data-kategori") || "Nasi Box";
      if (h) h.value = btn.getAttribute("data-harga") || "";
      if (sat) sat.value = btn.getAttribute("data-satuan") || "box";
      if (stok) stok.value = btn.getAttribute("data-stok") || "0";
      if (inputDiskon) inputDiskon.value = btn.getAttribute("data-diskon") || "10";
      if (mp) mp.value = btn.getAttribute("data-min-porsi") || "10";
      var rawIds = (btn.getAttribute("data-komponen") || "").split(",").filter(Boolean);
      dlg.querySelectorAll(".cek-isi-paket").forEach(function (cb) {
        cb.checked = rawIds.indexOf(cb.value) >= 0;
      });
      syncMode();
      openDlg();
    });

    if (katSelect) katSelect.addEventListener("change", syncMode);
    if (inputDiskon) inputDiskon.addEventListener("input", updatePackagePreview);
    dlg.addEventListener("change", function (e) {
      if (e.target.classList && e.target.classList.contains("cek-isi-paket")) {
        updatePackagePreview();
      }
    });
    dlg.querySelectorAll("[data-close-dlg]").forEach(function (b) {
      b.addEventListener("click", closeDlg);
    });
    dlg.addEventListener("click", function (e) {
      if (e.target === dlg) closeDlg();
    });
  }

  function initAll() {
    initFlashToasts();
    initPasswordToggles(document);
    initAuthCarousel();
    initHeroCarousel();
    initMobileNav();
    initReveal();
    initImageFallbacks();
    initConfirmForms();
    initLightboxes();
    initCopyButtons();
    initPrintButtons();
    initCompressUploads();
    initLoginHelpers();
    initCheckoutToggle();
    initPaymentTabs();
    initResetPasswordDialog();
    initAdminMenuDialog();
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", initAll);
  } else {
    initAll();
  }
})();
