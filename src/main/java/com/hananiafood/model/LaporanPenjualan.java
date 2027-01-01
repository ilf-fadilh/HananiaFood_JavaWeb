package com.hananiafood.model;

import com.hananiafood.util.InputSanitizer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Model rekapitulasi laporan penjualan per periode beserta ekspor CSV aman (tabel laporan_penjualan).
 */
public class LaporanPenjualan {

    public static final String PERIODE_HARIAN = "harian";
    public static final String PERIODE_MINGGUAN = "mingguan";
    public static final String PERIODE_BULANAN = "bulanan";
    public static final String PERIODE_KUSTOM = "kustom";

    public static final List<String> PERIODE_VALID = List.of(
            PERIODE_HARIAN, PERIODE_MINGGUAN, PERIODE_BULANAN, PERIODE_KUSTOM
    );

    private static final Locale LOCALE_ID = new Locale("id", "ID");
    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID);

    private int idLaporan;
    private int idAdmin;
    private String periode = PERIODE_BULANAN;
    private LocalDate tanggalMulai;
    private LocalDate tanggalSelesai;
    private String statusFilter = "selesai";
    private String metodeFilter = "";
    private List<Pesanan> daftarPesanan = new ArrayList<>();
    private int totalTransaksi;
    private double totalPendapatan;
    private double rataRataTransaksi;
    private int totalPorsiTerjual;
    private Map<String, Double> rekapPerMetode = new LinkedHashMap<>();
    private Map<String, Integer> jumlahPerMetode = new LinkedHashMap<>();
    private Map<String, Integer> menuTerlaris = new LinkedHashMap<>();
    private Map<String, Double> omzetPerMenu = new LinkedHashMap<>();
    private LocalDateTime dibuatPada;

    public LaporanPenjualan() {
    }

    public LaporanPenjualan(String periode, LocalDate tanggalMulai, LocalDate tanggalSelesai,
                            String statusFilter, String metodeFilter, List<Pesanan> daftarPesanan) {
        setPeriode(periode);
        this.tanggalMulai = tanggalMulai;
        this.tanggalSelesai = tanggalSelesai;
        this.statusFilter = InputSanitizer.sanitasi(statusFilter);
        if (this.statusFilter.isEmpty()) {
            this.statusFilter = "selesai";
        }
        this.metodeFilter = InputSanitizer.sanitasi(metodeFilter);
        this.daftarPesanan = daftarPesanan == null ? new ArrayList<>() : new ArrayList<>(daftarPesanan);
        hitungRekap();
    }

    /**
     * Menghitung seluruh ringkasan KPI, metode bayar, dan menu terlaris dari daftarPesanan.
     */
    public void hitungRekap() {
        int jmlTransaksi = 0;
        double pendapatan = 0.0;
        int porsiTotal = 0;
        Map<String, Double> metodeOmzet = new LinkedHashMap<>();
        Map<String, Integer> metodeJml = new LinkedHashMap<>();
        Map<String, Integer> porsiPerMenu = new LinkedHashMap<>();
        Map<String, Double> pendapatanPerMenu = new LinkedHashMap<>();

        if (daftarPesanan != null) {
            for (Pesanan p : daftarPesanan) {
                if (p == null) continue;
                jmlTransaksi++;
                double total = Double.isFinite(p.getTotalHarga()) ? p.getTotalHarga() : 0.0;
                pendapatan += total;

                String metode = (p.getPembayaran() != null && p.getPembayaran().getMetode() != null
                        && !p.getPembayaran().getMetode().isBlank())
                        ? p.getPembayaran().getMetode()
                        : "Transfer BCA";
                metodeOmzet.merge(metode, total, Double::sum);
                metodeJml.merge(metode, 1, Integer::sum);

                if (p.getDetail() != null) {
                    for (DetailPesanan d : p.getDetail()) {
                        if (d == null) continue;
                        porsiTotal += d.getJumlah();
                        String namaMenu = d.getNamaMenuSnapshot() != null ? d.getNamaMenuSnapshot() : "Menu";
                        porsiPerMenu.merge(namaMenu, d.getJumlah(), Integer::sum);
                        pendapatanPerMenu.merge(namaMenu, d.hitungSubtotal(), Double::sum);
                    }
                }
            }
        }

        this.totalTransaksi = jmlTransaksi;
        this.totalPendapatan = pendapatan;
        this.rataRataTransaksi = jmlTransaksi > 0 ? (pendapatan / jmlTransaksi) : 0.0;
        this.totalPorsiTerjual = porsiTotal;
        this.rekapPerMetode = metodeOmzet;
        this.jumlahPerMetode = metodeJml;

        // Urutkan menu terlaris menurun berdasarkan jumlah porsi
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(porsiPerMenu.entrySet());
        sorted.sort(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                .thenComparing(Map.Entry.comparingByKey()));
        Map<String, Integer> menuSorted = new LinkedHashMap<>();
        Map<String, Double> omzetSorted = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : sorted) {
            menuSorted.put(entry.getKey(), entry.getValue());
            omzetSorted.put(entry.getKey(), pendapatanPerMenu.getOrDefault(entry.getKey(), 0.0));
        }
        this.menuTerlaris = menuSorted;
        this.omzetPerMenu = omzetSorted;
    }

    /**
     * Menghasilkan konten CSV RFC 4180 lengkap beserta proteksi CSV formula injection.
     */
    public String eksporCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("No Invoice,Tanggal Pesan,Tanggal Butuh,Pelanggan,Cara Serah,Metode Bayar,Status,Rincian Menu,Total (Rp)\r\n");

        if (daftarPesanan != null) {
            for (Pesanan p : daftarPesanan) {
                if (p == null) continue;
                String namaPelanggan = p.getPelanggan() != null ? p.getPelanggan().getNama() : "-";
                String metode = (p.getPembayaran() != null && p.getPembayaran().getMetode() != null)
                        ? p.getPembayaran().getMetode()
                        : "-";
                StringBuilder rincian = new StringBuilder();
                if (p.getDetail() != null) {
                    for (int i = 0; i < p.getDetail().size(); i++) {
                        if (i > 0) rincian.append("; ");
                        DetailPesanan d = p.getDetail().get(i);
                        rincian.append(d.getNamaMenuSnapshot()).append(" x").append(d.getJumlah());
                    }
                }
                sb.append(escapeCsvCell(p.getNoInvoice())).append(',')
                        .append(escapeCsvCell(p.getTanggalPesanFormatted())).append(',')
                        .append(escapeCsvCell(p.getTglButuh() != null ? p.getTglButuh().toString() : "-")).append(',')
                        .append(escapeCsvCell(namaPelanggan)).append(',')
                        .append(escapeCsvCell(p.getCaraSerah())).append(',')
                        .append(escapeCsvCell(metode)).append(',')
                        .append(escapeCsvCell(p.getStatus())).append(',')
                        .append(escapeCsvCell(rincian.toString())).append(',')
                        .append(Math.round(p.getTotalHarga()))
                        .append("\r\n");
            }
        }

        sb.append("TOTAL,,,,,,,").append(escapeCsvCell(totalTransaksi + " transaksi"))
                .append(',').append(Math.round(totalPendapatan))
                .append("\r\n");
        return sb.toString();
    }

    /**
     * Escaping RFC 4180 dan mitigasi CSV formula injection (=, +, -, @, tab, CR).
     */
    public static String escapeCsvCell(String nilai) {
        if (nilai == null) {
            return "";
        }
        String text = nilai;
        if (!text.isEmpty()) {
            char first = text.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                text = "'" + text;
            }
        }
        boolean needsQuotes = text.indexOf(',') >= 0
                || text.indexOf('"') >= 0
                || text.indexOf('\n') >= 0
                || text.indexOf('\r') >= 0;
        if (needsQuotes) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    public String getJudulLaporan() {
        String labelPeriode;
        if (PERIODE_HARIAN.equals(periode)) labelPeriode = "Harian";
        else if (PERIODE_MINGGUAN.equals(periode)) labelPeriode = "Mingguan (7 Hari Terakhir)";
        else if (PERIODE_BULANAN.equals(periode)) labelPeriode = "Bulanan";
        else labelPeriode = "Periode Kustom";

        if (tanggalMulai != null && tanggalSelesai != null) {
            return labelPeriode + " · " + tanggalMulai.format(FMT_DATE) + " – " + tanggalSelesai.format(FMT_DATE);
        }
        return labelPeriode;
    }

    public String getTanggalMulaiInput() {
        return tanggalMulai == null ? "" : tanggalMulai.toString();
    }

    public String getTanggalSelesaiInput() {
        return tanggalSelesai == null ? "" : tanggalSelesai.toString();
    }

    public int getMaxPorsiMenuTerlaris() {
        int max = 1;
        for (int v : menuTerlaris.values()) {
            if (v > max) max = v;
        }
        return max;
    }

    // Alias getter agar sinkron dengan atribut EL admin-laporan.jsp
    public int getJumlahPesanan() {
        return totalTransaksi;
    }

    public double getTotalPenjualan() {
        return totalPendapatan;
    }

    public double getRataRata() {
        return rataRataTransaksi;
    }

    public int getTotalPorsi() {
        return totalPorsiTerjual;
    }

    public int getIdLaporan() {
        return idLaporan;
    }

    public void setIdLaporan(int idLaporan) {
        this.idLaporan = idLaporan;
    }

    public int getIdAdmin() {
        return idAdmin;
    }

    public void setIdAdmin(int idAdmin) {
        this.idAdmin = idAdmin;
    }

    public String getPeriode() {
        return periode;
    }

    public void setPeriode(String periode) {
        String bersih = InputSanitizer.sanitasi(periode).toLowerCase(Locale.ROOT);
        this.periode = PERIODE_VALID.contains(bersih) ? bersih : PERIODE_BULANAN;
    }

    public LocalDate getTanggalMulai() {
        return tanggalMulai;
    }

    public void setTanggalMulai(LocalDate tanggalMulai) {
        this.tanggalMulai = tanggalMulai;
    }

    public LocalDate getTanggalSelesai() {
        return tanggalSelesai;
    }

    public void setTanggalSelesai(LocalDate tanggalSelesai) {
        this.tanggalSelesai = tanggalSelesai;
    }

    public String getStatusFilter() {
        return statusFilter;
    }

    public void setStatusFilter(String statusFilter) {
        this.statusFilter = InputSanitizer.sanitasi(statusFilter);
    }

    public String getMetodeFilter() {
        return metodeFilter;
    }

    public void setMetodeFilter(String metodeFilter) {
        this.metodeFilter = InputSanitizer.sanitasi(metodeFilter);
    }

    public List<Pesanan> getDaftarPesanan() {
        return Collections.unmodifiableList(daftarPesanan);
    }

    public void setDaftarPesanan(List<Pesanan> daftarPesanan) {
        this.daftarPesanan = daftarPesanan == null ? new ArrayList<>() : new ArrayList<>(daftarPesanan);
        hitungRekap();
    }

    public int getTotalTransaksi() {
        return totalTransaksi;
    }

    public void setTotalTransaksi(int totalTransaksi) {
        this.totalTransaksi = totalTransaksi;
    }

    public double getTotalPendapatan() {
        return totalPendapatan;
    }

    public void setTotalPendapatan(double totalPendapatan) {
        this.totalPendapatan = totalPendapatan;
    }

    public double getRataRataTransaksi() {
        return rataRataTransaksi;
    }

    public int getTotalPorsiTerjual() {
        return totalPorsiTerjual;
    }

    public Map<String, Double> getRekapPerMetode() {
        return Collections.unmodifiableMap(rekapPerMetode);
    }

    public Map<String, Integer> getJumlahPerMetode() {
        return Collections.unmodifiableMap(jumlahPerMetode);
    }

    public Map<String, Integer> getMenuTerlaris() {
        return Collections.unmodifiableMap(menuTerlaris);
    }

    public Map<String, Double> getOmzetPerMenu() {
        return Collections.unmodifiableMap(omzetPerMenu);
    }

    public LocalDateTime getDibuatPada() {
        return dibuatPada;
    }

    public void setDibuatPada(LocalDateTime dibuatPada) {
        this.dibuatPada = dibuatPada;
    }
}
