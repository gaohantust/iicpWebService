package com.tjpd.sortingMatching.ccs.plc.bean;

import java.util.List;

/**
 * 通知PLC更换/呼叫托盘 （modbusTcp、Ads协议使用）
 *
 */
public class ChangePallet {
    //状态	status	Int	1
    private Integer status;//0：默认，1：托盘已满需要更换。PLC正常读取后置为0。
    //托盘位置编号	palletPositionNo	String[20]	10
    private String palletPositionNo;
    //中控托盘编号	ccsPalletNo	String[40]	20
    private String ccsPalletNo;
    //物料型号摞列表长度
    private Integer modelPileLength;
    //物料型号摞列表
    private List<ModelPile> modelPiles;
    // 物料型号摞类
    public static class ModelPile {
        //物料型号摞型号
        private String modelPilePartModel;
        //物料型号摞数量
        private Integer modelPileQty;
        //物料型号摞放置X坐标
        private Integer modelPileX;
        //物料型号摞放置Y坐标
        private Integer modelPileY;
        //物料型号摞放置角度
        private Integer modelPileR;
        //物料型号摞放置高度
        private Integer modelPileH;

        public String getModelPilePartModel() {
            return modelPilePartModel;
        }

        public void setModelPilePartModel(String modelPilePartModel) {
            this.modelPilePartModel = modelPilePartModel;
        }

        public Integer getModelPileQty() {
            return modelPileQty;
        }

        public void setModelPileQty(Integer modelPileQty) {
            this.modelPileQty = modelPileQty;
        }

        public Integer getModelPileX() {
            return modelPileX;
        }

        public void setModelPileX(Integer modelPileX) {
            this.modelPileX = modelPileX;
        }

        public Integer getModelPileY() {
            return modelPileY;
        }

        public void setModelPileY(Integer modelPileY) {
            this.modelPileY = modelPileY;
        }

        public Integer getModelPileR() {
            return modelPileR;
        }

        public void setModelPileR(Integer modelPileR) {
            this.modelPileR = modelPileR;
        }

        public Integer getModelPileH() {
            return modelPileH;
        }

        public void setModelPileH(Integer modelPileH) {
            this.modelPileH = modelPileH;
        }
    }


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

    public Integer getModelPileLength() {
        return modelPileLength;
    }

    public void setModelPileLength(Integer modelPileLength) {
        this.modelPileLength = modelPileLength;
    }

    public List<ModelPile> getModelPiles() {
        return modelPiles;
    }

    public void setModelPiles(List<ModelPile> modelPiles) {
        this.modelPiles = modelPiles;
    }
}
