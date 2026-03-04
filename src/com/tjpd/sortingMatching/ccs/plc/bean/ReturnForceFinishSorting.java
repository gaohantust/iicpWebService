package com.tjpd.sortingMatching.ccs.plc.bean;

/**
 * @创建人 hexj
 * @创建时间 2025/9/16
 * @描述
 * 反馈PLC强制结束工位分拣（modbusTcp、Ads协议使用）
 * 接口英文名同  类名首字母小写
 */
public class ReturnForceFinishSorting {
    //状态	status	Int	1
    private Integer status; //0：默认，1：正常，2：异常。
    //任务编号	taskNo	String[40]	20
    private String taskNo;
    //二级分拣工位编号	stationNo2	String[20]	10
    private String stationNo2;
    //异常码	errorCode	Int	1
    private Integer errorCode;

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
}
