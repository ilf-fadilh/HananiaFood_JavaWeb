package com.hananiafood.exception;

/**
 * Exception ketika akses ke resource, role, atau path file tidak diizinkan.
 */
public class AksesDitolakException extends HananiaBusinessException {

    public AksesDitolakException(String message) {
        super(message);
    }

    public AksesDitolakException(String message, Throwable cause) {
        super(message, cause);
    }
}
