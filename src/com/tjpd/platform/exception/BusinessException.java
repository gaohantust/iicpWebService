package com.tjpd.platform.exception;


/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: BusinessException
 * @Description: TODO 业务异常
 * @date 2016-11-27 上午12:05:59
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    /*
     * 异常信息对应的字段
     */
    private String field;

    /**
     * @param index
     * @param field
     * @param message
     */
    public BusinessException(String field, String message) {
        super(message);
        this.field = field;

    }

    public String getField() {
        return field;
    }

    public void setField(String field) {
        this.field = field;
    }
}
