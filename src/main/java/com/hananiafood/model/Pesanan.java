package com.hananiafood.model;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.util.InputSanitizer;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Entitas utama pesanan catering (tanpa ketergantungan kelas Produksi/Pengiriman agar bebas circular compile).
 */
public class Pesanan {

    public static final String STATUS_MENUNGGU_PEMBAYARAN = "Menunggu Pembayaran";
    public static final String STATUS_MENUNGGU_VERIFIKASI = "Menunggu Verifikasi";
    public static final String STATUS_DITERIMA = "Diterima";
    public static final String STATUS_DIPROSES = "Diproses";
    public static final String STATUS_SIAP_DIKIRIM = "Siap Dikirim";
    public static final String STATUS_SIAP_DIAMBIL = "Siap Diambil";
    public static final String STATUS_DIKIRIM = "Dikirim";
    public static final String STATUS_TERKIRIM = "Terkirim";
    public static final String STATUS_SELESAI = "Selesai";
    public static final String STATUS_DIBATALKAN = "Dibatalkan";

    public static final List<String> STATUS_VALID = List.of(
            STATUS_MENUNGGU_PEMBAYARAN,
            STATUS_MENUNGGU_VERIFIKASI,
            STATUS_DITERIMA,
            STATUS_DIPROSES,
            STATUS_SIAP_DIKIRIM,
            STATUS_SIAP_DIAMBIL,
            STATUS_DIKIRIM,
            STATUS_TERKIRIM,
            STATUS_SELESAI,
            STATUS_DIBATALKAN
    );

    public static final String CARA_ANTAR = "Antar";
    public static final String CARA_AMBIL = "Ambil";

    private static final Locale LOCALE_ID = new Locale("id", "ID");
    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID);
    private static final DateTimeFormatter FMT_TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FMT_DATETIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", LOCALE_ID);
    private static final DateTimeFormatter FMT_INV_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private int idPesanan;
    private String noInvoice;
    private int idPelanggan;
    private Pelanggan pelanggan;
    private final List<DetailPesanan> detail = new ArrayList<>();
    private String caraSerah = CARA_ANTAR;
    private String noTelpPenerima = "";
    private String alamatKirim;
    private LocalDate tglButuh;
    private LocalTime jamButuh;
    private String catatanPesanan;
    private LocalDateTime tanggalPesan;
    private double totalHarga;
    private boolean stokDikurangi = true;
    private boolean stokDikembalikan;
    private String status = STATUS_MENUNGGU_PEMBAYARAN;
    private String catatanBatal;
    private LocalDateTime tglBatal;
    private String dibatalkanOleh;
    private LocalDateTime tglSelesai;
    private String dikonfirmasiOleh;
    private boolean dilihatPelanggan;
    private boolean dilihatAdmin;
    private Pembayaran pembayaran;
    private Produksi produksi;
    private Pengiriman pengiriman;

    public Pesanan() {
    }

    public static String generateNoInvoice() {
        String prefix = "INV-" + LocalDate.now().format(FMT_INV_DATE) + "-";
        int suffix = (int) (Math.random() * 9000) + 1000;
        return prefix + suffix;
    }

    public static String generateNoInvoice(LocalDate tanggal, int urutan) {
        String tgl = (tanggal != null ? tanggal : LocalDate.now()).format(FMT_INV_DATE);
        return String.format("INV-%s-%04d", tgl, Math.max(1, urutan));
    }

    public void tambahDetail(DetailPesanan item) {
        if (item == null) {
            throw new IllegalArgumentException("Detail pesanan tidak boleh null.");
        }
        this.detail.add(item);
        if (this.idPesanan > 0) {
            item.setIdPesanan(this.idPesanan);
        }
    }

    public void clearDetail() {
        this.detail.clear();
    }

    public double hitungTotal() {
        double total = 0.0;
        for (DetailPesanan d : detail) {
            total += d.hitungSubtotal();
        }
        this.totalHarga = total;
        return total;
    }

    public void ubahStatus(String statusBaru) {
        String bersih = InputSanitizer.sanitasi(statusBaru);
        if (!STATUS_VALID.contains(bersih)) {
            throw new HananiaBusinessException("Status pesanan tidak valid: " + bersih);
        }
        this.status = bersih;
    }

    public String getStatusPembayaran() {
        return pembayaran == null ? Pembayaran.STATUS_MENUNGGU_PEMBAYARAN : pembayaran.getStatus();
    }

    public String cetakInvoice() {
        NumberFormat nf = NumberFormat.getNumberInstance(LOCALE_ID);
        nf.setMaximumFractionDigits(0);
        StringBuilder sb = new StringBuilder();
        sb.append("Invoice: ").append(noInvoice == null ? "-" : noInvoice).append('\n');
        sb.append("Pelanggan: ").append(pelanggan != null ? pelanggan.getNama() : "-").append('\n');
        sb.append("Status: ").append(status).append('\n');
        sb.append("Jadwal: ").append(getTglButuhFormatted()).append(' ').append(getJamButuhFormatted()).append('\n');
        sb.append("Cara Serah: ").append(caraSerah).append('\n');
        for (DetailPesanan d : detail) {
            sb.append("- ").append(d.getNamaMenuSnapshot())
                    .append(" x").append(d.getJumlah())
                    .append(" = Rp").append(nf.format(Math.round(d.hitungSubtotal())))
                    .append('\n');
        }
        sb.append("Total: Rp").append(nf.format(Math.round(totalHarga)));
        return sb.toString();
    }

    // Helper tampilan EL aman null
    public boolean isBisaDibayar() {
        return STATUS_MENUNGGU_PEMBAYARAN.equals(status)
                || (pembayaran != null && Pembayaran.STATUS_DITOLAK.equals(pembayaran.getStatus()));
    }

    public boolean isBisaDibatalkanPelanggan() {
        return STATUS_MENUNGGU_PEMBAYARAN.equals(status) || STATUS_MENUNGGU_VERIFIKASI.equals(status);
    }

    public boolean isBisaDibatalkanAdmin() {
        return !STATUS_SELESAI.equals(status) && !STATUS_DIBATALKAN.equals(status);
    }

    public boolean isBisaDikonfirmasiSelesai() {
        return STATUS_TERKIRIM.equals(status)
                || (STATUS_SIAP_DIAMBIL.equals(status) && CARA_AMBIL.equalsIgnoreCase(caraSerah));
    }

    public String getTanggalPesanFormatted() {
        return tanggalPesan == null ? "-" : tanggalPesan.format(FMT_DATETIME);
    }

    public String getTglButuhFormatted() {
        return tglButuh == null ? "-" : tglButuh.format(FMT_DATE);
    }

    public String getJamButuhFormatted() {
        return jamButuh == null ? "-" : jamButuh.format(FMT_TIME);
    }

    public String getTglBatalFormatted() {
        return tglBatal == null ? "-" : tglBatal.format(FMT_DATETIME);
    }

    public String getTglSelesaiFormatted() {
        return tglSelesai == null ? "-" : tglSelesai.format(FMT_DATETIME);
    }

    public int getTotalItemQty() {
        int total = 0;
        for (DetailPesanan d : detail) {
            total += d.getJumlah();
        }
        return total;
    }

    public int getIdPesanan() {
        return idPesanan;
    }

    public void setIdPesanan(int idPesanan) {
        this.idPesanan = idPesanan;
    }

    public String getNoInvoice() {
        return noInvoice;
    }

    public void setNoInvoice(String noInvoice) {
        this.noInvoice = InputSanitizer.sanitasi(noInvoice);
    }

    public int getIdPelanggan() {
        return idPelanggan;
    }

    public void setIdPelanggan(int idPelanggan) {
        this.idPelanggan = idPelanggan;
    }

    public Pelanggan getPelanggan() {
        return pelanggan;
    }

    public void setPelanggan(Pelanggan pelanggan) {
        this.pelanggan = pelanggan;
        if (pelanggan != null && pelanggan.getIdPengguna() > 0 && this.idPelanggan <= 0) {
            this.idPelanggan = pelanggan.getIdPengguna();
        }
    }

    public List<DetailPesanan> getDetail() {
        return Collections.unmodifiableList(detail);
    }

    public String getCaraSerah() {
        return caraSerah;
    }

    public void setCaraSerah(String caraSerah) {
        String bersih = InputSanitizer.sanitasi(caraSerah);
        if (CARA_AMBIL.equalsIgnoreCase(bersih)) {
            this.caraSerah = CARA_AMBIL;
        } else if (bersih.isEmpty() || CARA_ANTAR.equalsIgnoreCase(bersih)) {
            this.caraSerah = CARA_ANTAR;
        } else {
            throw new IllegalArgumentException("Cara serah tidak valid: " + bersih);
        }
    }

    public String getNoTelpPenerima() {
        return noTelpPenerima;
    }

    public void setNoTelpPenerima(String noTelpPenerima) {
        this.noTelpPenerima = InputSanitizer.sanitasi(noTelpPenerima);
    }

    public String getAlamatKirim() {
        return alamatKirim;
    }

    public void setAlamatKirim(String alamatKirim) {
        String bersih = InputSanitizer.sanitasi(alamatKirim);
        this.alamatKirim = bersih.isEmpty() ? null : bersih;
    }

    public LocalDate getTglButuh() {
        return tglButuh;
    }

    public void setTglButuh(LocalDate tglButuh) {
        this.tglButuh = tglButuh;
    }

    public LocalTime getJamButuh() {
        return jamButuh;
    }

    public void setJamButuh(LocalTime jamButuh) {
        this.jamButuh = jamButuh;
    }

    public String getCatatanPesanan() {
        return catatanPesanan;
    }

    public void setCatatanPesanan(String catatanPesanan) {
        String bersih = InputSanitizer.sanitasi(catatanPesanan);
        this.catatanPesanan = bersih.isEmpty() ? null : bersih;
    }

    public LocalDateTime getTanggalPesan() {
        return tanggalPesan;
    }

    public void setTanggalPesan(LocalDateTime tanggalPesan) {
        this.tanggalPesan = tanggalPesan;
    }

    public double getTotalHarga() {
        return totalHarga;
    }

    public void setTotalHarga(double totalHarga) {
        if (Double.isNaN(totalHarga) || Double.isInfinite(totalHarga) || totalHarga < 0) {
            throw new IllegalArgumentException("Total harga tidak boleh negatif.");
        }
        this.totalHarga = totalHarga;
    }

    public boolean isStokDikurangi() {
        return stokDikurangi;
    }

    public void setStokDikurangi(boolean stokDikurangi) {
        this.stokDikurangi = stokDikurangi;
    }

    public boolean isStokDikembalikan() {
        return stokDikembalikan;
    }

    public void setStokDikembalikan(boolean stokDikembalikan) {
        this.stokDikembalikan = stokDikembalikan;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        String bersih = InputSanitizer.sanitasi(status);
        this.status = bersih.isEmpty() ? STATUS_MENUNGGU_PEMBAYARAN : bersih;
    }

    public String getCatatanBatal() {
        return catatanBatal;
    }

    public void setCatatanBatal(String catatanBatal) {
        String bersih = InputSanitizer.sanitasi(catatanBatal);
        this.catatanBatal = bersih.isEmpty() ? null : bersih;
    }

    public LocalDateTime getTglBatal() {
        return tglBatal;
    }

    public void setTglBatal(LocalDateTime tglBatal) {
        this.tglBatal = tglBatal;
    }

    public String getDibatalkanOleh() {
        return dibatalkanOleh;
    }

    public void setDibatalkanOleh(String dibatalkanOleh) {
        String bersih = InputSanitizer.sanitasi(dibatalkanOleh);
        this.dibatalkanOleh = bersih.isEmpty() ? null : bersih;
    }

    public LocalDateTime getTglSelesai() {
        return tglSelesai;
    }

    public void setTglSelesai(LocalDateTime tglSelesai) {
        this.tglSelesai = tglSelesai;
    }

    public String getDikonfirmasiOleh() {
        return dikonfirmasiOleh;
    }

    public void setDikonfirmasiOleh(String dikonfirmasiOleh) {
        String bersih = InputSanitizer.sanitasi(dikonfirmasiOleh);
        this.dikonfirmasiOleh = bersih.isEmpty() ? null : bersih;
    }

    public boolean isDilihatPelanggan() {
        return dilihatPelanggan;
    }

    public void setDilihatPelanggan(boolean dilihatPelanggan) {
        this.dilihatPelanggan = dilihatPelanggan;
    }

    public boolean isDilihatAdmin() {
        return dilihatAdmin;
    }

    public void setDilihatAdmin(boolean dilihatAdmin) {
        this.dilihatAdmin = dilihatAdmin;
    }

    public Pembayaran getPembayaran() {
        return pembayaran;
    }

    public void setPembayaran(Pembayaran pembayaran) {
        this.pembayaran = pembayaran;
    }

    public Produksi getProduksi() {
        return produksi;
    }

    public void setProduksi(Produksi produksi) {
        this.produksi = produksi;
    }

    public Pengiriman getPengiriman() {
        return pengiriman;
    }

    public void setPengiriman(Pengiriman pengiriman) {
        this.pengiriman = pengiriman;
    }
}
