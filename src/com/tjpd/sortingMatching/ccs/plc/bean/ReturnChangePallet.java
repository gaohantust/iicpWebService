package com.tjpd.sortingMatching.ccs.plc.bean;

/**
 * 反馈PLC更换/呼叫托盘 （modbusTcp、Ads协议使用）
 */
public class ReturnChangePallet {
    //状态	status	Int
    private Integer status;
    //托盘位置编号	palletPositionNo	String[20]
    private String palletPositionNo;
    //中控托盘编号	ccsPalletNo	String[40]
    private String ccsPalletNo;
    //异常码	errorCode	Int
    private Integer errorCode;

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

