package com.Iuer.Pacman.domain.gacha;


public class GachaException extends RuntimeException {
    private final String code;
    private final int status;

    public GachaException(String code, int status, String message) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public String code() { return code; }
    public int status() { return status; }
}
