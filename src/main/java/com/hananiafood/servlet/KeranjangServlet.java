package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Keranjang;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pengguna;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.KeranjangService;
import com.hananiafood.util.FlashUtil;
import com.hananiafood.util.InputSanitizer;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Controller MVC (pola PRG) untuk pengelolaan keranjang belanja pelanggan (/keranjang).
 */
@WebServlet(name = "KeranjangServlet", urlPatterns = {"/keranjang"})
public class KeranjangServlet extends HttpServlet {

    private final KeranjangService keranjangService;

    public KeranjangServlet() {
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
        Keranjang keranjang = keranjangService.getKeranjangPelanggan(pelanggan);

        req.setAttribute("keranjang", keranjang);
        req.setAttribute("daftarItem", keranjang.getItems());
        req.setAttribute("totalKeranjang", keranjang.getTotalHarga());
        req.setAttribute("jumlahKeranjang", keranjang.getTotalItem());

        req.getRequestDispatcher("/WEB-INF/views/keranjang.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Pelanggan pelanggan = getPelangganAktif(req);
        if (pelanggan == null) {
            FlashUtil.setError(req, "Silakan masuk sebagai pelanggan untuk menggunakan keranjang.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String aksi = InputSanitizer.sanitasi(req.getParameter("aksi")).toLowerCase();
        String redirectParam = InputSanitizer.sanitasi(req.getParameter("redirect")).toLowerCase();
        String targetRedirect = req.getContextPath() + "/keranjang";

        try {
            if ("tambah".equals(aksi)) {
                int idMenu = parseIntRequired(req.getParameter("idMenu"), "ID menu tidak valid.");
                int qty = parseIntOrDefault(req.getParameter("jumlah"), 1);
                keranjangService.tambahKeKeranjang(pelanggan, idMenu, qty);
                FlashUtil.setSuccess(req, "Menu berhasil ditambahkan ke keranjang.");
                if ("index".equals(redirectParam)) {
                    targetRedirect = req.getContextPath() + "/index#menu";
                }
            } else if ("ubah".equals(aksi)) {
                int idMenu = parseIntRequired(req.getParameter("idMenu"), "ID menu tidak valid.");
                int qtyBaru = parseIntRequired(req.getParameter("jumlah"), "Jumlah pesanan tidak valid.");
                keranjangService.ubahJumlahItem(pelanggan, idMenu, qtyBaru);
                if (qtyBaru <= 0) {
                    FlashUtil.setSuccess(req, "Item dihapus dari keranjang.");
                } else {
                    FlashUtil.setSuccess(req, "Jumlah item keranjang diperbarui.");
                }
            } else if ("hapus".equals(aksi)) {
                int idMenu = parseIntRequired(req.getParameter("idMenu"), "ID menu tidak valid.");
                keranjangService.hapusItem(pelanggan, idMenu);
                FlashUtil.setSuccess(req, "Item berhasil dihapus dari keranjang.");
            } else if ("kosongkan".equals(aksi)) {
                keranjangService.kosongkanKeranjang(pelanggan);
                FlashUtil.setSuccess(req, "Keranjang berhasil dikosongkan.");
            } else {
                throw new HananiaBusinessException("Aksi keranjang tidak dikenali.");
            }
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
            if ("tambah".equals(aksi) && "index".equals(redirectParam)) {
                targetRedirect = req.getContextPath() + "/index#menu";
            }
        }

        resp.sendRedirect(targetRedirect);
    }

    private Pelanggan getPelangganAktif(HttpServletRequest req) {
        Pengguna pengguna = SessionManager.getInstance().getPengguna(req.getSession(false));
        return (pengguna instanceof Pelanggan) ? (Pelanggan) pengguna : null;
    }

    private int parseIntRequired(String raw, String errorMsg) {
        try {
            return Integer.parseInt(InputSanitizer.sanitasi(raw));
        } catch (NumberFormatException e) {
            throw new HananiaBusinessException(errorMsg);
        }
    }

    private int parseIntOrDefault(String raw, int defaultValue) {
        String bersih = InputSanitizer.sanitasi(raw);
        if (bersih.isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(bersih);
        } catch (NumberFormatException e) {
            throw new HananiaBusinessException("Jumlah pesanan tidak valid.");
        }
    }
}
