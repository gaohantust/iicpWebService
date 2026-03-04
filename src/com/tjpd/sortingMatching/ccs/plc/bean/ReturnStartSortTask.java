package com.tjpd.sortingMatching.ccs.plc.bean;

/**
 *  反馈钢板到达分拣工位情况（modbusTcp、Ads协议使用）
 */
public class ReturnStartSortTask {
    //状态	status	Int	1
    private Integer status; //0：默认，1：正常，2：异常。
    //任务编号	taskNo	String[40]	20
    private String taskNo;
    //套料图型号	casingModel	String[40]	20
    private String casingModel;
    //二级分拣工位编号	stationNo2	String[20]	10
    private String stationNo2;
    //异常码	errorCode	Int	1
    private Integer errorCode;
    //预留字段
    private Byte[] other = new Byte[199];
    //0：默认；
    // 1:任务编号或任务号已存在，不能重复下发；
    // 2：二级分拣工位编号不正确；
    // 3：套料图型号不存在；
    // 4：套料图解析中；
    // 5：套料图解析失败；
    // 7：任务编号为空；
    // 8：套聊图型号为空；
    // 9：二级分拣工位编号为空：
    // 10：生产任务不存在；
    // 44工件磁吸配置失败；
    // 45存在未配置局部识别特征点的工件；
    // 59已存在正在进行的任务(打码中或分拣中)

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

    public Integer getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(Integer errorCode) {
        this.errorCode = errorCode;
    }

    public Byte[] getOther() {
        return other;
    }

    public void setOther(Byte[] other) {
        this.other = other;
    }
}
