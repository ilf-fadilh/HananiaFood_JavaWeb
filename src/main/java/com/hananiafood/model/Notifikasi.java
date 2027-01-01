package com.hananiafood.model;

import com.hananiafood.util.InputSanitizer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Representasi notifikasi in-app bagi pengguna (tabel notifikasi_in_app).
 */
public class Notifikasi {

    public static final String KATEGORI_INFO = "info";
    public static final String KATEGORI_PESANAN = "pesanan";
    public static final String KATEGORI_BAYAR = "bayar";
    public static final String KATEGORI_SUKSES = "sukses";
    public static final String KATEGORI_PERINGATAN = "peringatan";

    public static final List<String> KATEGORI_VALID = List.of(
            KATEGORI_INFO,
            KATEGORI_PESANAN,
            KATEGORI_BAYAR,
            KATEGORI_SUKSES,
            KATEGORI_PERINGATAN
    );

    private static final int MAX_JUDUL = 120;
    private static final int MAX_PESAN = 255;
    private static final int MAX_TAUTAN = 120;

    private static final Locale LOCALE_ID = new Locale("id", "ID");
    private static final DateTimeFormatter FMT_DATETIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", LOCALE_ID);

    private int idNotifikasi;
    private int idPengguna;
    private String judul = "Pembaruan";
    private String pesan = "";
    private String tautan;
    private String kategori = KATEGORI_INFO;
    private boolean dibaca;
    private LocalDateTime dibuatPada;

    public Notifikasi() {
    }

    public Notifikasi(int idPengguna, String judul, String pesan, String kategori, String tautan) {
        setIdPengguna(idPengguna);
        setJudul(judul);
        setPesan(pesan);
        setKategori(kategori);
        setTautan(tautan);
        this.dibaca = false;
    }

    public void tandaiDibaca() {
        this.dibaca = true;
    }

    public boolean isSudahDibaca() {
        return dibaca;
    }

    public String getTipe() {
        return kategori;
    }

    public String getDibuatPadaFormatted() {
        return dibuatPada == null ? "-" : dibuatPada.format(FMT_DATETIME);
    }

    public String getTautanAman() {
        if (tautan == null || tautan.isBlank()) {
            return "";
        }
        String bersih = tautan.trim();
        if (!bersih.startsWith("/") || bersih.startsWith("//")
                || bersih.contains("://") || bersih.indexOf('\r') >= 0 || bersih.indexOf('\n') >= 0) {
            return "";
        }
        return bersih;
    }

    private String potong(String nilai, int max) {
        String bersih = InputSanitizer.sanitasi(nilai);
        return bersih.length() > max ? bersih.substring(0, max) : bersih;
    }

    public int getIdNotifikasi() {
        return idNotifikasi;
    }

    public void setIdNotifikasi(int idNotifikasi) {
        this.idNotifikasi = idNotifikasi;
    }

    public int getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(int idPengguna) {
        if (idPengguna < 0) {
            throw new IllegalArgumentException("ID pengguna tidak boleh negatif.");
        }
        this.idPengguna = idPengguna;
    }

    public String getJudul() {
        return judul;
    }

    public void setJudul(String judul) {
        String bersih = potong(judul, MAX_JUDUL);
        this.judul = bersih.isEmpty() ? "Pembaruan" : bersih;
    }

    public String getPesan() {
        return pesan;
    }

    public void setPesan(String pesan) {
        String bersih = potong(pesan, MAX_PESAN);
        if (bersih.isEmpty()) {
            throw new IllegalArgumentException("Pesan notifikasi tidak boleh kosong.");
        }
        this.pesan = bersih;
    }

    public String getTautan() {
        return tautan;
    }

    public void setTautan(String tautan) {
        String bersih = potong(tautan, MAX_TAUTAN);
        this.tautan = bersih.isEmpty() ? null : bersih;
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        String bersih = InputSanitizer.sanitasi(kategori).toLowerCase(Locale.ROOT);
        this.kategori = KATEGORI_VALID.contains(bersih) ? bersih : KATEGORI_INFO;
    }

    public boolean isDibaca() {
        return dibaca;
    }

    public void setDibaca(boolean dibaca) {
        this.dibaca = dibaca;
    }

    public LocalDateTime getDibuatPada() {
        return dibuatPada;
    }

    public void setDibuatPada(LocalDateTime dibuatPada) {
        this.dibuatPada = dibuatPada;
    }
}
