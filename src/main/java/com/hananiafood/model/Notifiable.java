package com.hananiafood.model;

/**
 * Kontrak penerima notifikasi (in-app maupun WhatsApp).
 */
public interface Notifiable {

    int getIdPengguna();

    String getNama();

    String getNoTelp();
}
