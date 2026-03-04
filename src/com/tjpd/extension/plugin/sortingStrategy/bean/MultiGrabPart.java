package com.tjpd.extension.plugin.sortingStrategy.bean;

import lombok.Data;

import java.util.List;
@Data
public class MultiGrabPart {
    ////与IICP交互请求“可码放工件列表”需要字段
    private Integer index; //该工件在调用程序中的索引
    private int sortOrderNum = -1; //分拣顺序号（默认为-1）
    private String partModel; //工件型号
    private Integer sortNumber; //工件序号
    private Integer suckerAreaNo; //端拾器区域编号
    private Double placeAngle; //工件顺时针放置角度

    //与IICP交互响应字段
    private Double grabXSteel; //基于钢板左上角的抓取点位置x坐标
    private Double grabYSteel; //基于钢板左上角的抓取点位置y坐标
    private Double grabRotationAngle; //抓取工件端拾器旋转角度
    private String cylinderHexValues; //抓取当前工件的吸柱通电情况HEX格式表示值
    private Double putX; //端拾器基于工件左上角的放置点坐标X
    private Double putY; //端拾器基于工件左上角的放置点坐标Y
    private Double placeSuckerAngle; //端拾器放置工件端拾器旋转角度
    private Double suckerPutLeft; //工件放置时基于工件左上角的端拾器左侧x坐标
    private Double suckerPutRight; //工件放置时基于工件左上角的端拾器右侧x坐标
    private Double suckerPutTop; //工件放置时基于工件左上角的端拾器上方y坐标
    private Double suckerPutBottom; //工件放置时基于工件左上角的端拾器下方y坐标

    //托盘工件摞相关字段
    private Double weight; //单个工件重量
    private Double thickness; //单个工件厚度
    private String palletPostStackPartId;  //托盘已码放工件记录ID
    private Double leftTopX; //工件左上角X坐标
    private Double leftTopY; //工件左上角Y坐标
    private Double palletPutX;  //基于托盘左上角工件放置点X坐标
    private Double palletPutY; //基于托盘左上角工件放置点Y坐标
    private Integer prePalletizedQty;  //工件摞预码放数量
    private Double prePalletizedHeight;  //工件摞预码放高度

    //托盘相关字段
    private String palletNo;  //托盘编号
    private String palletPositionNo;  //托盘位置编号
    private String palletSn;  //托盘顺序号
    private Double preWeight;  //预码放重量
    private Integer preQty;  //预码放数量
    private Double maxWeight;  //最大码放重量
    private int maxQty;  //最大码放数量
    private Double maxHeight;  //最大码放高度

    public Integer getIndex() {
        return index;
    }

    public void setIndex(Integer index) {
        this.index = index;
    }

    public int getSortOrderNum() {
        return sortOrderNum;
    }

    public void setSortOrderNum(int sortOrderNum) {
        this.sortOrderNum = sortOrderNum;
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

    public Integer getSuckerAreaNo() {
        return suckerAreaNo;
    }

    public void setSuckerAreaNo(Integer suckerAreaNo) {
        this.suckerAreaNo = suckerAreaNo;
    }

    public Double getPlaceAngle() {
        return placeAngle;
    }

    public void setPlaceAngle(Double placeAngle) {
        this.placeAngle = placeAngle;
    }

    public Double getGrabXSteel() {
        return grabXSteel;
    }

    public void setGrabXSteel(Double grabXSteel) {
        this.grabXSteel = grabXSteel;
    }

    public Double getGrabYSteel() {
        return grabYSteel;
    }

    public void setGrabYSteel(Double grabYSteel) {
        this.grabYSteel = grabYSteel;
    }

    public Double getGrabRotationAngle() {
        return grabRotationAngle;
    }

    public void setGrabRotationAngle(Double grabRotationAngle) {
        this.grabRotationAngle = grabRotationAngle;
    }

    public String getCylinderHexValues() {
        return cylinderHexValues;
    }

    public void setCylinderHexValues(String cylinderHexValues) {
        this.cylinderHexValues = cylinderHexValues;
    }

    public Double getPutX() {
        return putX;
    }

    public void setPutX(Double putX) {
        this.putX = putX;
    }

    public Double getPutY() {
        return putY;
    }

    public void setPutY(Double putY) {
        this.putY = putY;
    }

    public Double getPlaceSuckerAngle() {
        return placeSuckerAngle;
    }

    public void setPlaceSuckerAngle(Double placeSuckerAngle) {
        this.placeSuckerAngle = placeSuckerAngle;
    }

    public Double getSuckerPutLeft() {
        return suckerPutLeft;
    }

    public void setSuckerPutLeft(Double suckerPutLeft) {
        this.suckerPutLeft = suckerPutLeft;
    }

    public Double getSuckerPutRight() {
        return suckerPutRight;
    }

    public void setSuckerPutRight(Double suckerPutRight) {
        this.suckerPutRight = suckerPutRight;
    }

    public Double getSuckerPutTop() {
        return suckerPutTop;
    }

    public void setSuckerPutTop(Double suckerPutTop) {
        this.suckerPutTop = suckerPutTop;
    }

    public Double getSuckerPutBottom() {
        return suckerPutBottom;
    }

    public void setSuckerPutBottom(Double suckerPutBottom) {
        this.suckerPutBottom = suckerPutBottom;
    }

    public Double getWeight() {
        return weight;
    }

    public void setWeight(Double weight) {
        this.weight = weight;
    }

    public Double getThickness() {
        return thickness;
    }

    public void setThickness(Double thickness) {
        this.thickness = thickness;
    }

    public String getPalletPostStackPartId() {
        return palletPostStackPartId;
    }

    public void setPalletPostStackPartId(String palletPostStackPartId) {
        this.palletPostStackPartId = palletPostStackPartId;
    }

    public Double getLeftTopX() {
        return leftTopX;
    }

    public void setLeftTopX(Double leftTopX) {
        this.leftTopX = leftTopX;
    }

    public Double getLeftTopY() {
        return leftTopY;
    }

    public void setLeftTopY(Double leftTopY) {
        this.leftTopY = leftTopY;
    }

    public Double getPalletPutX() {
        return palletPutX;
    }

    public void setPalletPutX(Double palletPutX) {
        this.palletPutX = palletPutX;
    }

    public Double getPalletPutY() {
        return palletPutY;
    }

    public void setPalletPutY(Double palletPutY) {
        this.palletPutY = palletPutY;
    }

    public Integer getPrePalletizedQty() {
        return prePalletizedQty;
    }

    public void setPrePalletizedQty(Integer prePalletizedQty) {
        this.prePalletizedQty = prePalletizedQty;
    }

    public Double getPrePalletizedHeight() {
        return prePalletizedHeight;
    }

    public void setPrePalletizedHeight(Double prePalletizedHeight) {
        this.prePalletizedHeight = prePalletizedHeight;
    }

    public String getPalletNo() {
        return palletNo;
    }

    public void setPalletNo(String palletNo) {
        this.palletNo = palletNo;
    }

    public String getPalletPositionNo() {
        return palletPositionNo;
    }

    public void setPalletPositionNo(String palletPositionNo) {
        this.palletPositionNo = palletPositionNo;
    }

    public String getPalletSn() {
        return palletSn;
    }

    public void setPalletSn(String palletSn) {
        this.palletSn = palletSn;
    }

    public Double getPreWeight() {
        return preWeight;
    }

    public void setPreWeight(Double preWeight) {
        this.preWeight = preWeight;
    }

    public Integer getPreQty() {
        return preQty;
    }

    public void setPreQty(Integer preQty) {
        this.preQty = preQty;
    }

    public Double getMaxWeight() {
        return maxWeight;
    }

    public void setMaxWeight(Double maxWeight) {
        this.maxWeight = maxWeight;
    }

    public int getMaxQty() {
        return maxQty;
    }

    public void setMaxQty(int maxQty) {
        this.maxQty = maxQty;
    }

    public Double getMaxHeight() {
        return maxHeight;
    }

    public void setMaxHeight(Double maxHeight) {
        this.maxHeight = maxHeight;
    }

    @Override
    public MultiGrabPart clone() {
        try {
            // TODO: copy mutable state here, so the clone can't change the internals of the original
            return (MultiGrabPart) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }

}
