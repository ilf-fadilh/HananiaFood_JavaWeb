package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Admin;
import com.hananiafood.model.Pembayaran;
import com.hananiafood.model.Pengguna;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.PembayaranService;
import com.hananiafood.util.FlashUtil;
import com.hananiafood.util.InputSanitizer;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * Controller MVC (pola PRG) untuk verifikasi bukti pembayaran oleh admin (/admin/bayar).
 */
@WebServlet(name = "AdminBayarServlet", urlPatterns = {"/admin/bayar"})
public class AdminBayarServlet extends HttpServlet {

    private final PembayaranService pembayaranService;

    public AdminBayarServlet() {
        this.pembayaranService = new PembayaranService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        FlashUtil.consumeFlash(req);

        String keyword = InputSanitizer.sanitasi(req.getParameter("q"));
        String statusParam = InputSanitizer.sanitasi(req.getParameter("status"));
        String statusFilter = statusParam.isEmpty() ? Pembayaran.STATUS_MENUNGGU_VERIFIKASI : statusParam;

        List<Pembayaran> daftarPembayaran = pembayaranService.daftarPembayaranAdmin(statusFilter, keyword);
        req.setAttribute("daftarPembayaran", daftarPembayaran);
        req.setAttribute("keyword", keyword);
        req.setAttribute("statusFilter", statusFilter);

        req.getRequestDispatcher("/WEB-INF/views/admin-bayar.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Pengguna pengguna = SessionManager.getInstance().getPengguna(req.getSession(false));
        if (!(pengguna instanceof Admin)) {
            FlashUtil.setError(req, "Akses ditolak. Hanya administrator yang dapat memverifikasi pembayaran.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        Admin admin = (Admin) pengguna;

        String aksi = InputSanitizer.sanitasi(req.getParameter("aksi")).toLowerCase();
        String idParam = InputSanitizer.sanitasi(req.getParameter("idPembayaran"));

        try {
            int idPembayaran = Integer.parseInt(idParam);
            if ("terima".equals(aksi)) {
                String catatan = InputSanitizer.sanitasi(req.getParameter("catatanAdmin"));
                pembayaranService.verifikasiPembayaran(idPembayaran, admin, true, catatan);
                FlashUtil.setSuccess(req, "Pembayaran berhasil diterima. Pesanan siap masuk tahap produksi.");
            } else if ("tolak".equals(aksi)) {
                String catatan = InputSanitizer.sanitasi(req.getParameter("catatanAdmin"));
                pembayaranService.verifikasiPembayaran(idPembayaran, admin, false, catatan);
                FlashUtil.setSuccess(req, "Pembayaran ditolak. Pelanggan diminta mengunggah ulang bukti bayar.");
            } else {
                throw new HananiaBusinessException("Aksi verifikasi pembayaran tidak dikenali.");
            }
        } catch (NumberFormatException e) {
            FlashUtil.setError(req, "ID pembayaran tidak valid.");
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/admin/bayar");
    }
}
