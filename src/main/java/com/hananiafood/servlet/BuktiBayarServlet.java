package com.hananiafood.servlet;

import com.hananiafood.exception.AksesDitolakException;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Pengguna;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.PembayaranService;
import com.hananiafood.util.InputSanitizer;
import com.hananiafood.util.PrivateFileUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Servlet privat terproteksi IDOR untuk men-stream file bukti pembayaran (/bukti-bayar).
 * Hanya dapat diakses oleh admin atau pelanggan pemilik pesanan terkait.
 */
@WebServlet(name = "BuktiBayarServlet", urlPatterns = {"/bukti-bayar"})
public class BuktiBayarServlet extends HttpServlet {

    private final PembayaranService pembayaranService;

    public BuktiBayarServlet() {
        this.pembayaranService = new PembayaranService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Pengguna pengguna = SessionManager.getInstance().getPengguna(req.getSession(false));
        if (pengguna == null) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Silakan masuk terlebih dahulu.");
            return;
        }

        String idParam = InputSanitizer.sanitasi(req.getParameter("id"));
        String pesananParam = InputSanitizer.sanitasi(req.getParameter("pesanan"));

        if (idParam.isEmpty() && pesananParam.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Parameter id atau pesanan wajib diisi.");
            return;
        }

        try {
            String path;
            if (!idParam.isEmpty()) {
                int idPembayaran = Integer.parseInt(idParam);
                path = pembayaranService.getBuktiPathAuthorized(idPembayaran, pengguna);
            } else {
                int idPesanan = Integer.parseInt(pesananParam);
                path = pembayaranService.getBuktiPathAuthorizedByPesanan(idPesanan, pengguna);
            }

            if (path == null || path.isBlank()) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Bukti pembayaran belum diunggah.");
                return;
            }
            if (!path.startsWith("bukti-bayar/") || path.contains("..")) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Akses file tidak diizinkan.");
                return;
            }
            PrivateFileUtil.streamPrivateFile(resp, path);
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Parameter ID tidak valid.");
        } catch (AksesDitolakException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (HananiaBusinessException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        }
    }
}
