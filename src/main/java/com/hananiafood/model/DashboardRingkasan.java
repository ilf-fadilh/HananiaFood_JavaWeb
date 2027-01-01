package com.hananiafood.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DTO ringkasan KPI, antrean operasional, dan data tren grafik untuk halaman admin-dashboard.jsp.
 */
public class DashboardRingkasan {

    private int totalPesanan;
    private int menungguPembayaran;
    private int perluVerifikasiBayar;
    private int perluProduksi;
    private int siapKirimAtauDikirim;
    private int perluCekBuktiAntar;
    private int antreKirim;
    private int selesai;
    private int dibatalkan;
    private int menungguTindakan;

    private int pelangganAktif;
    private int pelangganMenungguAktivasi;
    private int menuTersedia;

    private double omzetHariIni;
    private double omzetBulanIni;
    private double totalPendapatanTerverifikasi;
    private double totalPendapatanSelesai;

    private Map<String, Double> penjualanMingguan = new LinkedHashMap<>();
    private Map<String, Integer> transaksiBulanan = new LinkedHashMap<>();
    private Map<String, Integer> menuTerlaris = new LinkedHashMap<>();
    private List<Pesanan> pesananTerbaru = new ArrayList<>();

    public double getMaxPenjualanMingguan() {
        double max = 1.0;
        for (Double v : penjualanMingguan.values()) {
            if (v != null && v > max) {
                max = v;
            }
        }
        return max;
    }

    public int getMaxTransaksiBulanan() {
        int max = 1;
        for (Integer v : transaksiBulanan.values()) {
            if (v != null && v > max) {
                max = v;
            }
        }
        return max;
    }

    public int getMaxMenuTerlaris() {
        int max = 1;
        for (Integer v : menuTerlaris.values()) {
            if (v != null && v > max) {
                max = v;
            }
        }
        return max;
    }

    public int getTotalPesanan() {
        return totalPesanan;
    }

    public void setTotalPesanan(int totalPesanan) {
        this.totalPesanan = totalPesanan;
    }

    public int getMenungguPembayaran() {
        return menungguPembayaran;
    }

    public void setMenungguPembayaran(int menungguPembayaran) {
        this.menungguPembayaran = menungguPembayaran;
    }

    public int getPerluVerifikasiBayar() {
        return perluVerifikasiBayar;
    }

    public void setPerluVerifikasiBayar(int perluVerifikasiBayar) {
        this.perluVerifikasiBayar = perluVerifikasiBayar;
    }

    public int getPerluProduksi() {
        return perluProduksi;
    }

    public void setPerluProduksi(int perluProduksi) {
        this.perluProduksi = perluProduksi;
    }

    public int getSiapKirimAtauDikirim() {
        return siapKirimAtauDikirim;
    }

    public void setSiapKirimAtauDikirim(int siapKirimAtauDikirim) {
        this.siapKirimAtauDikirim = siapKirimAtauDikirim;
    }

    public int getPerluCekBuktiAntar() {
        return perluCekBuktiAntar;
    }

    public void setPerluCekBuktiAntar(int perluCekBuktiAntar) {
        this.perluCekBuktiAntar = perluCekBuktiAntar;
    }

    public int getAntreKirim() {
        return antreKirim;
    }

    public void setAntreKirim(int antreKirim) {
        this.antreKirim = antreKirim;
    }

    public int getSelesai() {
        return selesai;
    }

    public void setSelesai(int selesai) {
        this.selesai = selesai;
    }

    public int getDibatalkan() {
        return dibatalkan;
    }

    public void setDibatalkan(int dibatalkan) {
        this.dibatalkan = dibatalkan;
    }

    public int getMenungguTindakan() {
        return menungguTindakan;
    }

    public void setMenungguTindakan(int menungguTindakan) {
        this.menungguTindakan = menungguTindakan;
    }

    public int getPelangganAktif() {
        return pelangganAktif;
    }

    public void setPelangganAktif(int pelangganAktif) {
        this.pelangganAktif = pelangganAktif;
    }

    public int getPelangganMenungguAktivasi() {
        return pelangganMenungguAktivasi;
    }

    public void setPelangganMenungguAktivasi(int pelangganMenungguAktivasi) {
        this.pelangganMenungguAktivasi = pelangganMenungguAktivasi;
    }

    public int getMenuTersedia() {
        return menuTersedia;
    }

    public void setMenuTersedia(int menuTersedia) {
        this.menuTersedia = menuTersedia;
    }

    public double getOmzetHariIni() {
        return omzetHariIni;
    }

    public void setOmzetHariIni(double omzetHariIni) {
        this.omzetHariIni = omzetHariIni;
    }

    public double getOmzetBulanIni() {
        return omzetBulanIni;
    }

    public void setOmzetBulanIni(double omzetBulanIni) {
        this.omzetBulanIni = omzetBulanIni;
    }

    public double getTotalPendapatanTerverifikasi() {
        return totalPendapatanTerverifikasi;
    }

    public void setTotalPendapatanTerverifikasi(double totalPendapatanTerverifikasi) {
        this.totalPendapatanTerverifikasi = totalPendapatanTerverifikasi;
    }

    public double getTotalPendapatanSelesai() {
        return totalPendapatanSelesai;
    }

    public void setTotalPendapatanSelesai(double totalPendapatanSelesai) {
        this.totalPendapatanSelesai = totalPendapatanSelesai;
    }

    public Map<String, Double> getPenjualanMingguan() {
        return Collections.unmodifiableMap(penjualanMingguan);
    }

    public void setPenjualanMingguan(Map<String, Double> penjualanMingguan) {
        this.penjualanMingguan = penjualanMingguan == null ? new LinkedHashMap<>() : new LinkedHashMap<>(penjualanMingguan);
    }

    public Map<String, Integer> getTransaksiBulanan() {
        return Collections.unmodifiableMap(transaksiBulanan);
    }

    public void setTransaksiBulanan(Map<String, Integer> transaksiBulanan) {
        this.transaksiBulanan = transaksiBulanan == null ? new LinkedHashMap<>() : new LinkedHashMap<>(transaksiBulanan);
    }

    public Map<String, Integer> getMenuTerlaris() {
        return Collections.unmodifiableMap(menuTerlaris);
    }

    public void setMenuTerlaris(Map<String, Integer> menuTerlaris) {
        this.menuTerlaris = menuTerlaris == null ? new LinkedHashMap<>() : new LinkedHashMap<>(menuTerlaris);
    }

    public List<Pesanan> getPesananTerbaru() {
        return Collections.unmodifiableList(pesananTerbaru);
    }

    public void setPesananTerbaru(List<Pesanan> pesananTerbaru) {
        this.pesananTerbaru = pesananTerbaru == null ? new ArrayList<>() : new ArrayList<>(pesananTerbaru);
    }
}
