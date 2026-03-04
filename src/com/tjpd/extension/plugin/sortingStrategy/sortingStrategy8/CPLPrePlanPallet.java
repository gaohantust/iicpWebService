package com.tjpd.extension.plugin.sortingStrategy.sortingStrategy8;

import lombok.Data;

/**
 * 3.3.5.考虑偏载的预规划托盘Bean
 */
@Data
public class CPLPrePlanPallet {
    String palletBasicId; //托盘基础信息实体ID
    String palletPositionNo; //托盘位置编号
    int palletStrategy; //码盘策略
    double palletizedWeight; //已码盘重量
    double maxPalletizedWeight; //最大码放重量
    String partFlow; //工件流向
    double palletLength;
    double palletWidth;
    int palletRows; //托盘行数
    int palletCols; //托盘列数
    int palletMoveToTopRows ;//托盘向上移动的行数 默认为0
    int palletMoveToRightCols; //托盘向右移动的列数 默认为0
    int leftRemainingCols; //左侧剩余列数 默认为0
    int rightRemainingCols; //右侧剩余列数 默认为托盘列数
    int topRemainingRows; //上方剩余行数 默认为0
    int bottomRemainingRows; //下方剩余行数 默认为托盘行数
    boolean isFullLeftTop; //左上序列是否码满 默认为false
    boolean isFullRightBottom; //右下序列是否码满 默认为false
    int tryStartPosition; //尝试起始位置 （0左上，1右下。默认为0左上）
    int tryIndexLeftTop; //左上序列最后工件索引
    int tryIndexRightBottom; //右下序列最后工件索引
    int maxPartPositionNo; //最大工件位置号 默认为0
    double palletTorqueX; //X方向扭矩 （向右为正）
    double palletTorqueY; //Y方向扭矩 （向上为正）
    double allowHorizontalOffsetLoad; //允许水平偏载扭矩
    double allowVerticalOffsetLoad; //允许垂直偏载扭矩

    public CPLPrePlanPallet() {
        this.palletizedWeight = 0.0;
        this.palletMoveToTopRows = 0;
        this.palletMoveToRightCols = 0;
        this.leftRemainingCols = 0;
        this.rightRemainingCols = 0;
        this.topRemainingRows = 0;
        this.bottomRemainingRows = 0;
        this.isFullLeftTop = false;
        this.isFullRightBottom = false;
        this.tryStartPosition = 0;
        this.tryIndexLeftTop = 0;
        this.tryIndexRightBottom = 0;
        this.maxPartPositionNo = 0;
        this.palletTorqueX = 0;
        this.palletTorqueY = 0;
    }

    /**
     * 计算符号函数
     */
    public static int sign(double value) {
        if (value > 0) {
            return 1;
        } else if (value < 0) {
            return -1;
        } else {
            return 0;
        }
    }
}
