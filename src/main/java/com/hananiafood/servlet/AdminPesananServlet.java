package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Admin;
import com.hananiafood.model.Pengguna;
import com.hananiafood.model.Pesanan;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.PesananService;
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
 * Controller MVC (pola PRG) untuk manajemen seluruh pesanan oleh admin (/admin/pesanan).
 */
@WebServlet(name = "AdminPesananServlet", urlPatterns = {"/admin/pesanan"})
public class AdminPesananServlet extends HttpServlet {

    private final PesananService pesananService;

    public AdminPesananServlet() {
        this.pesananService = new PesananService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        FlashUtil.consumeFlash(req);

        String keyword = InputSanitizer.sanitasi(req.getParameter("q"));
        String statusFilter = InputSanitizer.sanitasi(req.getParameter("status"));

        List<Pesanan> daftarPesanan = pesananService.daftarSemuaPesananAdmin(statusFilter, keyword);
        req.setAttribute("daftarPesanan", daftarPesanan);
        req.setAttribute("keyword", keyword);
        req.setAttribute("statusFilter", statusFilter);
        req.setAttribute("daftarStatusValid", Pesanan.STATUS_VALID);

        req.getRequestDispatcher("/WEB-INF/views/admin-pesanan.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Pengguna pengguna = SessionManager.getInstance().getPengguna(req.getSession(false));
        if (!(pengguna instanceof Admin)) {
            FlashUtil.setError(req, "Akses ditolak. Hanya administrator yang dapat mengelola pesanan.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        Admin admin = (Admin) pengguna;

        String aksi = InputSanitizer.sanitasi(req.getParameter("aksi")).toLowerCase();
        String idParam = InputSanitizer.sanitasi(req.getParameter("idPesanan"));

        try {
            int idPesanan = Integer.parseInt(idParam);
            if ("ubah_status".equals(aksi)) {
                String statusBaru = req.getParameter("statusBaru");
                pesananService.ubahStatusAdmin(idPesanan, statusBaru);
                FlashUtil.setSuccess(req, "Status pesanan berhasil diperbarui menjadi '" + InputSanitizer.sanitasi(statusBaru) + "'.");
            } else if ("batal".equals(aksi)) {
                String alasan = req.getParameter("alasan");
                pesananService.batalkanPesanan(idPesanan, admin, alasan);
                FlashUtil.setSuccess(req, "Pesanan berhasil dibatalkan dan stok dikembalikan.");
            } else if ("selesai".equals(aksi)) {
                pesananService.konfirmasiSelesai(idPesanan, admin);
                FlashUtil.setSuccess(req, "Pesanan berhasil ditandai Selesai.");
            } else {
                throw new HananiaBusinessException("Aksi tidak dikenali.");
            }
        } catch (NumberFormatException e) {
            FlashUtil.setError(req, "ID pesanan tidak valid.");
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/admin/pesanan");
    }
}
