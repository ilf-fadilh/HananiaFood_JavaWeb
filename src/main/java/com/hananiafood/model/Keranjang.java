package com.hananiafood.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Keranjang belanja 1:1 milik Pelanggan yang menampung daftar DetailKeranjang.
 */
public class Keranjang {

    private int idKeranjang;
    private Pelanggan pemilik;
    private final List<DetailKeranjang> items = new ArrayList<>();

    public Keranjang() {
    }

    public Keranjang(int idKeranjang, Pelanggan pemilik) {
        this.idKeranjang = idKeranjang;
        this.pemilik = pemilik;
    }

    public int getIdKeranjang() {
        return idKeranjang;
    }

    public void setIdKeranjang(int idKeranjang) {
        this.idKeranjang = idKeranjang;
    }

    public Pelanggan getPemilik() {
        return pemilik;
    }

    public void setPemilik(Pelanggan pemilik) {
        this.pemilik = pemilik;
    }

    public List<DetailKeranjang> getItems() {
        return Collections.unmodifiableList(items);
    }

    public boolean isKosong() {
        return items.isEmpty();
    }

    public void addLoadedItem(DetailKeranjang item) {
        if (item != null) {
            items.add(item);
        }
    }

    public Optional<DetailKeranjang> findItemByMenuId(int idMenu) {
        for (DetailKeranjang item : items) {
            if (item.getMenu() != null && item.getMenu().getIdMenu() == idMenu) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    public void tambahItem(Menu menu, int jumlah) {
        if (menu == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        if (jumlah < 1) {
            throw new IllegalArgumentException("Jumlah yang ditambahkan minimal 1.");
        }
        Optional<DetailKeranjang> existing = findItemByMenuId(menu.getIdMenu());
        if (existing.isPresent()) {
            DetailKeranjang item = existing.get();
            item.setJumlah(item.getJumlah() + jumlah);
        } else {
            items.add(new DetailKeranjang(menu, jumlah));
        }
    }

    public void ubahJumlah(int idMenu, int jumlahBaru) {
        if (jumlahBaru <= 0) {
            hapusItem(idMenu);
            return;
        }
        findItemByMenuId(idMenu).ifPresent(item -> item.setJumlah(jumlahBaru));
    }

    public void hapusItem(int idMenu) {
        items.removeIf(item -> item.getMenu() != null && item.getMenu().getIdMenu() == idMenu);
    }

    public void kosongkan() {
        items.clear();
    }

    public double hitungTotal() {
        double total = 0.0;
        for (DetailKeranjang item : items) {
            total += item.hitungSubtotal();
        }
        return total;
    }

    public double getTotalHarga() {
        return hitungTotal();
    }

    public int getTotalItem() {
        int total = 0;
        for (DetailKeranjang item : items) {
            total += item.getJumlah();
        }
        return total;
    }
}
