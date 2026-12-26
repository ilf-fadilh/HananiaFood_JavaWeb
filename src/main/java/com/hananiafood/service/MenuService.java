package com.hananiafood.service;

import com.hananiafood.dao.KategoriMenuDAO;
import com.hananiafood.dao.MenuDAO;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.KategoriMenu;
import com.hananiafood.model.Menu;
import com.hananiafood.model.MenuSatuan;
import com.hananiafood.model.PaketCatering;
import com.hananiafood.util.InputSanitizer;
import com.hananiafood.util.PrivateFileUtil;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Layanan bisnis untuk katalog publik dan manajemen CRUD menu satuan & paket catering.
 */
public class MenuService {

    private final KategoriMenuDAO kategoriDAO;
    private final MenuDAO menuDAO;

    public MenuService() {
        this.kategoriDAO = new KategoriMenuDAO();
        this.menuDAO = new MenuDAO();
    }

    public List<KategoriMenu> daftarKategori() {
        return kategoriDAO.findAll();
    }

    public Optional<KategoriMenu> findKategoriByParam(String param) {
        String bersih = InputSanitizer.sanitasi(param);
        if (bersih.isEmpty()) {
            return Optional.empty();
        }
        try {
            int id = Integer.parseInt(bersih);
            return kategoriDAO.findById(id);
        } catch (NumberFormatException ignored) {
            return kategoriDAO.findByNama(bersih);
        }
    }

    public KategoriMenu tambahKategori(String namaKategori) {
        String bersih = InputSanitizer.sanitasi(namaKategori);
        if (bersih.isEmpty()) {
            throw new HananiaBusinessException("Nama kategori wajib diisi.");
        }
        if (bersih.length() > 50) {
            throw new HananiaBusinessException("Nama kategori maksimal 50 karakter.");
        }
        if (kategoriDAO.findByNama(bersih).isPresent()) {
            throw new HananiaBusinessException("Kategori '" + bersih + "' sudah terdaftar.");
        }
        KategoriMenu kategori = new KategoriMenu(0, bersih);
        kategoriDAO.save(kategori);
        return kategori;
    }

    public List<Menu> cariMenuTersedia(String keyword, Integer idKategori) {
        return menuDAO.searchAndFilter(keyword, idKategori, true);
    }

    public List<Menu> cariSemuaMenuAdmin(String keyword, Integer idKategori) {
        return menuDAO.searchAndFilter(keyword, idKategori, false);
    }

    public List<MenuSatuan> daftarMenuSatuan() {
        return menuDAO.findAllMenuSatuan();
    }

    public Optional<Menu> getMenuById(int idMenu) {
        return menuDAO.findById(idMenu);
    }

    public MenuSatuan simpanMenuSatuan(String nama, int idKategori, String deskripsi,
                                       double hargaDasar, String satuan, int stok, String fotoPath) {
        String namaBersih = validasiNamaMenu(nama, null);
        KategoriMenu kategori = wajibKategori(idKategori);
        validasiHargaSatuan(hargaDasar);
        validasiStok(stok);

        MenuSatuan ms = new MenuSatuan(
                0,
                namaBersih,
                deskripsi,
                hargaDasar,
                true,
                kategori,
                fotoPath,
                satuan,
                stok
        );
        menuDAO.save(ms);
        return ms;
    }

    public PaketCatering simpanPaketCatering(String nama, int idKategori, String deskripsi,
                                             double diskonPersen, int minimalPorsi,
                                             List<Integer> idMenuSatuanList, String fotoPath) {
        String namaBersih = validasiNamaMenu(nama, null);
        KategoriMenu kategori = wajibKategori(idKategori);
        validasiDiskonDanMinPorsi(diskonPersen, minimalPorsi);

        PaketCatering pc = new PaketCatering(
                0,
                namaBersih,
                deskripsi,
                0.0,
                true,
                kategori,
                fotoPath,
                diskonPersen,
                minimalPorsi
        );
        isiKomponenPaket(pc, idMenuSatuanList);
        menuDAO.save(pc);
        return pc;
    }

    public MenuSatuan ubahMenuSatuan(int idMenu, String nama, int idKategori, String deskripsi,
                                     double hargaDasar, String satuan, int stok, String fotoPathBaru) {
        Menu existing = wajibMenu(idMenu);
        if (!(existing instanceof MenuSatuan)) {
            throw new HananiaBusinessException("Menu yang dipilih bukan menu satuan.");
        }
        String namaBersih = validasiNamaMenu(nama, idMenu);
        KategoriMenu kategori = wajibKategori(idKategori);
        validasiHargaSatuan(hargaDasar);
        validasiStok(stok);

        MenuSatuan ms = (MenuSatuan) existing;
        String fotoLama = ms.getFotoPath();
        ms.setNama(namaBersih);
        ms.setKategori(kategori);
        ms.setDeskripsi(deskripsi);
        ms.setHargaDasar(hargaDasar);
        ms.setSatuan(satuan);
        ms.setStok(stok);
        if (fotoPathBaru != null && !fotoPathBaru.isBlank()) {
            ms.setFotoPath(fotoPathBaru);
        }

        boolean ok = menuDAO.update(ms);
        if (!ok) {
            throw new HananiaBusinessException("Gagal memperbarui menu satuan.");
        }
        hapusFotoUploadLamaJikaDiganti(fotoLama, fotoPathBaru);
        return ms;
    }

    public PaketCatering ubahPaketCatering(int idMenu, String nama, int idKategori, String deskripsi,
                                           double diskonPersen, int minimalPorsi,
                                           List<Integer> idMenuSatuanList, String fotoPathBaru) {
        Menu existing = wajibMenu(idMenu);
        if (!(existing instanceof PaketCatering)) {
            throw new HananiaBusinessException("Menu yang dipilih bukan paket catering.");
        }
        String namaBersih = validasiNamaMenu(nama, idMenu);
        KategoriMenu kategori = wajibKategori(idKategori);
        validasiDiskonDanMinPorsi(diskonPersen, minimalPorsi);

        PaketCatering pc = (PaketCatering) existing;
        String fotoLama = pc.getFotoPath();
        pc.setNama(namaBersih);
        pc.setKategori(kategori);
        pc.setDeskripsi(deskripsi);
        pc.setDiskonPersen(diskonPersen);
        pc.setMinimalPorsi(minimalPorsi);
        pc.clearKomponen();
        isiKomponenPaket(pc, idMenuSatuanList);
        if (fotoPathBaru != null && !fotoPathBaru.isBlank()) {
            pc.setFotoPath(fotoPathBaru);
        }

        boolean ok = menuDAO.update(pc);
        if (!ok) {
            throw new HananiaBusinessException("Gagal memperbarui paket catering.");
        }
        hapusFotoUploadLamaJikaDiganti(fotoLama, fotoPathBaru);
        return pc;
    }

    public boolean toggleTersedia(int idMenu) {
        Menu menu = wajibMenu(idMenu);
        boolean statusBaru = !menu.isTersedia();
        boolean ok = menuDAO.updateTersedia(idMenu, statusBaru);
        if (!ok) {
            throw new HananiaBusinessException("Gagal mengubah status ketersediaan menu.");
        }
        return statusBaru;
    }

    public void hapusMenu(int idMenu) {
        Menu menu = wajibMenu(idMenu);
        String fotoPath = menu.getFotoPath();
        boolean ok = menuDAO.deleteById(idMenu);
        if (!ok) {
            throw new HananiaBusinessException("Menu tidak ditemukan atau gagal dihapus.");
        }
        if (fotoPath != null && fotoPath.startsWith("menu/")) {
            try {
                PrivateFileUtil.deletePrivateFile(fotoPath);
            } catch (IOException | RuntimeException ignored) {
                // Abaikan bila file fisik sudah tidak ada.
            }
        }
    }

    private Menu wajibMenu(int idMenu) {
        return menuDAO.findById(idMenu)
                .orElseThrow(() -> new HananiaBusinessException("Menu tidak ditemukan."));
    }

    private KategoriMenu wajibKategori(int idKategori) {
        return kategoriDAO.findById(idKategori)
                .orElseThrow(() -> new HananiaBusinessException("Kategori menu tidak ditemukan."));
    }

    private String validasiNamaMenu(String nama, Integer excludeId) {
        String bersih = InputSanitizer.sanitasi(nama);
        if (bersih.isEmpty()) {
            throw new HananiaBusinessException("Nama menu wajib diisi.");
        }
        if (bersih.length() > 100) {
            throw new HananiaBusinessException("Nama menu maksimal 100 karakter.");
        }
        if (menuDAO.existsByNama(bersih, excludeId)) {
            throw new HananiaBusinessException("Nama menu '" + bersih + "' sudah digunakan.");
        }
        return bersih;
    }

    private void validasiHargaSatuan(double hargaDasar) {
        if (Double.isNaN(hargaDasar) || Double.isInfinite(hargaDasar) || hargaDasar <= 0) {
            throw new HananiaBusinessException("Harga menu satuan harus lebih dari Rp0.");
        }
    }

    private void validasiStok(int stok) {
        if (stok < 0) {
            throw new HananiaBusinessException("Stok tidak boleh kurang dari 0.");
        }
    }

    private void validasiDiskonDanMinPorsi(double diskonPersen, int minimalPorsi) {
        if (Double.isNaN(diskonPersen) || Double.isInfinite(diskonPersen)
                || diskonPersen < 0 || diskonPersen > 90) {
            throw new HananiaBusinessException("Diskon paket harus berada di antara 0% sampai 90%.");
        }
        if (minimalPorsi < 1) {
            throw new HananiaBusinessException("Minimal porsi paket minimal 1.");
        }
    }

    private void isiKomponenPaket(PaketCatering paket, List<Integer> idMenuSatuanList) {
        if (idMenuSatuanList == null || idMenuSatuanList.isEmpty()) {
            throw new HananiaBusinessException("Paket catering wajib memiliki minimal 1 komponen menu satuan.");
        }
        Set<Integer> unik = new LinkedHashSet<>();
        for (Integer id : idMenuSatuanList) {
            if (id != null && id > 0) {
                unik.add(id);
            }
        }
        if (unik.isEmpty()) {
            throw new HananiaBusinessException("Paket catering wajib memiliki minimal 1 komponen menu satuan.");
        }
        for (Integer idSatuan : unik) {
            Menu m = menuDAO.findById(idSatuan)
                    .orElseThrow(() -> new HananiaBusinessException("Komponen menu satuan ID " + idSatuan + " tidak ditemukan."));
            if (!(m instanceof MenuSatuan)) {
                throw new HananiaBusinessException("Komponen paket harus berupa menu satuan, bukan paket lain.");
            }
            paket.tambahMenu((MenuSatuan) m, 1);
        }
    }

    private void hapusFotoUploadLamaJikaDiganti(String fotoLama, String fotoBaru) {
        if (fotoBaru != null && !fotoBaru.isBlank()
                && fotoLama != null && fotoLama.startsWith("menu/")
                && !fotoLama.equals(fotoBaru)) {
            try {
                PrivateFileUtil.deletePrivateFile(fotoLama);
            } catch (IOException | RuntimeException ignored) {
                // Abaikan bila file lama tidak dapat dihapus.
            }
        }
    }
}
