package com.hananiafood.service;

import com.hananiafood.dao.PenggunaDAO;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pengguna;
import com.hananiafood.util.InputSanitizer;
import com.hananiafood.util.PasswordUtil;

/**
 * Service autentikasi, registrasi pelanggan, dan perubahan kata sandi.
 */
public class AuthService {

    private final PenggunaDAO penggunaDAO;

    public AuthService() {
        this(new PenggunaDAO());
    }

    public AuthService(PenggunaDAO penggunaDAO) {
        this.penggunaDAO = penggunaDAO;
    }

    public Pengguna login(String username, String passwordPlain) {
        String cleanUsername = InputSanitizer.sanitasi(username);
        if (cleanUsername.isEmpty() || passwordPlain == null || passwordPlain.isEmpty()) {
            throw new HananiaBusinessException("Username atau kata sandi tidak valid.");
        }

        Pengguna pengguna = penggunaDAO.findByUsername(cleanUsername)
                .orElseThrow(() -> new HananiaBusinessException("Username atau kata sandi tidak valid."));

        if (!PasswordUtil.verifyPassword(passwordPlain, pengguna.getPasswordHash())) {
            throw new HananiaBusinessException("Username atau kata sandi tidak valid.");
        }

        if (!pengguna.isAktif()) {
            throw new HananiaBusinessException(
                    "Akun Anda belum aktif atau sedang dinonaktifkan. Hubungi admin untuk aktivasi.");
        }

        return pengguna;
    }

    public Pelanggan registrasiPelanggan(String nama,
                                         String username,
                                         String passwordPlain,
                                         String noTelp,
                                         String alamat,
                                         boolean setujuDataPribadi) {
        if (!setujuDataPribadi) {
            throw new HananiaBusinessException("Persetujuan penggunaan data pribadi wajib dicentang.");
        }

        String cleanNama = InputSanitizer.sanitasi(nama);
        String cleanUsername = InputSanitizer.sanitasi(username);
        String cleanNoTelp = InputSanitizer.sanitasi(noTelp);
        String cleanAlamat = InputSanitizer.sanitasi(alamat);

        if (cleanNama.length() < 2) {
            throw new HananiaBusinessException("Nama lengkap minimal 2 karakter.");
        }
        if (cleanUsername.length() < 3 || cleanUsername.chars().anyMatch(Character::isWhitespace)) {
            throw new HananiaBusinessException("Username minimal 3 karakter dan tanpa spasi.");
        }
        if (passwordPlain == null || passwordPlain.length() < 3) {
            throw new HananiaBusinessException("Kata sandi minimal 3 karakter.");
        }
        if (cleanNoTelp.isEmpty()) {
            throw new HananiaBusinessException("Nomor telepon wajib diisi.");
        }
        if (cleanAlamat.isEmpty()) {
            throw new HananiaBusinessException("Alamat lengkap wajib diisi.");
        }
        if (penggunaDAO.existsByUsername(cleanUsername)) {
            throw new HananiaBusinessException("Username sudah dipakai. Silakan pilih username lain.");
        }

        String hash = PasswordUtil.hashPassword(passwordPlain);
        Pelanggan pelanggan = new Pelanggan();
        pelanggan.setNama(cleanNama);
        pelanggan.setUsername(cleanUsername);
        pelanggan.setPasswordHash(hash);
        pelanggan.setNoTelp(cleanNoTelp);
        pelanggan.setAlamat(cleanAlamat);
        pelanggan.setSetujuDataPribadi(true);
        pelanggan.setAktif(false);

        penggunaDAO.save(pelanggan);
        return pelanggan;
    }

    public void ubahPassword(int idPengguna, String passwordLama, String passwordBaru) {
        if (passwordLama == null || passwordLama.isEmpty()) {
            throw new HananiaBusinessException("Kata sandi lama wajib diisi.");
        }
        if (passwordBaru == null || passwordBaru.length() < 3) {
            throw new HananiaBusinessException("Kata sandi baru minimal 3 karakter.");
        }

        Pengguna pengguna = penggunaDAO.findById(idPengguna)
                .orElseThrow(() -> new HananiaBusinessException("Akun pengguna tidak ditemukan."));

        if (!PasswordUtil.verifyPassword(passwordLama, pengguna.getPasswordHash())) {
            throw new HananiaBusinessException("Kata sandi lama tidak sesuai.");
        }

        String newHash = PasswordUtil.hashPassword(passwordBaru);
        boolean updated = penggunaDAO.updatePasswordHash(idPengguna, newHash);
        if (!updated) {
            throw new HananiaBusinessException("Gagal memperbarui kata sandi.");
        }
    }
}
