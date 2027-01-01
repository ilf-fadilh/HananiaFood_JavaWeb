package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pengguna;
import com.hananiafood.model.Pesanan;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.KeranjangService;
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
 * Controller MVC (pola PRG) untuk riwayat & pelacakan pesanan pelanggan (/pesanan).
 */
@WebServlet(name = "PesananServlet", urlPatterns = {"/pesanan"})
public class PesananServlet extends HttpServlet {

    private final PesananService pesananService;
    private final KeranjangService keranjangService;

    public PesananServlet() {
        this.pesananService = new PesananService();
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
        String statusParam = InputSanitizer.sanitasi(req.getParameter("status"));
        if (statusParam.isEmpty()) {
            statusParam = InputSanitizer.sanitasi(req.getParameter("filter"));
        }
        if (statusParam.isEmpty()) {
            statusParam = "semua";
        }

        List<Pesanan> daftarPesanan = pesananService.daftarPesananPelanggan(pelanggan.getIdPengguna(), statusParam);
        int jumlahKeranjang = keranjangService.getJumlahItemKeranjang(pelanggan.getIdPengguna());

        req.setAttribute("daftarPesanan", daftarPesanan);
        req.setAttribute("statusFilter", statusParam);
        req.setAttribute("jumlahKeranjang", jumlahKeranjang);

        req.getRequestDispatcher("/WEB-INF/views/pesanan.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Pelanggan pelanggan = getPelangganAktif(req);
        if (pelanggan == null) {
            FlashUtil.setError(req, "Silakan masuk sebagai pelanggan terlebih dahulu.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String aksi = InputSanitizer.sanitasi(req.getParameter("aksi")).toLowerCase();
        String idParam = InputSanitizer.sanitasi(req.getParameter("idPesanan"));

        try {
            int idPesanan = Integer.parseInt(idParam);
            if ("batal".equals(aksi)) {
                String alasan = req.getParameter("alasan");
                pesananService.batalkanPesanan(idPesanan, pelanggan, alasan);
                FlashUtil.setSuccess(req, "Pesanan berhasil dibatalkan dan stok menu telah dikembalikan.");
            } else if ("selesai".equals(aksi)) {
                pesananService.konfirmasiSelesai(idPesanan, pelanggan);
                FlashUtil.setSuccess(req, "Terima kasih! Pesanan Anda telah ditandai Selesai.");
            } else {
                throw new HananiaBusinessException("Aksi pesanan tidak dikenali.");
            }
        } catch (NumberFormatException e) {
            FlashUtil.setError(req, "ID pesanan tidak valid.");
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/pesanan");
    }

    private Pelanggan getPelangganAktif(HttpServletRequest req) {
        Pengguna p = SessionManager.getInstance().getPengguna(req.getSession(false));
        return (p instanceof Pelanggan) ? (Pelanggan) p : null;
    }
}
