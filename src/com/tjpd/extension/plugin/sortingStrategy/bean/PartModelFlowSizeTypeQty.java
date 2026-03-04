package com.tjpd.extension.plugin.sortingStrategy.bean;

public class PartModelFlowSizeTypeQty implements Comparable<PartModelFlowSizeTypeQty>{
    private String partModel;//工件型号
    private String partFlow;//工件流向
    private int sizeTypeNo;//工件尺寸类型编号
    private int qty;//工件数量

    public String getPartModel() {
        return partModel;
    }

    public void setPartModel(String partModel) {
        this.partModel = partModel;
    }

    public String getPartFlow() {
        return partFlow;
    }

    public void setPartFlow(String partFlow) {
        this.partFlow = partFlow;
    }

    public int getSizeTypeNo() {
        return sizeTypeNo;
    }

    public void setSizeTypeNo(int sizeTypeNo) {
        this.sizeTypeNo = sizeTypeNo;
    }

    public int getQty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = qty;
    }

    @Override
    public int compareTo(PartModelFlowSizeTypeQty p) {

        if(this.qty > p.qty){
            return -1;
        }else if(this.qty < p.qty){
            return 1;
        }else{
            if(this.partModel.hashCode() > p.partModel.hashCode()){
                return 1;
            }else if(this.partModel.hashCode() < p.partModel.hashCode()){
                return -1;
            }else{
                return 0;
            }
        }
    }
}
