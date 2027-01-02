package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Admin;
import com.hananiafood.model.Pengguna;
import com.hananiafood.model.Produksi;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.PesananService;
import com.hananiafood.service.ProduksiService;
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
import java.util.Map;

/**
 * Controller MVC (pola PRG) untuk manajemen produksi dan pengemasan dapur (/admin/produksi).
 */
@WebServlet(name = "AdminProduksiServlet", urlPatterns = {"/admin/produksi"})
public class AdminProduksiServlet extends HttpServlet {

    private final ProduksiService produksiService;
    private final PesananService pesananService;

    public AdminProduksiServlet() {
        this.produksiService = new ProduksiService();
        this.pesananService = new PesananService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        FlashUtil.consumeFlash(req);

        String keyword = InputSanitizer.sanitasi(req.getParameter("q"));
        String statusFilter = InputSanitizer.sanitasi(req.getParameter("status"));

        Map<String, Integer> rekapDapur = produksiService.rekapKebutuhanDapur();
        List<Produksi> daftarProduksi = produksiService.daftarAntreanProduksi(statusFilter, keyword);

        req.setAttribute("rekapDapur", rekapDapur);
        req.setAttribute("daftarProduksi", daftarProduksi);
        req.setAttribute("keyword", keyword);
        req.setAttribute("statusFilter", statusFilter);
        req.setAttribute("daftarStatusProduksi", Produksi.STATUS_VALID);

        req.getRequestDispatcher("/WEB-INF/views/admin-produksi.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Pengguna pengguna = SessionManager.getInstance().getPengguna(req.getSession(false));
        if (!(pengguna instanceof Admin)) {
            FlashUtil.setError(req, "Akses ditolak. Hanya administrator yang dapat mengelola produksi.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        Admin admin = (Admin) pengguna;

        String aksi = InputSanitizer.sanitasi(req.getParameter("aksi")).toLowerCase();

        try {
            if ("mulai".equals(aksi) || "jadwalkan".equals(aksi)) {
                int idPesanan = parseIntRequired(req.getParameter("idPesanan"), "ID pesanan tidak valid.");
                LocalDate tglProduksi = parseDateRequired(req.getParameter("jadwalProduksi"), "Tanggal produksi wajib diisi.");
                LocalTime jamMulai = parseTimeOptional(req.getParameter("jamMulai"));
                LocalTime estimasiSelesai = parseTimeOptional(req.getParameter("estimasiSelesai"));
                String catatan = req.getParameter("catatanHasil");

                produksiService.jadwalkanProduksi(idPesanan, admin, tglProduksi, jamMulai, estimasiSelesai, catatan);
                FlashUtil.setSuccess(req, "Produksi berhasil dijadwalkan dan dimulai.");
            } else if ("selesai".equals(aksi)) {
                String idProduksiParam = InputSanitizer.sanitasi(req.getParameter("idProduksi"));
                String catatan = req.getParameter("catatanHasil");
                if (!idProduksiParam.isEmpty()) {
                    int idProduksi = parseIntRequired(idProduksiParam, "ID produksi tidak valid.");
                    produksiService.updateStatusProduksi(idProduksi, admin, Produksi.STATUS_SELESAI_DIKEMAS, catatan);
                } else {
                    int idPesanan = parseIntRequired(req.getParameter("idPesanan"), "ID pesanan tidak valid.");
                    produksiService.selesaikanProduksiByPesanan(idPesanan, admin, catatan);
                }
                FlashUtil.setSuccess(req, "Produksi selesai dikemas. Status pesanan diperbarui otomatis.");
            } else if ("ubah_status".equals(aksi)) {
                int idProduksi = parseIntRequired(req.getParameter("idProduksi"), "ID produksi tidak valid.");
                String statusBaru = req.getParameter("statusBaru");
                String catatan = req.getParameter("catatanHasil");
                produksiService.updateStatusProduksi(idProduksi, admin, statusBaru, catatan);
                FlashUtil.setSuccess(req, "Status produksi berhasil diperbarui.");
            } else if ("sudah_diambil".equals(aksi)) {
                int idPesanan = parseIntRequired(req.getParameter("idPesanan"), "ID pesanan tidak valid.");
                pesananService.konfirmasiSelesai(idPesanan, admin);
                FlashUtil.setSuccess(req, "Pesanan ambil sendiri ditandai Selesai.");
            } else {
                throw new HananiaBusinessException("Aksi produksi tidak dikenali.");
            }
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/admin/produksi");
    }

    private int parseIntRequired(String raw, String msg) {
        try {
            return Integer.parseInt(InputSanitizer.sanitasi(raw));
        } catch (NumberFormatException e) {
            throw new HananiaBusinessException(msg);
        }
    }

    private LocalDate parseDateRequired(String raw, String msg) {
        String bersih = InputSanitizer.sanitasi(raw);
        if (bersih.isEmpty()) {
            throw new HananiaBusinessException(msg);
        }
        try {
            return LocalDate.parse(bersih);
        } catch (DateTimeParseException e) {
            throw new HananiaBusinessException("Format tanggal produksi tidak valid.");
        }
    }

    private LocalTime parseTimeOptional(String raw) {
        String bersih = InputSanitizer.sanitasi(raw);
        if (bersih.isEmpty()) {
            return null;
        }
        try {
            return LocalTime.parse(bersih);
        } catch (DateTimeParseException e) {
            throw new HananiaBusinessException("Format jam tidak valid.");
        }
    }
}
