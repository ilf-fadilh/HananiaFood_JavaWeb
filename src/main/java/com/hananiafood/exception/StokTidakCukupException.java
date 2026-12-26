package com.hananiafood.exception;

/**
 * Exception ketika stok menu satuan tidak mencukupi saat penambahan keranjang atau checkout.
 */
public class StokTidakCukupException extends HananiaBusinessException {

    public StokTidakCukupException(String message) {
        super(message);
    }

    public StokTidakCukupException(String message, Throwable cause) {
        super(message, cause);
    }
}
