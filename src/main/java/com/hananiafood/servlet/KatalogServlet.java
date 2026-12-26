package com.hananiafood.servlet;

import com.hananiafood.model.KategoriMenu;
import com.hananiafood.model.Menu;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pengguna;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.KeranjangService;
import com.hananiafood.service.MenuService;
import com.hananiafood.util.FlashUtil;
import com.hananiafood.util.InputSanitizer;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Controller MVC untuk halaman beranda / katalog menu publik (/index).
 */
@WebServlet(name = "KatalogServlet", urlPatterns = {"/index"})
public class KatalogServlet extends HttpServlet {

    private final MenuService menuService;
    private final KeranjangService keranjangService;

    public KatalogServlet() {
        this.menuService = new MenuService();
        this.keranjangService = new KeranjangService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        FlashUtil.consumeFlash(req);

        String keyword = InputSanitizer.sanitasi(req.getParameter("q"));
        String katParam = InputSanitizer.sanitasi(req.getParameter("kategori"));

        List<KategoriMenu> daftarKategori = menuService.daftarKategori();
        Integer idKategoriFilter = null;
        String kategoriAktif = "";

        if (!katParam.isEmpty()) {
            Optional<KategoriMenu> katOpt = menuService.findKategoriByParam(katParam);
            if (katOpt.isPresent()) {
                idKategoriFilter = katOpt.get().getIdKategori();
                kategoriAktif = katOpt.get().getNamaKategori();
            }
        }

        List<Menu> daftarMenu = menuService.cariMenuTersedia(keyword, idKategoriFilter);
        String hargaMulai = hitungHargaMulai(menuService.cariMenuTersedia(null, null));

        Pengguna pengguna = SessionManager.getInstance().getPengguna(req.getSession(false));
        if (pengguna instanceof Pelanggan) {
            int jumlahKeranjang = keranjangService.getJumlahItemKeranjang(pengguna.getIdPengguna());
            req.setAttribute("jumlahKeranjang", jumlahKeranjang);
        }

        req.setAttribute("daftarKategori", daftarKategori);
        req.setAttribute("daftarMenu", daftarMenu);
        req.setAttribute("keyword", keyword);
        req.setAttribute("kategoriAktif", kategoriAktif);
        req.setAttribute("hargaMulai", hargaMulai);

        req.getRequestDispatcher("/WEB-INF/views/index.jsp").forward(req, resp);
    }

    private String hitungHargaMulai(List<Menu> semuaTersedia) {
        double minNasiBox = Double.MAX_VALUE;
        for (Menu m : semuaTersedia) {
            if (m.getKategori() != null && "Nasi Box".equalsIgnoreCase(m.getKategori().getNamaKategori())) {
                double harga = m.hitungHarga();
                if (harga > 0 && harga < minNasiBox) {
                    minNasiBox = harga;
                }
            }
        }
        if (minNasiBox == Double.MAX_VALUE) {
            return "Rp22.000";
        }
        NumberFormat nf = NumberFormat.getNumberInstance(new Locale("id", "ID"));
        nf.setMaximumFractionDigits(0);
        return "Rp" + nf.format(minNasiBox);
    }
}
