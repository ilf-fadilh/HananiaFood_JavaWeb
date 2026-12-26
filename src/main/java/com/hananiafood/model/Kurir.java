package com.hananiafood.model;

import java.util.List;

/**
 * Representasi akun kurir pengantar pesanan catering.
 */
public class Kurir extends Pengguna {

    private String kendaraan = "Motor";
    private boolean tersedia = true;

    public Kurir() {
        super();
        this.role = "kurir";
    }

    public Kurir(int idPengguna, String nama, String username, String passwordHash, String noTelp,
                 boolean aktif, String kendaraan, boolean tersedia) {
        super(idPengguna, nama, username, passwordHash, noTelp, aktif);
        this.role = "kurir";
        setKendaraan(kendaraan);
        this.tersedia = tersedia;
    }

    public String getKendaraan() {
        return kendaraan;
    }

    public void setKendaraan(String kendaraan) {
        String bersih = sanitasiInput(kendaraan);
        this.kendaraan = bersih.isEmpty() ? "Motor" : bersih;
    }

    public boolean isTersedia() {
        return tersedia;
    }

    public void setTersedia(boolean tersedia) {
        this.tersedia = tersedia;
    }

    @Override
    public List<String> getMenuDashboard() {
        return List.of("Tugas Antar");
    }

    @Override
    public String getDashboardUrl() {
        return "/kurir";
    }

    @Override
    public String getRoleLabel() {
        return "Kurir";
    }
}
