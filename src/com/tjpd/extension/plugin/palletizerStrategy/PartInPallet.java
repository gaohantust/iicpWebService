package com.tjpd.extension.plugin.palletizerStrategy;

import com.alibaba.fastjson.JSONObject;

//托盘中工件位置实体类
public class PartInPallet {
    //托盘中工件占用网格第一行行号
    private int firstGridRow;
    //托盘中工件占用网格第一列列号
    private int firstGridColumn;
    //端拾器放置高度
    private double suckerPutHeight;
    //工件跨行数
    private int areaRows;
    //工件跨列数
    private int areaCols;
    //托盘边框高度
    private double palletBorderHeight;
    //干涉工件码放最高工件摞高度
    private double otherPileHeight;
    //查找托盘位置结果
    private FindPalletPositionResultEnum findResult;
    //区域编号 如果按区域码放，存储“r1,c1-r2,c2”的左上右下网格位置
    private String areaNo;

    private JSONObject partGridDataJson;

    private double offsetX;
    private double offsetY;


    public PartInPallet() {
        this.firstGridRow = 0;
        this.firstGridColumn = 0;
        this.suckerPutHeight = 0;
        this.areaRows = 0;
        this.areaCols = 0;
        this.palletBorderHeight = 0;
        this.otherPileHeight = 0;
        this.findResult = FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION;
        this.areaNo = "";
        this.partGridDataJson = new JSONObject();
        this.offsetX = 0;
        this.offsetY = 0;
    }

    public PartInPallet(int firstGridRow, int firstGridColumn, double suckerPutHeight, int areaRows, int areaCols,
                        double palletBorderHeight, double otherPileHeight, FindPalletPositionResultEnum findResult,String area_no) {
        this.firstGridRow = firstGridRow;
        this.firstGridColumn = firstGridColumn;
        this.suckerPutHeight = suckerPutHeight;
        this.areaRows = areaRows;
        this.areaCols = areaCols;
        this.palletBorderHeight = palletBorderHeight;
        this.otherPileHeight = otherPileHeight;
        this.findResult = findResult;
        this.areaNo = areaNo;
    }

    public int getFirstGridRow() {
        return firstGridRow;
    }

    public void setFirstGridRow(int firstGridRow) {
        this.firstGridRow = firstGridRow;
    }

    public int getFirstGridColumn() {
        return firstGridColumn;
    }

    public void setFirstGridColumn(int firstGridColumn) {
        this.firstGridColumn = firstGridColumn;
    }

    public double getSuckerPutHeight() {
        return suckerPutHeight;
    }

    public void setSuckerPutHeight(double suckerPutHeight) {
        this.suckerPutHeight = suckerPutHeight;
    }

    public int getAreaRows() {
        return areaRows;
    }

    public void setAreaRows(int areaRows) {
        this.areaRows = areaRows;
    }

    public int getAreaCols() {
        return areaCols;
    }

    public void setAreaCols(int areaCols) {
        this.areaCols = areaCols;
    }

    public double getPalletBorderHeight() {
        return palletBorderHeight;
    }

    public void setPalletBorderHeight(double palletBorderHeight) {
        this.palletBorderHeight = palletBorderHeight;
    }

    public double getOtherPileHeight() {
        return otherPileHeight;
    }

    public void setOtherPileHeight(double otherPileHeight) {
        this.otherPileHeight = otherPileHeight;
    }

    public FindPalletPositionResultEnum getFindResult() {
        return findResult;
    }

    public void setFindResult(FindPalletPositionResultEnum findResult) {
        this.findResult = findResult;
    }

    public String getAreaNo() {
        return areaNo;
    }

    public void setAreaNo(String areaNo) {
        this.areaNo = areaNo;
    }

    public JSONObject getPartGridDataJson() {
        return partGridDataJson;
    }

    public void setPartGridDataJson(JSONObject partGridDataJson) {
        this.partGridDataJson = partGridDataJson;
    }

    public double getOffsetX() {
        return offsetX;
    }

    public void setOffsetX(double offsetX) {
        this.offsetX = offsetX;
    }

    public double getOffsetY() {
        return offsetY;
    }

    public void setOffsetY(double offsetY) {
        this.offsetY = offsetY;
    }
}
