package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Kurir;
import com.hananiafood.model.Pengguna;
import com.hananiafood.model.Pengiriman;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.PengirimanService;
import com.hananiafood.util.FlashUtil;
import com.hananiafood.util.InputSanitizer;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Controller MVC (pola PRG) untuk halaman tugas antar kurir dan unggah bukti antar (/kurir).
 */
@WebServlet(name = "KurirServlet", urlPatterns = {"/kurir"})
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 6 * 1024 * 1024)
public class KurirServlet extends HttpServlet {

    private final PengirimanService pengirimanService;

    public KurirServlet() {
        this.pengirimanService = new PengirimanService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Kurir kurir = getKurirAktif(req);
        if (kurir == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        FlashUtil.consumeFlash(req);
        String tabParam = InputSanitizer.sanitasi(req.getParameter("tab")).toLowerCase();
        if (!"aktif".equals(tabParam) && !"menunggu".equals(tabParam) && !"riwayat".equals(tabParam)) {
            tabParam = "aktif";
        }

        List<Pengiriman> daftarTugas = pengirimanService.daftarTugasKurir(kurir.getIdPengguna(), tabParam);
        int[] kpi = pengirimanService.hitungKpiKurir(kurir.getIdPengguna());

        req.setAttribute("daftarTugas", daftarTugas);
        req.setAttribute("tabAktif", tabParam);
        req.setAttribute("countAktif", kpi[0]);
        req.setAttribute("countMenunggu", kpi[1]);
        req.setAttribute("countSelesai", kpi[2]);

        req.getRequestDispatcher("/WEB-INF/views/kurir.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Kurir kurir = getKurirAktif(req);
        if (kurir == null) {
            FlashUtil.setError(req, "Silakan masuk sebagai kurir terlebih dahulu.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String aksi = InputSanitizer.sanitasi(req.getParameter("aksi")).toLowerCase();
        String targetRedirect = req.getContextPath() + "/kurir";

        try {
            int idPengiriman = parseIntRequired(req.getParameter("idPengiriman"), "ID pengiriman tidak valid.");
            if ("mulai_antar".equals(aksi)) {
                pengirimanService.mulaiAntar(idPengiriman, kurir);
                FlashUtil.setSuccess(req, "Pengantaran dimulai.");
            } else if ("estimasi".equals(aksi)) {
                LocalTime estimasi = parseTimeRequired(req.getParameter("estimasiTiba"));
                pengirimanService.perbaruiEstimasi(idPengiriman, kurir, estimasi);
                FlashUtil.setSuccess(req, "Estimasi tiba berhasil diperbarui.");
            } else if ("upload_bukti".equals(aksi)) {
                Part filePart = req.getPart("buktiAntar");
                String catatan = req.getParameter("catatanSerahTerima");
                pengirimanService.unggahBuktiAntar(idPengiriman, kurir, filePart, catatan);
                FlashUtil.setSuccess(req, "Bukti pengiriman berhasil dikirim. Menunggu verifikasi admin.");
                targetRedirect = req.getContextPath() + "/kurir?tab=menunggu";
            } else {
                throw new HananiaBusinessException("Aksi kurir tidak dikenali.");
            }
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
        } catch (IllegalStateException e) {
            FlashUtil.setError(req, "Ukuran foto bukti antar melebihi batas maksimal 5 MB.");
        }

        resp.sendRedirect(targetRedirect);
    }

    private Kurir getKurirAktif(HttpServletRequest req) {
        Pengguna p = SessionManager.getInstance().getPengguna(req.getSession(false));
        return (p instanceof Kurir) ? (Kurir) p : null;
    }

    private int parseIntRequired(String raw, String msg) {
        try {
            return Integer.parseInt(InputSanitizer.sanitasi(raw));
        } catch (NumberFormatException e) {
            throw new HananiaBusinessException(msg);
        }
    }

    private LocalTime parseTimeRequired(String raw) {
        String bersih = InputSanitizer.sanitasi(raw);
        if (bersih.isEmpty()) {
            throw new HananiaBusinessException("Estimasi tiba wajib diisi.");
        }
        try {
            return LocalTime.parse(bersih);
        } catch (DateTimeParseException e) {
            throw new HananiaBusinessException("Format estimasi tiba tidak valid.");
        }
    }
}
