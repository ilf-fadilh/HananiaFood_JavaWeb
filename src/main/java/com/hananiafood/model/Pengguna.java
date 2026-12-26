package com.hananiafood.model;

import com.hananiafood.util.InputSanitizer;
import com.hananiafood.util.PasswordUtil;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Abstract superclass untuk seluruh aktor sistem (Admin, Pelanggan, Kurir).
 */
public abstract class Pengguna implements Authenticatable, Notifiable {

    private int idPengguna;
    private String nama;
    private String username;
    private String passwordHash;
    private String noTelp = "";
    protected String role;
    protected boolean aktif = true;
    private LocalDateTime dibuatPada;
    private LocalDateTime diubahPada;

    protected Pengguna() {
    }

    protected Pengguna(int idPengguna, String nama, String username, String passwordHash, String noTelp, boolean aktif) {
        setIdPengguna(idPengguna);
        setNama(nama);
        setUsername(username);
        setPasswordHash(passwordHash);
        setNoTelp(noTelp);
        this.aktif = aktif;
    }

    @Override
    public int getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(int idPengguna) {
        if (idPengguna < 0) {
            throw new IllegalArgumentException("ID pengguna tidak boleh negatif.");
        }
        this.idPengguna = idPengguna;
    }

    @Override
    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        String bersih = sanitasiInput(nama);
        if (bersih.isEmpty()) {
            throw new IllegalArgumentException("Nama pengguna tidak boleh kosong.");
        }
        this.nama = bersih;
    }

    @Override
    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        String bersih = sanitasiInput(username);
        if (bersih.isEmpty()) {
            throw new IllegalArgumentException("Username tidak boleh kosong.");
        }
        if (bersih.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Username tidak boleh mengandung spasi.");
        }
        this.username = bersih;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Password hash tidak boleh kosong.");
        }
        this.passwordHash = passwordHash.trim();
    }

    @Override
    public String getNoTelp() {
        return noTelp;
    }

    public void setNoTelp(String noTelp) {
        this.noTelp = sanitasiInput(noTelp);
    }

    @Override
    public String getRole() {
        return role;
    }

    @Override
    public boolean isAktif() {
        return aktif;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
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

    @Override
    public boolean cekPassword(String plain) {
        return PasswordUtil.verifyPassword(plain, this.passwordHash);
    }

    public static String hashPassword(String plain) {
        return PasswordUtil.hashPassword(plain);
    }

    public static String sanitasiInput(String input) {
        return InputSanitizer.sanitasi(input);
    }

    public abstract List<String> getMenuDashboard();

    public abstract String getDashboardUrl();

    public abstract String getRoleLabel();
}
