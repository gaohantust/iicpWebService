package com.tjpd.sortingMatching.ccs.plc.bean;

/**
 * 反馈托盘就绪信号（modbusTcp、Ads协议使用）
 */
public class ReturnPalletReady {
    //状态	status	Int	1
    private Integer status;//0：默认，1：正常，2：异常。
    //托盘位置编号	palletPositionNo	String[20]	10
    private String palletPositionNo;
    //中控托盘编号	ccsPalletNo	String[40]	20
    private String ccsPalletNo;
    //异常码	errorCode	Int	1
    private Integer  errorCode;
    //0：默认；1：托盘位置编号为空；2：托盘位置编号不正确；3：托盘已就绪或使用中；
    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getPalletPositionNo() {
        return palletPositionNo;
    }

    public void setPalletPositionNo(String palletPositionNo) {
        this.palletPositionNo = palletPositionNo;
    }

    public String getCcsPalletNo() {
        return ccsPalletNo;
    }

    public void setCcsPalletNo(String ccsPalletNo) {
        this.ccsPalletNo = ccsPalletNo;
    }

    public Integer getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(Integer errorCode) {
        this.errorCode = errorCode;
    }
}
