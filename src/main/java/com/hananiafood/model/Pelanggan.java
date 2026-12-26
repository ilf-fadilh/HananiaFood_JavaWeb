package com.hananiafood.model;

import java.util.List;

/**
 * Representasi akun pelanggan yang memesan catering.
 */
public class Pelanggan extends Pengguna {

    private String alamat;
    private boolean setujuDataPribadi = true;
    private Keranjang keranjang;

    public Pelanggan() {
        super();
        this.role = "pelanggan";
    }

    public Pelanggan(int idPengguna, String nama, String username, String passwordHash, String noTelp,
                     boolean aktif, String alamat, boolean setujuDataPribadi) {
        super(idPengguna, nama, username, passwordHash, noTelp, aktif);
        this.role = "pelanggan";
        setAlamat(alamat);
        this.setujuDataPribadi = setujuDataPribadi;
    }

    public String getAlamat() {
        return alamat;
    }

    public void setAlamat(String alamat) {
        this.alamat = alamat == null ? null : sanitasiInput(alamat);
    }

    public boolean isSetujuDataPribadi() {
        return setujuDataPribadi;
    }

    public void setSetujuDataPribadi(boolean setujuDataPribadi) {
        this.setujuDataPribadi = setujuDataPribadi;
    }

    public Keranjang getKeranjang() {
        return keranjang;
    }

    public void setKeranjang(Keranjang keranjang) {
        this.keranjang = keranjang;
    }

    @Override
    public List<String> getMenuDashboard() {
        return List.of("Katalog", "Keranjang", "Pesanan Saya");
    }

    @Override
    public String getDashboardUrl() {
        return "/index";
    }

    @Override
    public String getRoleLabel() {
        return "Pelanggan";
    }
}
