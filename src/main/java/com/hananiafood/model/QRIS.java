package com.hananiafood.model;

import com.hananiafood.util.InputSanitizer;

/**
 * Implementasi pembayaran melalui QRIS resmi Hanania Food.
 */
public class QRIS extends Pembayaran {

    public static final String DEFAULT_KODE_QR = "ID.HANANIAFOOD.QRIS.SURABAYA.001";
    public static final String DEFAULT_MERCHANT = "Hanania Food Catering";

    private String kodeQR = DEFAULT_KODE_QR;
    private String namaMerchant = DEFAULT_MERCHANT;

    public QRIS() {
        super();
        this.metode = METODE_QRIS;
    }

    public QRIS(Pesanan pesanan) {
        super(pesanan, METODE_QRIS);
    }

    public QRIS(Pesanan pesanan, String kodeQR, String namaMerchant) {
        super(pesanan, METODE_QRIS);
        setKodeQR(kodeQR);
        setNamaMerchant(namaMerchant);
    }

    @Override
    public String getInstruksiPembayaran() {
        return "Pindai kode QRIS merchant " + namaMerchant
                + " (" + kodeQR + ") melalui aplikasi m-banking atau e-wallet sebesar "
                + formatRupiah(nominal)
                + ", lalu unggah tangkapan layar bukti transaksi.";
    }

    public String getKodeQR() {
        return kodeQR;
    }

    public void setKodeQR(String kodeQR) {
        String bersih = InputSanitizer.sanitasi(kodeQR);
        this.kodeQR = bersih.isEmpty() ? DEFAULT_KODE_QR : bersih;
    }

    public String getNamaMerchant() {
        return namaMerchant;
    }

    public void setNamaMerchant(String namaMerchant) {
        String bersih = InputSanitizer.sanitasi(namaMerchant);
        this.namaMerchant = bersih.isEmpty() ? DEFAULT_MERCHANT : bersih;
    }
}
