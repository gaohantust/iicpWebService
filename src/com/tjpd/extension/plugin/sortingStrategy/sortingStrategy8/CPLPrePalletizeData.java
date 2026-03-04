package com.tjpd.extension.plugin.sortingStrategy.sortingStrategy8;

import lombok.Data;

/**
 * 3.3.8.考虑偏载的工件预码放数据Bean
 */
@Data
public class CPLPrePalletizeData {
    private String palletNo;//托盘编号
    private String palletPositionNo;//托盘位置编号
    private int partPositionNo;//工件位置号
    private int partQty;//工件数量
    private double partThickness;//工件厚度
    private double partWeight;//工件重量
    private int isPreFull;//是否预码满
    private double minPreHeight;//最小码放高度
    private int isChangePallet;//是否更换托盘（0不更换，1更换，默认0）
    private String palletFlow;//工件流向
}
