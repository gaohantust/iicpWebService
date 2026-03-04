package com.tjpd.platform.exception;

/**
 *
 */
public class AdsException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private  long err = 0L;

    public AdsException(long err,String message) {
        super(message);
        this.err = err;
    }

    public  long getErr() {
        return err;
    }

    public  void setErr(long err) {
        this.err = err;
    }
}
