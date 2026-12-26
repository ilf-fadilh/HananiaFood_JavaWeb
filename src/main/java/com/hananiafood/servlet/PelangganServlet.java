package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.service.PelangganService;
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
 * Controller MVC (pola PRG) untuk manajemen akun pelanggan oleh administrator.
 */
@WebServlet(name = "PelangganServlet", urlPatterns = {"/admin/pelanggan"})
public class PelangganServlet extends HttpServlet {

    private final PelangganService pelangganService;

    public PelangganServlet() {
        this.pelangganService = new PelangganService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        FlashUtil.consumeFlash(req);

        String keyword = InputSanitizer.sanitasi(req.getParameter("q"));
        String statusParam = InputSanitizer.sanitasi(req.getParameter("status")).toLowerCase();
        String statusFilter = ("aktif".equals(statusParam) || "nonaktif".equals(statusParam))
                ? statusParam
                : "semua";

        List<Pelanggan> daftarPelanggan = pelangganService.daftarPelanggan(keyword, statusFilter);
        req.setAttribute("daftarPelanggan", daftarPelanggan);
        req.setAttribute("keyword", keyword);
        req.setAttribute("statusFilter", statusFilter);

        req.getRequestDispatcher("/WEB-INF/views/admin-pelanggan.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String aksi = InputSanitizer.sanitasi(req.getParameter("aksi")).toLowerCase();
        String idParam = InputSanitizer.sanitasi(req.getParameter("idPelanggan"));

        try {
            int idPelanggan = Integer.parseInt(idParam);
            if ("aktivasi".equals(aksi)) {
                pelangganService.aktivasiAkun(idPelanggan);
                FlashUtil.setSuccess(req, "Akun pelanggan berhasil diaktifkan.");
            } else if ("nonaktifkan".equals(aksi)) {
                pelangganService.nonaktifkanAkun(idPelanggan);
                FlashUtil.setSuccess(req, "Akun pelanggan berhasil dinonaktifkan.");
            } else if ("reset_password".equals(aksi)) {
                String passwordBaru = req.getParameter("passwordBaru");
                pelangganService.resetPassword(idPelanggan, passwordBaru);
                FlashUtil.setSuccess(req, "Kata sandi pelanggan berhasil direset.");
            } else {
                throw new HananiaBusinessException("Aksi tidak dikenali.");
            }
        } catch (NumberFormatException e) {
            FlashUtil.setError(req, "ID pelanggan tidak valid.");
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/admin/pelanggan");
    }
}
