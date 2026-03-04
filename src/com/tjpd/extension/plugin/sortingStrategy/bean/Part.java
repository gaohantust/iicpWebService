package com.tjpd.extension.plugin.sortingStrategy.bean;

public class Part implements Cloneable{
    private String id; //工件ID
    private String palletPreAllocatePartRealtimesId; //托盘预分配工件实时表id
    private String virtualPalletPartId;//虚拟托盘工件表id
    private String casingId; //套料图型号
    private String partModel; //工件型号
    private Integer sortNumber; //工件序号
    private int sizeTypeNo; //工件尺寸类型编号
    private String partNo; //工件编号或工件SN
    private String partFlow; //工件流向
    private String graphCodeContent; //图形码内容
    private String plainCodeContent; //明码内容
    private String sortStationNo3;//机器人/桁架分拣工位号
    private String stackStationNo3;//三级码盘工位编号
    private int grabType;//抓取工件类型（1：单抓，2：桁架双抓，0：无效值（非三级工位值）
    private int returnPartStatus;//发送工件信息状态（0：未发送。1：成功，2：失败）
    private double grabXSteel;//单抓工件的基于钢板左上角的抓取点位置x坐标
    private double grabYSteel;//单抓工件的基于钢板左上角的抓取点位置y坐标
    private int partIndex;//工件在列表中索引

    private String joint_grab_no; //连抓编号

    public String getJoint_grab_no() {
        return joint_grab_no;
    }

    public void setJoint_grab_no(String joint_grab_no) {
        this.joint_grab_no = joint_grab_no;
    }

    public double getGrabXSteel() {
        return grabXSteel;
    }

    public void setGrabXSteel(double grabXSteel) {
        this.grabXSteel = grabXSteel;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPalletPreAllocatePartRealtimesId() {
        return palletPreAllocatePartRealtimesId;
    }

    public void setPalletPreAllocatePartRealtimesId(String palletPreAllocatePartRealtimesId) {
        this.palletPreAllocatePartRealtimesId = palletPreAllocatePartRealtimesId;
    }

    public String getVirtualPalletPartId() {
        return virtualPalletPartId;
    }

    public void setVirtualPalletPartId(String virtualPalletPartId) {
        this.virtualPalletPartId = virtualPalletPartId;
    }

    public String getCasingId() {
        return casingId;
    }

    public void setCasingId(String casingId) {
        this.casingId = casingId;
    }

    public String getPartModel() {
        return partModel;
    }

    public void setPartModel(String partModel) {
        this.partModel = partModel;
    }

    public Integer getSortNumber() {
        return sortNumber;
    }

    public void setSortNumber(Integer sortNumber) {
        this.sortNumber = sortNumber;
    }

    public int getSizeTypeNo() {
        return sizeTypeNo;
    }

    public void setSizeTypeNo(int sizeTypeNo) {
        this.sizeTypeNo = sizeTypeNo;
    }

    public String getPartNo() {
        return partNo;
    }

    public void setPartNo(String partNo) {
        this.partNo = partNo;
    }

    public String getPartFlow() {
        return partFlow;
    }

    public void setPartFlow(String partFlow) {
        this.partFlow = partFlow;
    }

    public String getGraphCodeContent() {
        return graphCodeContent;
    }

    public void setGraphCodeContent(String graphCodeContent) {
        this.graphCodeContent = graphCodeContent;
    }

    public String getPlainCodeContent() {
        return plainCodeContent;
    }

    public void setPlainCodeContent(String plainCodeContent) {
        this.plainCodeContent = plainCodeContent;
    }

    public String getSortStationNo3() {
        return sortStationNo3;
    }

    public void setSortStationNo3(String sortStationNo3) {
        this.sortStationNo3 = sortStationNo3;
    }

    public String getStackStationNo3() {
        return stackStationNo3;
    }

    public void setStackStationNo3(String stackStationNo3) {
        this.stackStationNo3 = stackStationNo3;
    }

    public int getGrabType() {
        return grabType;
    }

    public void setGrabType(int grabType) {
        this.grabType = grabType;
    }

    public int getReturnPartStatus() {
        return returnPartStatus;
    }

    public void setReturnPartStatus(int returnPartStatus) {
        this.returnPartStatus = returnPartStatus;
    }

    public int getPartIndex() {
        return partIndex;
	}

    public double getGrabYSteel() {
        return grabYSteel;
    }

    public void setGrabYSteel(double grabYSteel) {
        this.grabYSteel = grabYSteel;
    }

    public void setPartIndex(int partIndex) {
        this.partIndex = partIndex;
    }
    @Override
    public Part clone() {
        try {
            Part clone = (Part) super.clone();
            // TODO: copy mutable state here, so the clone can't change the internals of the original
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
