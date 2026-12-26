package com.hananiafood.model;

/**
 * Kontrak autentikasi untuk entitas yang dapat login ke sistem.
 */
public interface Authenticatable {

    String getUsername();

    String getRole();

    boolean isAktif();

    boolean cekPassword(String plain);
}
