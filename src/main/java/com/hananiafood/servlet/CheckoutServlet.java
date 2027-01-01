package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Keranjang;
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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * Controller MVC (pola PRG) untuk halaman checkout pelanggan (/checkout).
 */
@WebServlet(name = "CheckoutServlet", urlPatterns = {"/checkout"})
public class CheckoutServlet extends HttpServlet {

    private final KeranjangService keranjangService;
    private final PesananService pesananService;

    public CheckoutServlet() {
        this.keranjangService = new KeranjangService();
        this.pesananService = new PesananService();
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
        if (keranjang.isKosong()) {
            FlashUtil.setError(req, "Keranjang Anda masih kosong. Pilih menu terlebih dahulu.");
            resp.sendRedirect(req.getContextPath() + "/keranjang");
            return;
        }

        req.setAttribute("keranjang", keranjang);
        req.setAttribute("daftarItem", keranjang.getItems());
        req.setAttribute("totalKeranjang", keranjang.getTotalHarga());
        req.setAttribute("jumlahKeranjang", keranjang.getTotalItem());
        req.setAttribute("tglMinimal", pesananService.getTanggalMinimalCheckout().toString());
        req.setAttribute("tglDefault", pesananService.getTanggalDefaultCheckout().toString());

        req.getRequestDispatcher("/WEB-INF/views/checkout.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Pelanggan pelanggan = getPelangganAktif(req);
        if (pelanggan == null) {
            FlashUtil.setError(req, "Silakan masuk sebagai pelanggan terlebih dahulu.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String caraSerah = InputSanitizer.sanitasi(req.getParameter("caraSerah"));
        String noTelpPenerima = InputSanitizer.sanitasi(req.getParameter("noTelpPenerima"));
        String alamatKirim = InputSanitizer.sanitasi(req.getParameter("alamatKirim"));
        String tglStr = InputSanitizer.sanitasi(req.getParameter("tglButuh"));
        String jamStr = InputSanitizer.sanitasi(req.getParameter("jamButuh"));
        String catatanPesanan = InputSanitizer.sanitasi(req.getParameter("catatanPesanan"));
        String metode = InputSanitizer.sanitasi(req.getParameter("metode"));

        try {
            LocalDate tglButuh = parseDate(tglStr);
            LocalTime jamButuh = parseTime(jamStr);

            Pesanan pesanan = pesananService.checkout(
                    pelanggan, caraSerah, noTelpPenerima, alamatKirim,
                    tglButuh, jamButuh, catatanPesanan, metode
            );
            FlashUtil.setSuccess(req, "Pesanan " + pesanan.getNoInvoice() + " berhasil dibuat. Silakan selesaikan pembayaran.");
            resp.sendRedirect(req.getContextPath() + "/bayar?id=" + pesanan.getIdPesanan());
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
            resp.sendRedirect(req.getContextPath() + "/checkout");
        }
    }

    private LocalDate parseDate(String raw) {
        if (raw.isEmpty()) {
            throw new HananiaBusinessException("Tanggal acara / kirim wajib diisi.");
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException e) {
            throw new HananiaBusinessException("Format tanggal tidak valid.");
        }
    }

    private LocalTime parseTime(String raw) {
        if (raw.isEmpty()) {
            throw new HananiaBusinessException("Jam dibutuhkan wajib diisi.");
        }
        try {
            return LocalTime.parse(raw);
        } catch (DateTimeParseException e) {
            throw new HananiaBusinessException("Format jam tidak valid.");
        }
    }

    private Pelanggan getPelangganAktif(HttpServletRequest req) {
        Pengguna p = SessionManager.getInstance().getPengguna(req.getSession(false));
        return (p instanceof Pelanggan) ? (Pelanggan) p : null;
    }
}
