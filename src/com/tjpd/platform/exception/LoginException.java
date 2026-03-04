package com.tjpd.platform.exception;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: LoginException
 * @Description: TODO  登录异常
 * @date 2017年8月15日 上午10:49:09
 */
public class LoginException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LoginException(String message) {
        super(message);
    }

}
