package com.hananiafood.exception;

/**
 * Exception ketika tanggal atau jam pesanan/produksi melanggar aturan layanan.
 */
public class JadwalTidakValidException extends HananiaBusinessException {

    public JadwalTidakValidException(String message) {
        super(message);
    }

    public JadwalTidakValidException(String message, Throwable cause) {
        super(message, cause);
    }
}
