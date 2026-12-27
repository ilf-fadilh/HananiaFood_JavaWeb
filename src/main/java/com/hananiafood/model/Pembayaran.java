package com.hananiafood.model;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.util.InputSanitizer;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Kelas abstrak pembayaran manual pesanan catering (TransferBank / QRIS).
 * Menggunakan pola Single Table Inheritance pada tabel pembayaran.
 */
public abstract class Pembayaran {

    public static final String STATUS_MENUNGGU_PEMBAYARAN = "Menunggu Pembayaran";
    public static final String STATUS_MENUNGGU_VERIFIKASI = "Menunggu Verifikasi";
    public static final String STATUS_DITERIMA = "Diterima";
    public static final String STATUS_DITOLAK = "Ditolak";

    public static final String METODE_TRANSFER_BCA = "Transfer BCA";
    public static final String METODE_TRANSFER_BANK = "Transfer Bank";
    public static final String METODE_QRIS = "QRIS";

    public static final List<String> METODE_VALID = List.of(
            METODE_TRANSFER_BCA, METODE_TRANSFER_BANK, METODE_QRIS
    );

    private static final Locale LOCALE_ID = new Locale("id", "ID");
    private static final DateTimeFormatter FMT_DATETIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", LOCALE_ID);

    protected int idPembayaran;
    protected int idPesanan;
    protected Pesanan pesanan;
    protected String metode = METODE_TRANSFER_BCA;
    protected double nominal;
    protected String buktiPath;
    protected String namaPengirim;
    protected String catatanPengirim;
    protected LocalDateTime tglUnggahBukti;
    protected LocalDateTime tanggalBayar;
    protected String status = STATUS_MENUNGGU_PEMBAYARAN;
    protected String catatanAdmin;
    protected LocalDateTime tglVerifikasi;
    protected LocalDateTime tglTolak;
    protected Integer idAdminVerifikator;

    protected Pembayaran() {
    }

    protected Pembayaran(Pesanan pesanan, String metode) {
        if (pesanan != null) {
            this.pesanan = pesanan;
            this.idPesanan = pesanan.getIdPesanan();
            this.nominal = pesanan.getTotalHarga();
        }
        setMetode(metode);
        this.status = STATUS_MENUNGGU_PEMBAYARAN;
    }

    public abstract String getInstruksiPembayaran();

    /**
     * Factory polimorfik untuk membangun objek TransferBank atau QRIS sesuai metode.
     */
    public static Pembayaran buat(Pesanan pesanan, String metode) {
        String bersih = InputSanitizer.sanitasi(metode);
        if (METODE_QRIS.equalsIgnoreCase(bersih)) {
            return new QRIS(pesanan);
        }
        if (METODE_TRANSFER_BANK.equalsIgnoreCase(bersih)) {
            TransferBank tb = new TransferBank(pesanan);
            tb.setMetode(METODE_TRANSFER_BANK);
            return tb;
        }
        if (bersih.isEmpty() || METODE_TRANSFER_BCA.equalsIgnoreCase(bersih)) {
            TransferBank tb = new TransferBank(pesanan);
            tb.setMetode(METODE_TRANSFER_BCA);
            return tb;
        }
        throw new HananiaBusinessException("Metode pembayaran '" + bersih + "' tidak didukung.");
    }

    public boolean validasiBukti(String path) {
        String bersih = InputSanitizer.sanitasi(path);
        if (bersih.isEmpty() || bersih.contains("..") || bersih.indexOf('\0') >= 0) {
            return false;
        }
        String lower = bersih.toLowerCase(Locale.ROOT);
        return lower.endsWith(".jpg")
                || lower.endsWith(".jpeg")
                || lower.endsWith(".png")
                || lower.endsWith(".webp")
                || lower.endsWith(".pdf");
    }

    public void unggahBukti(String path) {
        if (!validasiBukti(path)) {
            throw new HananiaBusinessException("Path bukti pembayaran tidak valid. Gunakan JPG, PNG, WebP, atau PDF.");
        }
        LocalDateTime now = LocalDateTime.now();
        this.buktiPath = InputSanitizer.sanitasi(path).replace('\\', '/');
        this.tglUnggahBukti = now;
        this.tanggalBayar = now;
        this.status = STATUS_MENUNGGU_VERIFIKASI;
        this.catatanAdmin = null;
        this.tglTolak = null;
    }

    public void verifikasi(boolean diterima, String catatan) {
        if (!STATUS_MENUNGGU_VERIFIKASI.equals(this.status)) {
            throw new HananiaBusinessException("Hanya pembayaran berstatus 'Menunggu Verifikasi' yang dapat diverifikasi.");
        }
        String catatanBersih = InputSanitizer.sanitasi(catatan);
        LocalDateTime now = LocalDateTime.now();
        if (diterima) {
            this.status = STATUS_DITERIMA;
            this.tglVerifikasi = now;
            this.catatanAdmin = catatanBersih.isEmpty() ? null : catatanBersih;
        } else {
            if (catatanBersih.isEmpty()) {
                throw new HananiaBusinessException("Alasan penolakan pembayaran wajib diisi.");
            }
            this.status = STATUS_DITOLAK;
            this.tglTolak = now;
            this.catatanAdmin = catatanBersih;
        }
    }

    protected String formatRupiah(double nilai) {
        NumberFormat nf = NumberFormat.getNumberInstance(LOCALE_ID);
        nf.setMaximumFractionDigits(0);
        return "Rp" + nf.format(Math.round(nilai));
    }

    public boolean isBuktiPdf() {
        return buktiPath != null && buktiPath.toLowerCase(Locale.ROOT).endsWith(".pdf");
    }

    public boolean isBisaDiunggahBukti() {
        if (pesanan != null && (Pesanan.STATUS_DIBATALKAN.equals(pesanan.getStatus())
                || Pesanan.STATUS_SELESAI.equals(pesanan.getStatus()))) {
            return false;
        }
        return STATUS_MENUNGGU_PEMBAYARAN.equals(status) || STATUS_DITOLAK.equals(status);
    }

    public String getTanggalBayarFormatted() {
        return tanggalBayar == null ? "-" : tanggalBayar.format(FMT_DATETIME);
    }

    public String getTglUnggahBuktiFormatted() {
        return tglUnggahBukti == null ? "-" : tglUnggahBukti.format(FMT_DATETIME);
    }

    public String getTglVerifikasiFormatted() {
        return tglVerifikasi == null ? "-" : tglVerifikasi.format(FMT_DATETIME);
    }

    public String getTglTolakFormatted() {
        return tglTolak == null ? "-" : tglTolak.format(FMT_DATETIME);
    }

    public int getIdPembayaran() {
        return idPembayaran;
    }

    public void setIdPembayaran(int idPembayaran) {
        this.idPembayaran = idPembayaran;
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

    public String getMetode() {
        return metode;
    }

    public void setMetode(String metode) {
        String bersih = InputSanitizer.sanitasi(metode);
        if (METODE_QRIS.equalsIgnoreCase(bersih)) {
            this.metode = METODE_QRIS;
        } else if (METODE_TRANSFER_BANK.equalsIgnoreCase(bersih)) {
            this.metode = METODE_TRANSFER_BANK;
        } else if (bersih.isEmpty() || METODE_TRANSFER_BCA.equalsIgnoreCase(bersih)) {
            this.metode = METODE_TRANSFER_BCA;
        } else {
            throw new IllegalArgumentException("Metode pembayaran tidak valid: " + bersih);
        }
    }

    public double getNominal() {
        return nominal;
    }

    public void setNominal(double nominal) {
        if (Double.isNaN(nominal) || Double.isInfinite(nominal) || nominal < 0) {
            throw new IllegalArgumentException("Nominal pembayaran tidak boleh negatif.");
        }
        this.nominal = nominal;
    }

    public String getBuktiPath() {
        return buktiPath;
    }

    public void setBuktiPath(String buktiPath) {
        String bersih = InputSanitizer.sanitasi(buktiPath);
        this.buktiPath = bersih.isEmpty() ? null : bersih;
    }

    public String getNamaPengirim() {
        return namaPengirim;
    }

    public void setNamaPengirim(String namaPengirim) {
        String bersih = InputSanitizer.sanitasi(namaPengirim);
        this.namaPengirim = bersih.isEmpty() ? null : bersih;
    }

    public String getCatatanPengirim() {
        return catatanPengirim;
    }

    public void setCatatanPengirim(String catatanPengirim) {
        String bersih = InputSanitizer.sanitasi(catatanPengirim);
        this.catatanPengirim = bersih.isEmpty() ? null : bersih;
    }

    public LocalDateTime getTglUnggahBukti() {
        return tglUnggahBukti;
    }

    public void setTglUnggahBukti(LocalDateTime tglUnggahBukti) {
        this.tglUnggahBukti = tglUnggahBukti;
    }

    public LocalDateTime getTanggalBayar() {
        return tanggalBayar;
    }

    public void setTanggalBayar(LocalDateTime tanggalBayar) {
        this.tanggalBayar = tanggalBayar;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        String bersih = InputSanitizer.sanitasi(status);
        this.status = bersih.isEmpty() ? STATUS_MENUNGGU_PEMBAYARAN : bersih;
    }

    public String getCatatanAdmin() {
        return catatanAdmin;
    }

    public void setCatatanAdmin(String catatanAdmin) {
        String bersih = InputSanitizer.sanitasi(catatanAdmin);
        this.catatanAdmin = bersih.isEmpty() ? null : bersih;
    }

    public LocalDateTime getTglVerifikasi() {
        return tglVerifikasi;
    }

    public void setTglVerifikasi(LocalDateTime tglVerifikasi) {
        this.tglVerifikasi = tglVerifikasi;
    }

    public LocalDateTime getTglTolak() {
        return tglTolak;
    }

    public void setTglTolak(LocalDateTime tglTolak) {
        this.tglTolak = tglTolak;
    }

    public Integer getIdAdminVerifikator() {
        return idAdminVerifikator;
    }

    public void setIdAdminVerifikator(Integer idAdminVerifikator) {
        this.idAdminVerifikator = idAdminVerifikator;
    }
}
