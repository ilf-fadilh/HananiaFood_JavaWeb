package com.hananiafood.model;

import com.hananiafood.util.InputSanitizer;

/**
 * Snapshot satu baris item menu pada tabel detail_pesanan.
 */
public class DetailPesanan {

    private int idDetailPesanan;
    private int idPesanan;
    private Integer idMenu;
    private Menu menu;
    private String namaMenuSnapshot;
    private String kategoriSnapshot;
    private String satuanSnapshot = "porsi";
    private int jumlah;
    private double hargaSatuan;

    public DetailPesanan() {
    }

    public DetailPesanan(int idDetailPesanan, int idPesanan, Integer idMenu,
                         String namaMenuSnapshot, String kategoriSnapshot, String satuanSnapshot,
                         int jumlah, double hargaSatuan) {
        this.idDetailPesanan = idDetailPesanan;
        this.idPesanan = idPesanan;
        this.idMenu = idMenu;
        setNamaMenuSnapshot(namaMenuSnapshot);
        setKategoriSnapshot(kategoriSnapshot);
        setSatuanSnapshot(satuanSnapshot);
        setJumlah(jumlah);
        setHargaSatuan(hargaSatuan);
    }

    public DetailPesanan(Menu menu, int jumlah) {
        if (menu == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        this.menu = menu;
        this.idMenu = menu.getIdMenu() > 0 ? menu.getIdMenu() : null;
        setNamaMenuSnapshot(menu.getNama());
        setKategoriSnapshot(menu.getKategori() != null ? menu.getKategori().getNamaKategori() : null);
        setSatuanSnapshot(menu.getSatuanTampil());
        setJumlah(jumlah);
        setHargaSatuan(menu.hitungHarga());
    }

    public double hitungSubtotal() {
        return hargaSatuan * jumlah;
    }

    public double getSubtotal() {
        return hitungSubtotal();
    }

    public int getIdDetailPesanan() {
        return idDetailPesanan;
    }

    public void setIdDetailPesanan(int idDetailPesanan) {
        this.idDetailPesanan = idDetailPesanan;
    }

    public int getIdPesanan() {
        return idPesanan;
    }

    public void setIdPesanan(int idPesanan) {
        this.idPesanan = idPesanan;
    }

    public Integer getIdMenu() {
        return idMenu;
    }

    public void setIdMenu(Integer idMenu) {
        this.idMenu = idMenu;
    }

    public Menu getMenu() {
        return menu;
    }

    public void setMenu(Menu menu) {
        this.menu = menu;
        if (menu != null && menu.getIdMenu() > 0 && this.idMenu == null) {
            this.idMenu = menu.getIdMenu();
        }
    }

    public String getNamaMenuSnapshot() {
        return namaMenuSnapshot;
    }

    public void setNamaMenuSnapshot(String namaMenuSnapshot) {
        String bersih = InputSanitizer.sanitasi(namaMenuSnapshot);
        if (bersih.isEmpty()) {
            throw new IllegalArgumentException("Nama menu snapshot wajib diisi.");
        }
        this.namaMenuSnapshot = bersih;
    }

    public String getKategoriSnapshot() {
        return kategoriSnapshot;
    }

    public void setKategoriSnapshot(String kategoriSnapshot) {
        String bersih = InputSanitizer.sanitasi(kategoriSnapshot);
        this.kategoriSnapshot = bersih.isEmpty() ? null : bersih;
    }

    public String getSatuanSnapshot() {
        return satuanSnapshot;
    }

    public void setSatuanSnapshot(String satuanSnapshot) {
        String bersih = InputSanitizer.sanitasi(satuanSnapshot);
        this.satuanSnapshot = bersih.isEmpty() ? "porsi" : bersih;
    }

    public int getJumlah() {
        return jumlah;
    }

    public void setJumlah(int jumlah) {
        if (jumlah < 1) {
            throw new IllegalArgumentException("Jumlah item pesanan minimal 1.");
        }
        this.jumlah = jumlah;
    }

    public double getHargaSatuan() {
        return hargaSatuan;
    }

    public void setHargaSatuan(double hargaSatuan) {
        if (Double.isNaN(hargaSatuan) || Double.isInfinite(hargaSatuan) || hargaSatuan < 0) {
            throw new IllegalArgumentException("Harga satuan tidak boleh negatif.");
        }
        this.hargaSatuan = hargaSatuan;
    }
}
