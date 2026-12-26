package com.hananiafood.model;

/**
 * Satu baris item di dalam Keranjang belanja pelanggan.
 */
public class DetailKeranjang {

    private int idDetailKeranjang;
    private Menu menu;
    private int jumlah;

    public DetailKeranjang() {
    }

    public DetailKeranjang(int idDetailKeranjang, Menu menu, int jumlah) {
        this.idDetailKeranjang = idDetailKeranjang;
        setMenu(menu);
        setJumlah(jumlah);
    }

    public DetailKeranjang(Menu menu, int jumlah) {
        this(0, menu, jumlah);
    }

    public int getIdDetailKeranjang() {
        return idDetailKeranjang;
    }

    public void setIdDetailKeranjang(int idDetailKeranjang) {
        this.idDetailKeranjang = idDetailKeranjang;
    }

    public Menu getMenu() {
        return menu;
    }

    public void setMenu(Menu menu) {
        if (menu == null) {
            throw new IllegalArgumentException("Menu pada item keranjang tidak boleh null.");
        }
        this.menu = menu;
    }

    public int getJumlah() {
        return jumlah;
    }

    public void setJumlah(int jumlah) {
        if (jumlah < 1) {
            throw new IllegalArgumentException("Jumlah item keranjang minimal 1.");
        }
        this.jumlah = jumlah;
    }

    public double hitungSubtotal() {
        return menu == null ? 0.0 : menu.hitungHarga() * jumlah;
    }

    public double getSubtotal() {
        return hitungSubtotal();
    }
}
