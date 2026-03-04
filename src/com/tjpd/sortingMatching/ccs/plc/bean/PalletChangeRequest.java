package com.tjpd.sortingMatching.ccs.plc.bean;

/**
 * @创建人 hexj
 * @创建时间 2025/9/16
 * @描述
 * 接收更换托盘请求（modbusTcp、Ads协议使用）
 */
public class PalletChangeRequest {
    //状态	status	Int	1
    private Integer status;
    //托盘位置编号	palletPositionNo	String[20]	20
    private String palletPositionNo;
    //二级分拣工位编号	stationNo2	String[20]	10
    private String stationNo2;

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

    public String getStationNo2() {
        return stationNo2;
    }

    public void setStationNo2(String stationNo2) {
        this.stationNo2 = stationNo2;
    }
}
