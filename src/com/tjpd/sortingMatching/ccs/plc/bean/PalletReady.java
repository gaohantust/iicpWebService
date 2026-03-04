package com.tjpd.sortingMatching.ccs.plc.bean;

/**
 *  托盘就绪信号 （modbusTcp、Ads协议使用）
 */
public class PalletReady {
    //状态	status	Int	1
    private Integer status;
    //托盘位置编号	palletPositionNo	String[20]	10
    private String palletPositionNo;
    //中控托盘编号	ccsPalletNo	String[40]	20
    private String ccsPalletNo;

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
}
