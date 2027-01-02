package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Admin;
import com.hananiafood.model.Kurir;
import com.hananiafood.model.Pengguna;
import com.hananiafood.model.Pengiriman;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.PengirimanService;
import com.hananiafood.util.FlashUtil;
import com.hananiafood.util.InputSanitizer;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Controller MVC (pola PRG) untuk penugasan kurir dan verifikasi bukti antar (/admin/kirim).
 */
@WebServlet(name = "AdminKirimServlet", urlPatterns = {"/admin/kirim"})
public class AdminKirimServlet extends HttpServlet {

    private final PengirimanService pengirimanService;

    public AdminKirimServlet() {
        this.pengirimanService = new PengirimanService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        FlashUtil.consumeFlash(req);

        String keyword = InputSanitizer.sanitasi(req.getParameter("q"));
        String statusFilter = InputSanitizer.sanitasi(req.getParameter("status"));

        List<Pengiriman> daftarPengiriman = pengirimanService.daftarPengirimanAdmin(statusFilter, keyword);
        List<Kurir> daftarKurir = pengirimanService.daftarKurirAktif();

        req.setAttribute("daftarPengiriman", daftarPengiriman);
        req.setAttribute("daftarKurir", daftarKurir);
        req.setAttribute("keyword", keyword);
        req.setAttribute("statusFilter", statusFilter);
        req.setAttribute("daftarStatusKirim", Pengiriman.STATUS_KIRIM_VALID);

        req.getRequestDispatcher("/WEB-INF/views/admin-kirim.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Pengguna pengguna = SessionManager.getInstance().getPengguna(req.getSession(false));
        if (!(pengguna instanceof Admin)) {
            FlashUtil.setError(req, "Akses ditolak. Hanya administrator yang dapat mengelola pengiriman.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        Admin admin = (Admin) pengguna;

        String aksi = InputSanitizer.sanitasi(req.getParameter("aksi")).toLowerCase();

        try {
            if ("tugaskan".equals(aksi)) {
                int idPesanan = parseIntRequired(req.getParameter("idPesanan"), "ID pesanan tidak valid.");
                int idKurir = parseIntRequired(req.getParameter("idKurir"), "Pilihan kurir tidak valid.");
                LocalDate jadwalKirim = parseDateOptional(req.getParameter("jadwalKirim"));
                LocalTime estimasiTiba = parseTimeOptional(req.getParameter("estimasiTiba"));
                String catatan = req.getParameter("catatanKirim");

                pengirimanService.tugaskanKurir(idPesanan, idKurir, admin, jadwalKirim, estimasiTiba, catatan);
                FlashUtil.setSuccess(req, "Kurir berhasil ditugaskan dan status pesanan menjadi Dikirim.");
            } else if ("verifikasi_terima".equals(aksi)) {
                int idPengiriman = parseIntRequired(req.getParameter("idPengiriman"), "ID pengiriman tidak valid.");
                pengirimanService.verifikasiBuktiAntar(idPengiriman, admin, true, null);
                FlashUtil.setSuccess(req, "Bukti pengiriman diverifikasi. Status pesanan menjadi Terkirim.");
            } else if ("verifikasi_tolak".equals(aksi)) {
                int idPengiriman = parseIntRequired(req.getParameter("idPengiriman"), "ID pengiriman tidak valid.");
                String alasan = req.getParameter("alasanTolak");
                pengirimanService.verifikasiBuktiAntar(idPengiriman, admin, false, alasan);
                FlashUtil.setSuccess(req, "Bukti antar ditolak. Kurir diminta mengunggah ulang foto bukti.");
            } else if ("selesai".equals(aksi)) {
                int idPesanan = parseIntRequired(req.getParameter("idPesanan"), "ID pesanan tidak valid.");
                pengirimanService.selesaikanPengirimanAdmin(idPesanan, admin);
                FlashUtil.setSuccess(req, "Pesanan berhasil ditandai Selesai.");
            } else {
                throw new HananiaBusinessException("Aksi pengiriman tidak dikenali.");
            }
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/admin/kirim");
    }

    private int parseIntRequired(String raw, String msg) {
        try {
            return Integer.parseInt(InputSanitizer.sanitasi(raw));
        } catch (NumberFormatException e) {
            throw new HananiaBusinessException(msg);
        }
    }

    private LocalDate parseDateOptional(String raw) {
        String bersih = InputSanitizer.sanitasi(raw);
        if (bersih.isEmpty()) return null;
        try {
            return LocalDate.parse(bersih);
        } catch (DateTimeParseException e) {
            throw new HananiaBusinessException("Format tanggal kirim tidak valid.");
        }
    }

    private LocalTime parseTimeOptional(String raw) {
        String bersih = InputSanitizer.sanitasi(raw);
        if (bersih.isEmpty()) return null;
        try {
            return LocalTime.parse(bersih);
        } catch (DateTimeParseException e) {
            throw new HananiaBusinessException("Format estimasi tiba tidak valid.");
        }
    }
}
