package com.hananiafood.model;

import com.hananiafood.util.InputSanitizer;

import java.util.Objects;

/**
 * Representasi kategori menu catering (Nasi Box, Snack, Minuman, Paket, dll.).
 */
public class KategoriMenu {

    private int idKategori;
    private String namaKategori;

    public KategoriMenu() {
    }

    public KategoriMenu(int idKategori, String namaKategori) {
        this.idKategori = idKategori;
        setNamaKategori(namaKategori);
    }

    public int getIdKategori() {
        return idKategori;
    }

    public void setIdKategori(int idKategori) {
        this.idKategori = idKategori;
    }

    public String getNamaKategori() {
        return namaKategori;
    }

    public void setNamaKategori(String namaKategori) {
        String bersih = InputSanitizer.sanitasi(namaKategori);
        if (bersih.isEmpty()) {
            throw new IllegalArgumentException("Nama kategori tidak boleh kosong.");
        }
        this.namaKategori = bersih;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof KategoriMenu)) return false;
        KategoriMenu that = (KategoriMenu) o;
        if (this.idKategori > 0 && that.idKategori > 0) {
            return this.idKategori == that.idKategori;
        }
        return Objects.equals(namaKategori, that.namaKategori);
    }

    @Override
    public int hashCode() {
        return idKategori > 0 ? Integer.hashCode(idKategori) : Objects.hashCode(namaKategori);
    }

    @Override
    public String toString() {
        return namaKategori != null ? namaKategori : "";
    }
}
