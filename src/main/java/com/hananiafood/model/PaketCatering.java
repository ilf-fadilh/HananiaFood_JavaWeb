package com.hananiafood.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Representasi paket catering yang tersusun dari satu atau lebih MenuSatuan dengan diskon & minimal porsi.
 */
public class PaketCatering extends Menu {

    private final List<MenuSatuan> isiPaket = new ArrayList<>();
    private final List<PaketCateringItem> komponenPaket = new ArrayList<>();
    private double diskonPersen;
    private int minimalPorsi = 1;

    public PaketCatering() {
        super();
        this.jenisMenu = "paket";
    }

    public PaketCatering(int idMenu, String nama, String deskripsi, double hargaDasar,
                         boolean tersedia, KategoriMenu kategori, String fotoPath,
                         double diskonPersen, int minimalPorsi) {
        super(idMenu, nama, deskripsi, hargaDasar, tersedia, kategori, fotoPath, "paket");
        setDiskonPersen(diskonPersen);
        setMinimalPorsi(minimalPorsi);
    }

    public double getDiskonPersen() {
        return diskonPersen;
    }

    public void setDiskonPersen(double diskonPersen) {
        if (Double.isNaN(diskonPersen) || Double.isInfinite(diskonPersen)
                || diskonPersen < 0 || diskonPersen > 90) {
            throw new IllegalArgumentException("Diskon paket harus berada di antara 0% sampai 90%.");
        }
        this.diskonPersen = diskonPersen;
    }

    public int getMinimalPorsi() {
        return minimalPorsi;
    }

    public void setMinimalPorsi(int minimalPorsi) {
        if (minimalPorsi < 1) {
            throw new IllegalArgumentException("Minimal porsi paket harus minimal 1.");
        }
        this.minimalPorsi = minimalPorsi;
    }

    public void tambahMenu(MenuSatuan menu) {
        tambahMenu(menu, 1);
    }

    public void tambahMenu(MenuSatuan menu, int jumlahKomponen) {
        if (menu == null) {
            throw new IllegalArgumentException("Menu satuan komponen paket tidak boleh null.");
        }
        if (jumlahKomponen < 1) {
            throw new IllegalArgumentException("Jumlah komponen paket minimal 1.");
        }
        for (PaketCateringItem item : komponenPaket) {
            MenuSatuan existing = item.getMenuSatuan();
            if ((menu.getIdMenu() > 0 && existing.getIdMenu() == menu.getIdMenu())
                    || existing == menu) {
                item.setJumlahKomponen(jumlahKomponen);
                return;
            }
        }
        komponenPaket.add(new PaketCateringItem(menu, jumlahKomponen));
        isiPaket.add(menu);
    }

    public void hapusMenu(MenuSatuan menu) {
        if (menu == null) {
            return;
        }
        komponenPaket.removeIf(item ->
                (menu.getIdMenu() > 0 && item.getMenuSatuan().getIdMenu() == menu.getIdMenu())
                        || item.getMenuSatuan() == menu);
        isiPaket.removeIf(m ->
                (menu.getIdMenu() > 0 && m.getIdMenu() == menu.getIdMenu())
                        || m == menu);
    }

    public void clearKomponen() {
        komponenPaket.clear();
        isiPaket.clear();
    }

    public List<MenuSatuan> getIsiPaket() {
        return Collections.unmodifiableList(isiPaket);
    }

    public List<PaketCateringItem> getKomponenPaket() {
        return Collections.unmodifiableList(komponenPaket);
    }

    public String getKomponenIdsCsv() {
        return komponenPaket.stream()
                .map(item -> String.valueOf(item.getMenuSatuan().getIdMenu()))
                .collect(Collectors.joining(","));
    }

    public double getHargaSebelumDiskon() {
        if (komponenPaket.isEmpty()) {
            return hargaDasar;
        }
        double total = 0.0;
        for (PaketCateringItem item : komponenPaket) {
            total += item.getMenuSatuan().hitungHarga() * item.getJumlahKomponen();
        }
        return total;
    }

    @Override
    public double hitungHarga() {
        if (komponenPaket.isEmpty()) {
            return hargaDasar;
        }
        double totalNormal = getHargaSebelumDiskon();
        return Math.round(totalNormal * (1.0 - (diskonPersen / 100.0)));
    }

    @Override
    public int getStokEfektif() {
        if (komponenPaket.isEmpty()) {
            return 0;
        }
        int minStok = Integer.MAX_VALUE;
        for (PaketCateringItem item : komponenPaket) {
            int maxFromItem = Math.floorDiv(item.getMenuSatuan().getStok(), item.getJumlahKomponen());
            if (maxFromItem < minStok) {
                minStok = maxFromItem;
            }
        }
        return minStok == Integer.MAX_VALUE ? 0 : Math.max(0, minStok);
    }

    @Override
    public String getSatuanTampil() {
        return "paket";
    }

    @Override
    public String getInfoDetail() {
        StringBuilder sb = new StringBuilder();
        if (!komponenPaket.isEmpty()) {
            sb.append("Isi: ");
            for (int i = 0; i < komponenPaket.size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                PaketCateringItem item = komponenPaket.get(i);
                if (item.getJumlahKomponen() > 1) {
                    sb.append(item.getJumlahKomponen()).append("x ");
                }
                sb.append(item.getMenuSatuan().getNama());
            }
        }
        if (diskonPersen > 0) {
            if (sb.length() > 0) {
                sb.append(" • ");
            }
            long diskonBulat = Math.round(diskonPersen);
            String diskonTeks = (Math.abs(diskonPersen - diskonBulat) < 0.001)
                    ? String.valueOf(diskonBulat)
                    : String.valueOf(diskonPersen);
            sb.append("Diskon ").append(diskonTeks).append("%");
        }
        if (sb.length() > 0) {
            sb.append(" • ");
        }
        sb.append("Min. ").append(minimalPorsi).append(" porsi");
        return sb.toString();
    }
}
