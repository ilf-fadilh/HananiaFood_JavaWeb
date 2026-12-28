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
 * Representasi pengiriman pesanan oleh kurir beserta bukti serah terima (tabel pengiriman).
 */
public class Pengiriman {

    public static final String STATUS_MENUNGGU_PENUGASAN = "Menunggu Penugasan";
    public static final String STATUS_SIAP_DIKIRIM = "Siap Dikirim";
    public static final String STATUS_DIKIRIM = "Dikirim";
    public static final String STATUS_TERKIRIM = "Terkirim";
    public static final String STATUS_SELESAI = "Selesai";

    public static final List<String> STATUS_KIRIM_VALID = List.of(
            STATUS_MENUNGGU_PENUGASAN,
            STATUS_SIAP_DIKIRIM,
            STATUS_DIKIRIM,
            STATUS_TERKIRIM,
            STATUS_SELESAI
    );

    public static final String BUKTI_KOSONG = "";
    public static final String BUKTI_MENUNGGU = "menunggu";
    public static final String BUKTI_TERVERIFIKASI = "terverifikasi";
    public static final String BUKTI_DITOLAK = "ditolak";

    public static final List<String> STATUS_BUKTI_VALID = List.of(
            BUKTI_KOSONG,
            BUKTI_MENUNGGU,
            BUKTI_TERVERIFIKASI,
            BUKTI_DITOLAK
    );

    private static final Locale LOCALE_ID = new Locale("id", "ID");
    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID);
    private static final DateTimeFormatter FMT_TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FMT_DATETIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", LOCALE_ID);

    private int idPengiriman;
    private int idPesanan;
    private Pesanan pesanan;
    private Integer idKurir;
    private Kurir kurir;
    private LocalDate jadwalKirim;
    private LocalTime estimasiTiba;
    private String catatanKirim;
    private LocalDateTime tanggalTerima;
    private String buktiAntarPath;
    private String catatanSerahTerima;
    private LocalDateTime tglUnggahBukti;
    private LocalDateTime tglVerifikasiAntar;
    private String statusBuktiAntar = BUKTI_KOSONG;
    private String alasanTolakBukti;
    private String catatanAntar;
    private String statusKirim = STATUS_MENUNGGU_PENUGASAN;

    public Pengiriman() {
    }

    public Pengiriman(Pesanan pesanan) {
        if (pesanan != null) {
            this.pesanan = pesanan;
            this.idPesanan = pesanan.getIdPesanan();
            this.jadwalKirim = pesanan.getTglButuh();
            this.estimasiTiba = pesanan.getJamButuh();
        }
        this.statusKirim = STATUS_MENUNGGU_PENUGASAN;
        this.statusBuktiAntar = BUKTI_KOSONG;
    }

    public void mulaiKirim() {
        if (STATUS_TERKIRIM.equals(statusKirim) || STATUS_SELESAI.equals(statusKirim)) {
            throw new HananiaBusinessException("Pengiriman sudah selesai atau terkirim.");
        }
        if (idKurir == null || idKurir <= 0) {
            throw new HananiaBusinessException("Kurir belum ditugaskan untuk pengiriman ini.");
        }
        this.statusKirim = STATUS_DIKIRIM;
    }

    public void unggahBuktiAntar(String path, String catatanSerahTerima) {
        String bersih = InputSanitizer.sanitasi(path);
        if (bersih.isEmpty() || bersih.contains("..") || bersih.indexOf('\0') >= 0) {
            throw new HananiaBusinessException("Path bukti antar tidak valid.");
        }
        if (BUKTI_TERVERIFIKASI.equals(statusBuktiAntar)
                || STATUS_TERKIRIM.equals(statusKirim)
                || STATUS_SELESAI.equals(statusKirim)) {
            throw new HananiaBusinessException("Bukti antar sudah diverifikasi dan tidak dapat diubah lagi.");
        }
        this.buktiAntarPath = bersih.replace('\\', '/');
        String catatan = InputSanitizer.sanitasi(catatanSerahTerima);
        this.catatanSerahTerima = catatan.isEmpty() ? null : catatan;
        this.catatanAntar = this.catatanSerahTerima;
        this.tglUnggahBukti = LocalDateTime.now();
        this.statusBuktiAntar = BUKTI_MENUNGGU;
        this.alasanTolakBukti = null;
    }

    public void verifikasiBukti(boolean diterima, String catatanAdmin) {
        if (!BUKTI_MENUNGGU.equals(statusBuktiAntar) || buktiAntarPath == null || buktiAntarPath.isBlank()) {
            throw new HananiaBusinessException("Hanya bukti antar berstatus 'menunggu' yang dapat diverifikasi.");
        }
        String bersih = InputSanitizer.sanitasi(catatanAdmin);
        LocalDateTime now = LocalDateTime.now();
        if (diterima) {
            this.statusBuktiAntar = BUKTI_TERVERIFIKASI;
            this.statusKirim = STATUS_TERKIRIM;
            this.tglVerifikasiAntar = now;
            this.tanggalTerima = now;
            this.alasanTolakBukti = null;
        } else {
            if (bersih.length() < 3) {
                throw new HananiaBusinessException("Alasan penolakan bukti antar wajib diisi (minimal 3 karakter).");
            }
            this.statusBuktiAntar = BUKTI_DITOLAK;
            this.statusKirim = STATUS_DIKIRIM;
            this.alasanTolakBukti = bersih;
        }
    }

    public boolean isBisaUnggahBukti() {
        if (STATUS_TERKIRIM.equals(statusKirim) || STATUS_SELESAI.equals(statusKirim)) {
            return false;
        }
        if (BUKTI_TERVERIFIKASI.equals(statusBuktiAntar)) {
            return false;
        }
        return BUKTI_KOSONG.equals(statusBuktiAntar)
                || BUKTI_DITOLAK.equals(statusBuktiAntar)
                || BUKTI_MENUNGGU.equals(statusBuktiAntar);
    }

    public boolean isMenungguVerifikasi() {
        return BUKTI_MENUNGGU.equals(statusBuktiAntar)
                && buktiAntarPath != null && !buktiAntarPath.isBlank();
    }

    public boolean isTerverifikasi() {
        return BUKTI_TERVERIFIKASI.equals(statusBuktiAntar);
    }

    public String getJadwalKirimFormatted() {
        return jadwalKirim == null ? "-" : jadwalKirim.format(FMT_DATE);
    }

    public String getJadwalKirimInput() {
        return jadwalKirim == null ? "" : jadwalKirim.toString();
    }

    public String getEstimasiTibaInput() {
        return estimasiTiba == null ? "" : estimasiTiba.format(FMT_TIME);
    }

    public String getTglUnggahBuktiFormatted() {
        return tglUnggahBukti == null ? "-" : tglUnggahBukti.format(FMT_DATETIME);
    }

    public String getTglVerifikasiAntarFormatted() {
        return tglVerifikasiAntar == null ? "-" : tglVerifikasiAntar.format(FMT_DATETIME);
    }

    public String getTanggalTerimaFormatted() {
        return tanggalTerima == null ? "-" : tanggalTerima.format(FMT_DATETIME);
    }

    /**
     * Normalisasi nomor telepon penerima ke format wa.me (62...).
     */
    public String getNoTelpWa() {
        if (pesanan == null || pesanan.getNoTelpPenerima() == null) {
            return "";
        }
        String digits = pesanan.getNoTelpPenerima().replaceAll("[^0-9]", "");
        if (digits.startsWith("0")) {
            return "62" + digits.substring(1);
        }
        return digits;
    }

    public int getIdPengiriman() {
        return idPengiriman;
    }

    public void setIdPengiriman(int idPengiriman) {
        this.idPengiriman = idPengiriman;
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

    public Integer getIdKurir() {
        return idKurir;
    }

    public void setIdKurir(Integer idKurir) {
        this.idKurir = idKurir;
    }

    public Kurir getKurir() {
        return kurir;
    }

    public void setKurir(Kurir kurir) {
        this.kurir = kurir;
        if (kurir != null && kurir.getIdPengguna() > 0) {
            this.idKurir = kurir.getIdPengguna();
        }
    }

    public LocalDate getJadwalKirim() {
        return jadwalKirim;
    }

    public void setJadwalKirim(LocalDate jadwalKirim) {
        this.jadwalKirim = jadwalKirim;
    }

    public LocalTime getEstimasiTiba() {
        return estimasiTiba;
    }

    public void setEstimasiTiba(LocalTime estimasiTiba) {
        this.estimasiTiba = estimasiTiba;
    }

    public String getCatatanKirim() {
        return catatanKirim;
    }

    public void setCatatanKirim(String catatanKirim) {
        String bersih = InputSanitizer.sanitasi(catatanKirim);
        this.catatanKirim = bersih.isEmpty() ? null : bersih;
    }

    public LocalDateTime getTanggalTerima() {
        return tanggalTerima;
    }

    public void setTanggalTerima(LocalDateTime tanggalTerima) {
        this.tanggalTerima = tanggalTerima;
    }

    public String getBuktiAntarPath() {
        return buktiAntarPath;
    }

    public void setBuktiAntarPath(String buktiAntarPath) {
        String bersih = InputSanitizer.sanitasi(buktiAntarPath);
        this.buktiAntarPath = bersih.isEmpty() ? null : bersih;
    }

    public String getCatatanSerahTerima() {
        return catatanSerahTerima;
    }

    public void setCatatanSerahTerima(String catatanSerahTerima) {
        String bersih = InputSanitizer.sanitasi(catatanSerahTerima);
        this.catatanSerahTerima = bersih.isEmpty() ? null : bersih;
    }

    public LocalDateTime getTglUnggahBukti() {
        return tglUnggahBukti;
    }

    public void setTglUnggahBukti(LocalDateTime tglUnggahBukti) {
        this.tglUnggahBukti = tglUnggahBukti;
    }

    public LocalDateTime getTglVerifikasiAntar() {
        return tglVerifikasiAntar;
    }

    public void setTglVerifikasiAntar(LocalDateTime tglVerifikasiAntar) {
        this.tglVerifikasiAntar = tglVerifikasiAntar;
    }

    public String getStatusBuktiAntar() {
        return statusBuktiAntar == null ? BUKTI_KOSONG : statusBuktiAntar;
    }

    public void setStatusBuktiAntar(String statusBuktiAntar) {
        this.statusBuktiAntar = statusBuktiAntar == null ? BUKTI_KOSONG : statusBuktiAntar.trim();
    }

    public String getAlasanTolakBukti() {
        return alasanTolakBukti;
    }

    public void setAlasanTolakBukti(String alasanTolakBukti) {
        String bersih = InputSanitizer.sanitasi(alasanTolakBukti);
        this.alasanTolakBukti = bersih.isEmpty() ? null : bersih;
    }

    public String getCatatanAntar() {
        return catatanAntar;
    }

    public void setCatatanAntar(String catatanAntar) {
        String bersih = InputSanitizer.sanitasi(catatanAntar);
        this.catatanAntar = bersih.isEmpty() ? null : bersih;
    }

    public String getStatusKirim() {
        return statusKirim;
    }

    public void setStatusKirim(String statusKirim) {
        String bersih = InputSanitizer.sanitasi(statusKirim);
        this.statusKirim = bersih.isEmpty() ? STATUS_MENUNGGU_PENUGASAN : bersih;
    }
}
