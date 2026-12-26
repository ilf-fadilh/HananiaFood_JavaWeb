package com.hananiafood.model;

/**
 * Komponen penyusun sebuah PaketCatering beserta jumlah unit menu satuan di dalamnya.
 */
public class PaketCateringItem {

    private MenuSatuan menuSatuan;
    private int jumlahKomponen = 1;

    public PaketCateringItem() {
    }

    public PaketCateringItem(MenuSatuan menuSatuan, int jumlahKomponen) {
        setMenuSatuan(menuSatuan);
        setJumlahKomponen(jumlahKomponen);
    }

    public MenuSatuan getMenuSatuan() {
        return menuSatuan;
    }

    public void setMenuSatuan(MenuSatuan menuSatuan) {
        if (menuSatuan == null) {
            throw new IllegalArgumentException("Komponen menu satuan tidak boleh null.");
        }
        this.menuSatuan = menuSatuan;
    }

    public int getJumlahKomponen() {
        return jumlahKomponen;
    }

    public void setJumlahKomponen(int jumlahKomponen) {
        if (jumlahKomponen < 1) {
            throw new IllegalArgumentException("Jumlah komponen minimal 1.");
        }
        this.jumlahKomponen = jumlahKomponen;
    }

    public double getSubtotalKomponen() {
        return menuSatuan == null ? 0.0 : menuSatuan.hitungHarga() * jumlahKomponen;
    }
}
