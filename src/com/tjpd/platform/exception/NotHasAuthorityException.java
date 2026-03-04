package com.tjpd.platform.exception;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: NotHasAuthorityException
 * @Description: TODO
 * @date 2017年8月15日 上午10:49:39
 */
public class NotHasAuthorityException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NotHasAuthorityException(String message) {
        super(message);
    }

}
