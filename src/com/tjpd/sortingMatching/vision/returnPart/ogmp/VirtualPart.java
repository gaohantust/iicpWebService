package com.tjpd.sortingMatching.vision.returnPart.ogmp;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 8.2.3.1.3.5.4.虚拟工件Bean
 */
@Data
public class VirtualPart {

    private double virtualPartWeight = 0;//虚拟工件重量 默认值为0
    private double virtualPartHeight=0;//虚拟工件厚度 默认值为0
    private List<Object[]> partList = new ArrayList<>();//真实工件列表 List<Object[3]>（Object[0]生产任务编号，Object[1]套料图型号，Object[2]工件序号,Object[3]工件型号）
    private String taskGroupNo;//任务组编号
    private String jointGrabNo;//联抓编号（A_1）
    private double grabSteelX;//基于视觉基准点的抓取点位置x坐标
    private double grabSteelY;//基于视觉基准点的抓取点位置y坐标
    private double grabRotationAngle;//抓取工件前端拾器旋转角度
    private double grabHeight;//抓取工件前端拾器相对于钢板底部的高度
    private String palletPositionNo;//托盘位置编号
    private int palletShortName;//托盘顺序号
    private String palletPostStackPartId;//托盘已码放工件记录id
    private int isFirstUsed;//托盘是否第一次使用
    private String palletNo;//托盘编号
    private double putRotationAngle;//放置工件前端拾器旋转角度
    private double putX;//基于托盘左上角的放置点位置X坐标毫米值
    private double putY;//基于托盘左上角的放置点位置Y坐标毫米值
    private double putHeight;//端拾器放置高度


}
