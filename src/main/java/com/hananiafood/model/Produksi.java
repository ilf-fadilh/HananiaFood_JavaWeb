package com.hananiafood.model;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.util.InputSanitizer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Representasi jadwal dan progres produksi dapur untuk sebuah Pesanan (tabel produksi).
 */
public class Produksi {

    public static final String STATUS_BELUM_DIJADWALKAN = "Belum dijadwalkan";
    public static final String STATUS_DIJADWALKAN = "Dijadwalkan";
    public static final String STATUS_SEDANG_DIPROSES = "Sedang diproses";
    public static final String STATUS_SELESAI_DIKEMAS = "Selesai dikemas";

    public static final List<String> STATUS_VALID = List.of(
            STATUS_BELUM_DIJADWALKAN,
            STATUS_DIJADWALKAN,
            STATUS_SEDANG_DIPROSES,
            STATUS_SELESAI_DIKEMAS
    );

    private static final Locale LOCALE_ID = new Locale("id", "ID");
    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID);
    private static final DateTimeFormatter FMT_TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FMT_DATETIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", LOCALE_ID);

    private int idProduksi;
    private int idPesanan;
    private Pesanan pesanan;
    private LocalDate jadwalProduksi;
    private LocalTime jamMulai;
    private LocalTime estimasiSelesai;
    private String statusProduksi = STATUS_BELUM_DIJADWALKAN;
    private String catatanHasil;
    private LocalDateTime tglMulai;
    private LocalDateTime tglSelesai;
    private Integer idAdmin;

    public Produksi() {
    }

    public Produksi(Pesanan pesanan) {
        if (pesanan != null) {
            this.pesanan = pesanan;
            this.idPesanan = pesanan.getIdPesanan();
            this.jadwalProduksi = pesanan.getTglButuh();
        }
        this.statusProduksi = STATUS_BELUM_DIJADWALKAN;
    }

    public void mulaiProduksi(LocalDate jadwalProduksi, LocalTime jamMulai,
                              LocalTime estimasiSelesai, String catatan, Integer idAdmin) {
        if (jadwalProduksi == null) {
            throw new HananiaBusinessException("Tanggal jadwal produksi wajib diisi.");
        }
        if (jamMulai != null && estimasiSelesai != null && estimasiSelesai.isBefore(jamMulai)) {
            throw new HananiaBusinessException("Estimasi selesai tidak boleh lebih awal dari jam mulai.");
        }
        this.jadwalProduksi = jadwalProduksi;
        this.jamMulai = jamMulai;
        this.estimasiSelesai = estimasiSelesai;
        setCatatanHasil(catatan);
        this.statusProduksi = STATUS_SEDANG_DIPROSES;
        this.tglMulai = LocalDateTime.now();
        this.idAdmin = idAdmin;
    }

    public void selesaikanProduksi(String catatan) {
        if (STATUS_SELESAI_DIKEMAS.equals(this.statusProduksi)) {
            throw new HananiaBusinessException("Produksi ini sudah selesai dikemas.");
        }
        if (catatan != null && !catatan.isBlank()) {
            setCatatanHasil(catatan);
        }
        this.statusProduksi = STATUS_SELESAI_DIKEMAS;
        if (this.tglMulai == null) {
            this.tglMulai = LocalDateTime.now();
        }
        this.tglSelesai = LocalDateTime.now();
    }

    public void ubahStatus(String statusBaru) {
        String bersih = InputSanitizer.sanitasi(statusBaru);
        if (!STATUS_VALID.contains(bersih)) {
            throw new HananiaBusinessException("Status produksi tidak valid: " + bersih);
        }
        this.statusProduksi = bersih;
        if (STATUS_SEDANG_DIPROSES.equals(bersih) && this.tglMulai == null) {
            this.tglMulai = LocalDateTime.now();
        } else if (STATUS_SELESAI_DIKEMAS.equals(bersih)) {
            if (this.tglMulai == null) {
                this.tglMulai = LocalDateTime.now();
            }
            this.tglSelesai = LocalDateTime.now();
        }
    }

    public boolean isSelesai() {
        return STATUS_SELESAI_DIKEMAS.equals(statusProduksi);
    }

    public String getJadwalProduksiFormatted() {
        return jadwalProduksi == null ? "-" : jadwalProduksi.format(FMT_DATE);
    }

    public String getJadwalProduksiInput() {
        return jadwalProduksi == null ? "" : jadwalProduksi.toString();
    }

    public String getJamMulaiInput() {
        return jamMulai == null ? "" : jamMulai.format(FMT_TIME);
    }

    public String getEstimasiSelesaiInput() {
        return estimasiSelesai == null ? "" : estimasiSelesai.format(FMT_TIME);
    }

    public String getTglMulaiFormatted() {
        return tglMulai == null ? "-" : tglMulai.format(FMT_DATETIME);
    }

    public String getTglSelesaiFormatted() {
        return tglSelesai == null ? "-" : tglSelesai.format(FMT_DATETIME);
    }

    public int getIdProduksi() {
        return idProduksi;
    }

    public void setIdProduksi(int idProduksi) {
        this.idProduksi = idProduksi;
    }

    public int getIdPesanan() {
        return idPesanan;
    }

    public void setIdPesanan(int idPesanan) {
        this.idPesanan = idPesanan;
    }

    public Pesanan getPesanan() {
        return pesanan;
    }

    public void setPesanan(Pesanan pesanan) {
        this.pesanan = pesanan;
        if (pesanan != null && pesanan.getIdPesanan() > 0 && this.idPesanan <= 0) {
            this.idPesanan = pesanan.getIdPesanan();
        }
    }

    public LocalDate getJadwalProduksi() {
        return jadwalProduksi;
    }

    public void setJadwalProduksi(LocalDate jadwalProduksi) {
        this.jadwalProduksi = jadwalProduksi;
    }

    public LocalTime getJamMulai() {
        return jamMulai;
    }

    public void setJamMulai(LocalTime jamMulai) {
        this.jamMulai = jamMulai;
    }

    public LocalTime getEstimasiSelesai() {
        return estimasiSelesai;
    }

    public void setEstimasiSelesai(LocalTime estimasiSelesai) {
        this.estimasiSelesai = estimasiSelesai;
    }

    public String getStatusProduksi() {
        return statusProduksi;
    }

    public void setStatusProduksi(String statusProduksi) {
        String bersih = InputSanitizer.sanitasi(statusProduksi);
        this.statusProduksi = bersih.isEmpty() ? STATUS_BELUM_DIJADWALKAN : bersih;
    }

    public String getCatatanHasil() {
        return catatanHasil;
    }

    public void setCatatanHasil(String catatanHasil) {
        String bersih = InputSanitizer.sanitasi(catatanHasil);
        this.catatanHasil = bersih.isEmpty() ? null : bersih;
    }

    public LocalDateTime getTglMulai() {
        return tglMulai;
    }

    public void setTglMulai(LocalDateTime tglMulai) {
        this.tglMulai = tglMulai;
    }

    public LocalDateTime getTglSelesai() {
        return tglSelesai;
    }

    public void setTglSelesai(LocalDateTime tglSelesai) {
        this.tglSelesai = tglSelesai;
    }

    public Integer getIdAdmin() {
        return idAdmin;
    }

    public void setIdAdmin(Integer idAdmin) {
        this.idAdmin = idAdmin;
    }
}
