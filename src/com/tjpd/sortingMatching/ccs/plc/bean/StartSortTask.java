package com.tjpd.sortingMatching.ccs.plc.bean;

/**
 * 接收钢板到达分拣工位信号（modbusTcp、Ads协议使用）
 * 接口英文名同  类名首字母小写
 */
public class StartSortTask {
    //状态	status	Int	1
    private Integer status;
    //任务编号	taskNo	String[40]	20
    private String taskNo;
    //套料图型号	casingModel	String[40]	20
    private String casingModel;
    //二级分拣工位编号	stationNo2	String[20]	10
    private String stationNo2;
    //盲抓工件方式时使用，由切割机提供巡边数据
    private Double steel_x_offset;

    private Double steel_y_offset;
    private Double steel_angle_offset;
    private Double centerReachLeft;
    private Double centerReachRight;
    //


    public Double getSteel_x_offset() {
        return steel_x_offset;
    }

    public void setSteel_x_offset(Double steel_x_offset) {
        this.steel_x_offset = steel_x_offset;
    }

    public Double getSteel_y_offset() {
        return steel_y_offset;
    }

    public void setSteel_y_offset(Double steel_y_offset) {
        this.steel_y_offset = steel_y_offset;
    }

    public Double getSteel_angle_offset() {
        return steel_angle_offset;
    }

    public void setSteel_angle_offset(Double steel_angle_offset) {
        this.steel_angle_offset = steel_angle_offset;
    }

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

    public Double getCenterReachLeft() {
        return centerReachLeft;
    }

    public void setCenterReachLeft(Double centerReachLeft) {
        this.centerReachLeft = centerReachLeft;
    }

    public Double getCenterReachRight() {
        return centerReachRight;
    }

    public void setCenterReachRight(Double centerReachRight) {
        this.centerReachRight = centerReachRight;
    }

    @Override
    public String toString() {
        return "StartSortTask{" +
                "status=" + status +
                ", taskNo='" + taskNo + '\'' +
                ", casingModel='" + casingModel + '\'' +
                ", stationNo2='" + stationNo2 + '\'' +
                ", steel_x_offset=" + steel_x_offset +
                ", steel_y_offset=" + steel_y_offset +
                ", steel_angle_offset=" + steel_angle_offset +
                '}';
    }
}
