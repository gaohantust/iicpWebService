package com.tjpd.sortingMatching.ccs.plc.bean;

/**
 * 发送分拣工位钢板分拣完成信号（modbusTcp、Ads协议使用）
 */
public class CompleteSorting {
    //状态	status	Int	1
    private Integer status;//0：默认，1：分拣完成；2:强制结束。
    //任务编号	taskNo	String[40]	20
    private String taskNo;
    //套料图型号	casingModel	String[40]	20
    private String casingModel;
    //二级分拣工位编号	stationNo2	String[20]	10
    private String stationNo2;

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getTaskNo() {
        return taskNo;
    }

    public void setTaskNo(String taskNo) {
        this.taskNo = taskNo;
    }

    public String getCasingModel() {
        return casingModel;
    }

    public void setCasingModel(String casingModel) {
        this.casingModel = casingModel;
    }

    public String getStationNo2() {
        return stationNo2;
    }

    public void setStationNo2(String stationNo2) {
        this.stationNo2 = stationNo2;
    }
}
