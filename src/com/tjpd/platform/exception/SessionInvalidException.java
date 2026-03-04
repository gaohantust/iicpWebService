package com.tjpd.platform.exception;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: SessionInvalidException 回话失效异常
 * @Description: TODO
 * @date 2017年8月15日 上午10:49:54
 */
public class SessionInvalidException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public SessionInvalidException(String message) {
        super(message);
    }
}
