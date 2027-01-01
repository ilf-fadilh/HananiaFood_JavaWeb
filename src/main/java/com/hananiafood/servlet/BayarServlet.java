package com.hananiafood.servlet;

import com.hananiafood.exception.AksesDitolakException;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pembayaran;
import com.hananiafood.model.Pengguna;
import com.hananiafood.model.Pesanan;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.KeranjangService;
import com.hananiafood.service.PembayaranService;
import com.hananiafood.service.PesananService;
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

/**
 * Controller MVC (pola PRG) untuk instruksi pembayaran & unggah bukti bayar (/bayar).
 */
@WebServlet(name = "BayarServlet", urlPatterns = {"/bayar"})
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 6 * 1024 * 1024)
public class BayarServlet extends HttpServlet {

    private final PesananService pesananService;
    private final PembayaranService pembayaranService;
    private final KeranjangService keranjangService;

    public BayarServlet() {
        this.pesananService = new PesananService();
        this.pembayaranService = new PembayaranService();
        this.keranjangService = new KeranjangService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Pelanggan pelanggan = getPelangganAktif(req);
        if (pelanggan == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        FlashUtil.consumeFlash(req);
        String idParam = InputSanitizer.sanitasi(req.getParameter("id"));
        try {
            int idPesanan = Integer.parseInt(idParam);
            Pesanan pesanan = pesananService.getDetailPesanan(idPesanan, pelanggan);
            Pembayaran pembayaran = pembayaranService.getPembayaranPesanan(idPesanan, pelanggan);
            int jumlahKeranjang = keranjangService.getJumlahItemKeranjang(pelanggan.getIdPengguna());

            req.setAttribute("pesanan", pesanan);
            req.setAttribute("pembayaran", pembayaran);
            req.setAttribute("jumlahKeranjang", jumlahKeranjang);
            req.getRequestDispatcher("/WEB-INF/views/bayar.jsp").forward(req, resp);
        } catch (NumberFormatException e) {
            FlashUtil.setError(req, "ID pesanan tidak valid.");
            resp.sendRedirect(req.getContextPath() + "/pesanan");
        } catch (HananiaBusinessException e) {
            FlashUtil.setError(req, e.getMessage());
            resp.sendRedirect(req.getContextPath() + "/pesanan");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Pelanggan pelanggan = getPelangganAktif(req);
        if (pelanggan == null) {
            FlashUtil.setError(req, "Silakan masuk sebagai pelanggan terlebih dahulu.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String idParam = InputSanitizer.sanitasi(req.getParameter("idPesanan"));
        int idPesanan;
        try {
            idPesanan = Integer.parseInt(idParam);
        } catch (NumberFormatException e) {
            FlashUtil.setError(req, "ID pesanan tidak valid.");
            resp.sendRedirect(req.getContextPath() + "/pesanan");
            return;
        }

        try {
            Part filePart = req.getPart("bukti");
            String namaPengirim = InputSanitizer.sanitasi(req.getParameter("namaPengirim"));
            String catatanPengirim = InputSanitizer.sanitasi(req.getParameter("catatanPengirim"));
            String metode = InputSanitizer.sanitasi(req.getParameter("metode"));

            pembayaranService.unggahBuktiBayar(idPesanan, pelanggan, filePart, namaPengirim, catatanPengirim, metode);
            FlashUtil.setSuccess(req, "Bukti pembayaran berhasil diunggah. Menunggu verifikasi admin.");
        } catch (AksesDitolakException e) {
            FlashUtil.setError(req, e.getMessage());
            resp.sendRedirect(req.getContextPath() + "/pesanan");
            return;
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
        } catch (IllegalStateException e) {
            FlashUtil.setError(req, "Ukuran file bukti pembayaran melebihi batas maksimal 5 MB.");
        }

        resp.sendRedirect(req.getContextPath() + "/bayar?id=" + idPesanan);
    }

    private Pelanggan getPelangganAktif(HttpServletRequest req) {
        Pengguna p = SessionManager.getInstance().getPengguna(req.getSession(false));
        return (p instanceof Pelanggan) ? (Pelanggan) p : null;
    }
}
