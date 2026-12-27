package com.hananiafood.model;

import com.hananiafood.util.InputSanitizer;

/**
 * Implementasi pembayaran melalui transfer bank (default BCA).
 */
public class TransferBank extends Pembayaran {

    public static final String DEFAULT_BANK = "BCA";
    public static final String DEFAULT_REKENING = "1234567890";
    public static final String DEFAULT_ATAS_NAMA = "Hanania Food";

    private String namaBank = DEFAULT_BANK;
    private String noRekening = DEFAULT_REKENING;
    private String atasNama = DEFAULT_ATAS_NAMA;

    public TransferBank() {
        super();
        this.metode = METODE_TRANSFER_BCA;
    }

    public TransferBank(Pesanan pesanan) {
        super(pesanan, METODE_TRANSFER_BCA);
    }

    public TransferBank(Pesanan pesanan, String namaBank, String noRekening, String atasNama) {
        super(pesanan, METODE_TRANSFER_BCA);
        setNamaBank(namaBank);
        setNoRekening(noRekening);
        setAtasNama(atasNama);
    }

    @Override
    public String getInstruksiPembayaran() {
        return "Transfer sebesar " + formatRupiah(nominal)
                + " ke Bank " + namaBank
                + " rekening " + noRekening
                + " a.n. " + atasNama
                + ", lalu unggah bukti transfer untuk diverifikasi admin.";
    }

    public String getNamaBank() {
        return namaBank;
    }

    public void setNamaBank(String namaBank) {
        String bersih = InputSanitizer.sanitasi(namaBank);
        this.namaBank = bersih.isEmpty() ? DEFAULT_BANK : bersih;
    }

    public String getNoRekening() {
        return noRekening;
    }

    public void setNoRekening(String noRekening) {
        String bersih = InputSanitizer.sanitasi(noRekening);
        this.noRekening = bersih.isEmpty() ? DEFAULT_REKENING : bersih;
    }

    public String getAtasNama() {
        return atasNama;
    }

    public void setAtasNama(String atasNama) {
        String bersih = InputSanitizer.sanitasi(atasNama);
        this.atasNama = bersih.isEmpty() ? DEFAULT_ATAS_NAMA : bersih;
    }
}
