package com.hananiafood.service;

import com.hananiafood.dao.KeranjangDAO;
import com.hananiafood.dao.MenuDAO;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.exception.StokTidakCukupException;
import com.hananiafood.model.DetailKeranjang;
import com.hananiafood.model.Keranjang;
import com.hananiafood.model.Menu;
import com.hananiafood.model.MenuSatuan;
import com.hananiafood.model.PaketCatering;
import com.hananiafood.model.Pelanggan;

import java.util.Optional;

/**
 * Layanan bisnis untuk pengelolaan keranjang belanja pelanggan.
 */
public class KeranjangService {

    private final KeranjangDAO keranjangDAO;
    private final MenuDAO menuDAO;

    public KeranjangService() {
        this.keranjangDAO = new KeranjangDAO();
        this.menuDAO = new MenuDAO();
    }

    public Keranjang getKeranjangPelanggan(Pelanggan pelanggan) {
        if (pelanggan == null || pelanggan.getIdPengguna() <= 0) {
            throw new HananiaBusinessException("Pelanggan tidak valid.");
        }
        return keranjangDAO.findOrCreateByPelanggan(pelanggan);
    }

    public int getJumlahItemKeranjang(int idPelanggan) {
        return keranjangDAO.countTotalQtyByPelanggan(idPelanggan);
    }

    public void tambahKeKeranjang(Pelanggan pelanggan, int idMenu, int qty) {
        if (qty <= 0) {
            throw new HananiaBusinessException("Jumlah pesanan minimal 1.");
        }
        Keranjang keranjang = getKeranjangPelanggan(pelanggan);
        Menu menu = menuDAO.findById(idMenu)
                .orElseThrow(() -> new HananiaBusinessException("Menu tidak ditemukan."));

        if (!menu.isTersedia()) {
            throw new HananiaBusinessException("Menu '" + menu.getNama() + "' sedang tidak tersedia.");
        }

        Optional<DetailKeranjang> existingOpt = keranjang.findItemByMenuId(idMenu);
        int qtySaatIni = existingOpt.map(DetailKeranjang::getJumlah).orElse(0);
        int targetQty;

        if (menu instanceof PaketCatering) {
            PaketCatering paket = (PaketCatering) menu;
            if (qtySaatIni == 0 && qty < paket.getMinimalPorsi()) {
                targetQty = paket.getMinimalPorsi();
            } else {
                targetQty = qtySaatIni + qty;
            }
            validasiStokMenu(menu, targetQty);
        } else {
            targetQty = qtySaatIni + qty;
            validasiStokMenu(menu, targetQty);
        }

        keranjangDAO.upsertItem(keranjang.getIdKeranjang(), idMenu, targetQty);
        if (existingOpt.isPresent()) {
            existingOpt.get().setJumlah(targetQty);
        } else {
            keranjang.tambahItem(menu, targetQty);
        }
    }

    public void ubahJumlahItem(Pelanggan pelanggan, int idMenu, int qtyBaru) {
        Keranjang keranjang = getKeranjangPelanggan(pelanggan);
        Optional<DetailKeranjang> existingOpt = keranjang.findItemByMenuId(idMenu);
        if (existingOpt.isEmpty()) {
            throw new HananiaBusinessException("Item tidak ditemukan di dalam keranjang.");
        }

        if (qtyBaru <= 0) {
            keranjangDAO.deleteItem(keranjang.getIdKeranjang(), idMenu);
            keranjang.hapusItem(idMenu);
            return;
        }

        Menu menu = existingOpt.get().getMenu();
        if (!menu.isTersedia()) {
            throw new HananiaBusinessException("Menu '" + menu.getNama() + "' sedang tidak tersedia.");
        }

        if (menu instanceof PaketCatering) {
            PaketCatering paket = (PaketCatering) menu;
            if (qtyBaru < paket.getMinimalPorsi()) {
                throw new HananiaBusinessException(
                        "Minimal pemesanan untuk " + paket.getNama() + " adalah "
                                + paket.getMinimalPorsi() + " porsi. Gunakan tombol Hapus untuk mengeluarkan item."
                );
            }
        }

        validasiStokMenu(menu, qtyBaru);
        keranjangDAO.upsertItem(keranjang.getIdKeranjang(), idMenu, qtyBaru);
        existingOpt.get().setJumlah(qtyBaru);
    }

    public void hapusItem(Pelanggan pelanggan, int idMenu) {
        Keranjang keranjang = getKeranjangPelanggan(pelanggan);
        keranjangDAO.deleteItem(keranjang.getIdKeranjang(), idMenu);
        keranjang.hapusItem(idMenu);
    }

    public void kosongkanKeranjang(Pelanggan pelanggan) {
        Keranjang keranjang = getKeranjangPelanggan(pelanggan);
        keranjangDAO.clearKeranjang(keranjang.getIdKeranjang());
        keranjang.kosongkan();
    }

    private void validasiStokMenu(Menu menu, int targetQty) {
        int stokEfektif = menu.getStokEfektif();
        if (menu instanceof MenuSatuan) {
            if (targetQty > stokEfektif) {
                throw new StokTidakCukupException(
                        "Stok " + menu.getNama() + " tidak mencukupi (tersedia: "
                                + stokEfektif + " " + menu.getSatuanTampil()
                                + ", diminta: " + targetQty + ")."
                );
            }
        } else if (menu instanceof PaketCatering) {
            if (targetQty > stokEfektif) {
                throw new StokTidakCukupException(
                        "Stok komponen untuk " + menu.getNama() + " tidak mencukupi (maksimal: "
                                + stokEfektif + " paket, diminta: " + targetQty + ")."
                );
            }
        }
    }
}
