package com.tjpd.sortingMatching.vision.returnPart;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

@Data
public class OGMPPartInfo {
    /**
     * 同时抓取多次码放工件信息Bean
     * int status 返回值状态（0 成功、 1 失败），创建实例时设置默认值为0
     * String jointGrabNo 联抓编号
     * int innerSortNumber 工件序号
     * String innerTaskNo 任务编号
     * String innerCasingModel 套料图型号
     * double steelWidth 基于视觉基准点的包围多张钢板范围的横向长度（单位mm）
     * double steelHeight 基于视觉基准点的包围多张钢板范围的纵向长度（单位mm）
     * LinkedHashMap<String,Object> suckers 端拾器信息
     * LinkedHashMap<String,Object> pallet 托盘码放信息
     * int isLastPart 是否最后未分拣工件
     * int waitNext 是否等待抓取下一个工件
     */
    public Integer status;
    public String jointGrabNo;
    public Integer innerSortNumber;
    public String innerTaskNo;
    public String innerCasingModel;
    private List<Object[]> partList = new ArrayList<>();//真实工件列表 List<Object[3]>（Object[0]生产任务编号，Object[1]套料图型号，Object[2]工件序号,Object[3]工件型号）
    public double steelWidth;
    public double steelHeight;
    public LinkedHashMap<String,Object> suckers;
    public LinkedHashMap<String,Object> pallet;
    public Integer isLastPart;
    public Integer waitNext;

}
