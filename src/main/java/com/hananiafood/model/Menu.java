package com.hananiafood.model;

import com.hananiafood.util.InputSanitizer;

import java.time.LocalDateTime;

/**
 * Kelas abstrak dasar untuk seluruh produk catering (MenuSatuan & PaketCatering).
 * Menerapkan enkapsulasi, inheritance, dan polimorfisme hitungHarga() / getInfoDetail().
 */
public abstract class Menu {

    protected int idMenu;
    protected String nama;
    protected String deskripsi;
    protected double hargaDasar;
    protected boolean tersedia = true;
    protected KategoriMenu kategori;
    protected String fotoPath;
    protected String jenisMenu;
    protected LocalDateTime dibuatPada;
    protected LocalDateTime diubahPada;

    protected Menu() {
    }

    protected Menu(int idMenu, String nama, String deskripsi, double hargaDasar,
                   boolean tersedia, KategoriMenu kategori, String fotoPath, String jenisMenu) {
        this.idMenu = idMenu;
        setNama(nama);
        setDeskripsi(deskripsi);
        setHargaDasar(hargaDasar);
        this.tersedia = tersedia;
        this.kategori = kategori;
        setFotoPath(fotoPath);
        this.jenisMenu = jenisMenu;
    }

    public abstract double hitungHarga();

    public abstract String getInfoDetail();

    public abstract int getStokEfektif();

    public abstract String getSatuanTampil();

    public double getHargaTampil() {
        return hitungHarga();
    }

    public boolean isBisaDipesan() {
        return tersedia && getStokEfektif() > 0;
    }

    public boolean isFotoUploaded() {
        return fotoPath != null && fotoPath.startsWith("menu/");
    }

    public int getIdMenu() {
        return idMenu;
    }

    public void setIdMenu(int idMenu) {
        this.idMenu = idMenu;
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        String bersih = InputSanitizer.sanitasi(nama);
        if (bersih.isEmpty()) {
            throw new IllegalArgumentException("Nama menu tidak boleh kosong.");
        }
        this.nama = bersih;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi == null ? null : InputSanitizer.sanitasi(deskripsi);
    }

    public double getHargaDasar() {
        return hargaDasar;
    }

    public void setHargaDasar(double hargaDasar) {
        if (Double.isNaN(hargaDasar) || Double.isInfinite(hargaDasar) || hargaDasar < 0) {
            throw new IllegalArgumentException("Harga dasar tidak boleh negatif.");
        }
        this.hargaDasar = hargaDasar;
    }

    public boolean isTersedia() {
        return tersedia;
    }

    public void setTersedia(boolean tersedia) {
        this.tersedia = tersedia;
    }

    public KategoriMenu getKategori() {
        return kategori;
    }

    public void setKategori(KategoriMenu kategori) {
        this.kategori = kategori;
    }

    public String getFotoPath() {
        return fotoPath;
    }

    public void setFotoPath(String fotoPath) {
        String bersih = InputSanitizer.sanitasi(fotoPath);
        this.fotoPath = bersih.isEmpty() ? null : bersih;
    }

    public String getJenisMenu() {
        return jenisMenu;
    }

    public void setJenisMenu(String jenisMenu) {
        this.jenisMenu = jenisMenu;
    }

    public LocalDateTime getDibuatPada() {
        return dibuatPada;
    }

    public void setDibuatPada(LocalDateTime dibuatPada) {
        this.dibuatPada = dibuatPada;
    }

    public LocalDateTime getDiubahPada() {
        return diubahPada;
    }

    public void setDiubahPada(LocalDateTime diubahPada) {
        this.diubahPada = diubahPada;
    }
}
