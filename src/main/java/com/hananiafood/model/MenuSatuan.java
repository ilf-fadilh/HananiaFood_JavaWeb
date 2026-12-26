package com.hananiafood.model;

import com.hananiafood.exception.StokTidakCukupException;
import com.hananiafood.util.InputSanitizer;

/**
 * Representasi menu satuan (nasi box, snack, minuman) dengan stok terkelola.
 */
public class MenuSatuan extends Menu {

    private String satuan = "box";
    private int stok;

    public MenuSatuan() {
        super();
        this.jenisMenu = "satuan";
    }

    public MenuSatuan(int idMenu, String nama, String deskripsi, double hargaDasar,
                      boolean tersedia, KategoriMenu kategori, String fotoPath,
                      String satuan, int stok) {
        super(idMenu, nama, deskripsi, hargaDasar, tersedia, kategori, fotoPath, "satuan");
        setSatuan(satuan);
        setStok(stok);
    }

    public String getSatuan() {
        return satuan;
    }

    public void setSatuan(String satuan) {
        String bersih = InputSanitizer.sanitasi(satuan);
        this.satuan = bersih.isEmpty() ? "box" : bersih;
    }

    public int getStok() {
        return stok;
    }

    public void setStok(int stok) {
        if (stok < 0) {
            throw new IllegalArgumentException("Stok tidak boleh negatif.");
        }
        this.stok = stok;
    }

    public void kurangiStok(int qty) {
        if (qty <= 0) {
            throw new StokTidakCukupException("Jumlah pengurangan stok harus lebih dari 0.");
        }
        if (qty > this.stok) {
            throw new StokTidakCukupException(
                    "Stok " + getNama() + " tidak mencukupi (tersedia: " + this.stok + ", diminta: " + qty + ")."
            );
        }
        this.stok -= qty;
    }

    public void tambahStok(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Jumlah penambahan stok harus lebih dari 0.");
        }
        this.stok += qty;
    }

    @Override
    public double hitungHarga() {
        return hargaDasar;
    }

    @Override
    public String getInfoDetail() {
        return "Satuan: " + satuan + " • Stok: " + stok;
    }

    @Override
    public int getStokEfektif() {
        return stok;
    }

    @Override
    public String getSatuanTampil() {
        return satuan;
    }
}
