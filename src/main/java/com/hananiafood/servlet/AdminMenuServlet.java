package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.KategoriMenu;
import com.hananiafood.model.Menu;
import com.hananiafood.model.MenuSatuan;
import com.hananiafood.service.MenuService;
import com.hananiafood.util.FlashUtil;
import com.hananiafood.util.InputSanitizer;
import com.hananiafood.util.PrivateFileUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Controller MVC (pola PRG) untuk manajemen katalog menu satuan & paket catering oleh admin.
 */
@WebServlet(name = "AdminMenuServlet", urlPatterns = {"/admin/menu"})
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 6 * 1024 * 1024)
public class AdminMenuServlet extends HttpServlet {

    private final MenuService menuService;

    public AdminMenuServlet() {
        this.menuService = new MenuService();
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

        List<Menu> semuaMenu = menuService.cariSemuaMenuAdmin(null, null);
        long totalTersedia = semuaMenu.stream().filter(Menu::isTersedia).count();
        long totalKosong = semuaMenu.size() - totalTersedia;

        List<Menu> daftarMenu = (keyword.isEmpty() && idKategoriFilter == null)
                ? semuaMenu
                : menuService.cariSemuaMenuAdmin(keyword, idKategoriFilter);
        List<MenuSatuan> daftarMenuSatuan = menuService.daftarMenuSatuan();

        req.setAttribute("daftarMenu", daftarMenu);
        req.setAttribute("daftarKategori", daftarKategori);
        req.setAttribute("daftarMenuSatuan", daftarMenuSatuan);
        req.setAttribute("keyword", keyword);
        req.setAttribute("kategoriAktif", kategoriAktif);
        req.setAttribute("totalMenu", semuaMenu.size());
        req.setAttribute("totalTersedia", totalTersedia);
        req.setAttribute("totalKosong", totalKosong);

        req.getRequestDispatcher("/WEB-INF/views/admin-menu.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String aksi = InputSanitizer.sanitasi(req.getParameter("aksi")).toLowerCase();

        try {
            if ("tambah".equals(aksi)) {
                handleTambah(req);
            } else if ("ubah".equals(aksi)) {
                handleUbah(req);
            } else if ("hapus".equals(aksi)) {
                int idMenu = parseIntRequired(req.getParameter("idMenu"), "ID menu tidak valid.");
                menuService.hapusMenu(idMenu);
                FlashUtil.setSuccess(req, "Menu berhasil dihapus.");
            } else if ("toggle_tersedia".equals(aksi)) {
                int idMenu = parseIntRequired(req.getParameter("idMenu"), "ID menu tidak valid.");
                boolean statusBaru = menuService.toggleTersedia(idMenu);
                FlashUtil.setSuccess(req, statusBaru ? "Menu diaktifkan kembali (Tersedia)." : "Menu ditandai Kosong / tidak tersedia.");
            } else if ("tambah_kategori".equals(aksi)) {
                String namaKategori = req.getParameter("namaKategori");
                KategoriMenu kat = menuService.tambahKategori(namaKategori);
                FlashUtil.setSuccess(req, "Kategori '" + kat.getNamaKategori() + "' berhasil ditambahkan.");
            } else {
                throw new HananiaBusinessException("Aksi manajemen menu tidak dikenali.");
            }
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
        } catch (IllegalStateException e) {
            FlashUtil.setError(req, "Ukuran file unggahan melebihi batas maksimal 5 MB.");
        }

        resp.sendRedirect(req.getContextPath() + "/admin/menu");
    }

    private void handleTambah(HttpServletRequest req) throws ServletException, IOException {
        String nama = req.getParameter("nama");
        String deskripsi = req.getParameter("deskripsi");
        KategoriMenu kategori = resolveKategoriWajib(req.getParameter("kategori"));
        String fotoPath = uploadFotoOpsional(req);

        if (isKategoriPaket(kategori)) {
            double diskon = parseDoubleOrDefault(req.getParameter("diskonPersen"), 0.0, "Nilai diskon tidak valid.");
            int minPorsi = parseIntOrDefault(req.getParameter("minimalPorsi"), 1, "Minimal porsi tidak valid.");
            List<Integer> komponenIds = parseKomponenIds(req.getParameterValues("komponenIds"));
            menuService.simpanPaketCatering(
                    nama, kategori.getIdKategori(), deskripsi, diskon, minPorsi, komponenIds, fotoPath
            );
            FlashUtil.setSuccess(req, "Paket catering baru berhasil ditambahkan.");
        } else {
            double harga = parseDoubleRequired(req.getParameter("hargaDasar"), "Harga menu tidak valid.");
            String satuan = req.getParameter("satuan");
            int stok = parseIntOrDefault(req.getParameter("stok"), 0, "Stok tidak valid.");
            menuService.simpanMenuSatuan(
                    nama, kategori.getIdKategori(), deskripsi, harga, satuan, stok, fotoPath
            );
            FlashUtil.setSuccess(req, "Menu satuan baru berhasil ditambahkan.");
        }
    }

    private void handleUbah(HttpServletRequest req) throws ServletException, IOException {
        int idMenu = parseIntRequired(req.getParameter("idMenu"), "ID menu tidak valid.");
        String nama = req.getParameter("nama");
        String deskripsi = req.getParameter("deskripsi");
        KategoriMenu kategori = resolveKategoriWajib(req.getParameter("kategori"));
        String fotoPathBaru = uploadFotoOpsional(req);

        if (isKategoriPaket(kategori)) {
            double diskon = parseDoubleOrDefault(req.getParameter("diskonPersen"), 0.0, "Nilai diskon tidak valid.");
            int minPorsi = parseIntOrDefault(req.getParameter("minimalPorsi"), 1, "Minimal porsi tidak valid.");
            List<Integer> komponenIds = parseKomponenIds(req.getParameterValues("komponenIds"));
            menuService.ubahPaketCatering(
                    idMenu, nama, kategori.getIdKategori(), deskripsi, diskon, minPorsi, komponenIds, fotoPathBaru
            );
            FlashUtil.setSuccess(req, "Paket catering berhasil diperbarui.");
        } else {
            double harga = parseDoubleRequired(req.getParameter("hargaDasar"), "Harga menu tidak valid.");
            String satuan = req.getParameter("satuan");
            int stok = parseIntOrDefault(req.getParameter("stok"), 0, "Stok tidak valid.");
            menuService.ubahMenuSatuan(
                    idMenu, nama, kategori.getIdKategori(), deskripsi, harga, satuan, stok, fotoPathBaru
            );
            FlashUtil.setSuccess(req, "Menu satuan berhasil diperbarui.");
        }
    }

    private KategoriMenu resolveKategoriWajib(String katParam) {
        return menuService.findKategoriByParam(katParam)
                .orElseThrow(() -> new HananiaBusinessException("Kategori menu tidak ditemukan."));
    }

    private boolean isKategoriPaket(KategoriMenu kategori) {
        return kategori != null && "Paket".equalsIgnoreCase(kategori.getNamaKategori());
    }

    private String uploadFotoOpsional(HttpServletRequest req) throws ServletException, IOException {
        String contentType = req.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("multipart/")) {
            return null;
        }
        Part fotoPart = req.getPart("foto");
        if (fotoPart == null || fotoPart.getSize() <= 0) {
            return null;
        }
        return PrivateFileUtil.savePrivateFile(fotoPart, "menu", false);
    }

    private List<Integer> parseKomponenIds(String[] rawIds) {
        List<Integer> ids = new ArrayList<>();
        if (rawIds == null) {
            return ids;
        }
        for (String raw : rawIds) {
            String bersih = InputSanitizer.sanitasi(raw);
            if (bersih.isEmpty()) {
                continue;
            }
            try {
                ids.add(Integer.parseInt(bersih));
            } catch (NumberFormatException e) {
                throw new HananiaBusinessException("Komponen paket yang dipilih tidak valid.");
            }
        }
        return ids;
    }

    private int parseIntRequired(String raw, String errorMsg) {
        try {
            return Integer.parseInt(InputSanitizer.sanitasi(raw));
        } catch (NumberFormatException e) {
            throw new HananiaBusinessException(errorMsg);
        }
    }

    private int parseIntOrDefault(String raw, int defaultVal, String errorMsg) {
        String bersih = InputSanitizer.sanitasi(raw);
        if (bersih.isEmpty()) {
            return defaultVal;
        }
        try {
            return Integer.parseInt(bersih);
        } catch (NumberFormatException e) {
            throw new HananiaBusinessException(errorMsg);
        }
    }

    private double parseDoubleRequired(String raw, String errorMsg) {
        try {
            return Double.parseDouble(InputSanitizer.sanitasi(raw));
        } catch (NumberFormatException e) {
            throw new HananiaBusinessException(errorMsg);
        }
    }

    private double parseDoubleOrDefault(String raw, double defaultVal, String errorMsg) {
        String bersih = InputSanitizer.sanitasi(raw);
        if (bersih.isEmpty()) {
            return defaultVal;
        }
        try {
            return Double.parseDouble(bersih);
        } catch (NumberFormatException e) {
            throw new HananiaBusinessException(errorMsg);
        }
    }
}
