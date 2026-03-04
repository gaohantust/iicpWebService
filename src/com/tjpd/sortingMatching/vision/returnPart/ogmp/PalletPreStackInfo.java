package com.tjpd.sortingMatching.vision.returnPart.ogmp;

import lombok.Data;

/**
 * 托盘预码放处理信息Bean
 */
@Data
public class PalletPreStackInfo {

    private int virtualPartIndex;//对应虚拟工件Bean列表索引
    private String jointGrabNo;//联抓编号（A_1）
    private String palletNo;//托盘编号
    private String palletPositionNo;//托盘位置编号
    private String palletTypeID;//托盘类型ID
    private int partPositionNo;//工件位置号
    private String partFlow;//工件流向
    private int isPreFull;//是否预码满
    private int handleType;//处理方式：1更新托盘预码放信息，2立即更换托盘
}
