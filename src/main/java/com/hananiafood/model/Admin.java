package com.hananiafood.model;

import java.util.List;

/**
 * Representasi akun administrator pengelola operasional catering.
 */
public class Admin extends Pengguna {

    private String kodeAdmin;

    public Admin() {
        super();
        this.role = "admin";
    }

    public Admin(int idPengguna, String nama, String username, String passwordHash, String noTelp,
                 boolean aktif, String kodeAdmin) {
        super(idPengguna, nama, username, passwordHash, noTelp, aktif);
        this.role = "admin";
        setKodeAdmin(kodeAdmin);
    }

    public String getKodeAdmin() {
        return kodeAdmin;
    }

    public void setKodeAdmin(String kodeAdmin) {
        String bersih = sanitasiInput(kodeAdmin);
        if (bersih.isEmpty()) {
            throw new IllegalArgumentException("Kode admin tidak boleh kosong.");
        }
        this.kodeAdmin = bersih;
    }

    @Override
    public List<String> getMenuDashboard() {
        return List.of(
                "Dashboard",
                "Laporan",
                "Semua Pesanan",
                "Verifikasi Bayar",
                "Produksi",
                "Pengiriman",
                "Kelola Menu",
                "Pelanggan"
        );
    }

    @Override
    public String getDashboardUrl() {
        return "/admin/dashboard";
    }

    @Override
    public String getRoleLabel() {
        return "Administrator";
    }
}
