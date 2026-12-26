package com.hananiafood.service;

import com.hananiafood.dao.PenggunaDAO;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pengguna;
import com.hananiafood.util.PasswordUtil;

import java.util.List;

/**
 * Service manajemen akun pelanggan oleh administrator.
 */
public class PelangganService {

    private final PenggunaDAO penggunaDAO;

    public PelangganService() {
        this(new PenggunaDAO());
    }

    public PelangganService(PenggunaDAO penggunaDAO) {
        this.penggunaDAO = penggunaDAO;
    }

    public List<Pelanggan> daftarPelanggan(String keyword, String statusFilter) {
        return penggunaDAO.findAllPelanggan(keyword, statusFilter);
    }

    public void aktivasiAkun(int idPelanggan) {
        requirePelanggan(idPelanggan);
        boolean updated = penggunaDAO.updateStatusAktif(idPelanggan, true);
        if (!updated) {
            throw new HananiaBusinessException("Gagal mengaktifkan akun pelanggan.");
        }
    }

    public void nonaktifkanAkun(int idPelanggan) {
        requirePelanggan(idPelanggan);
        boolean updated = penggunaDAO.updateStatusAktif(idPelanggan, false);
        if (!updated) {
            throw new HananiaBusinessException("Gagal menonaktifkan akun pelanggan.");
        }
    }

    public void resetPassword(int idPelanggan, String passwordBaru) {
        requirePelanggan(idPelanggan);
        if (passwordBaru == null || passwordBaru.trim().length() < 3) {
            throw new HananiaBusinessException("Kata sandi baru minimal 3 karakter.");
        }
        String newHash = PasswordUtil.hashPassword(passwordBaru);
        boolean updated = penggunaDAO.updatePasswordHash(idPelanggan, newHash);
        if (!updated) {
            throw new HananiaBusinessException("Gagal mereset kata sandi pelanggan.");
        }
    }

    private Pelanggan requirePelanggan(int idPelanggan) {
        Pengguna target = penggunaDAO.findById(idPelanggan)
                .orElseThrow(() -> new HananiaBusinessException("Pelanggan tidak ditemukan."));
        if (!(target instanceof Pelanggan) || !"pelanggan".equalsIgnoreCase(target.getRole())) {
            throw new HananiaBusinessException("Target akun bukan pelanggan.");
        }
        return (Pelanggan) target;
    }
}
