package com.tjpd.extension.plugin.sortingStrategy.sortingStrategy8;

import lombok.Data;

import java.util.List;

/**
 * 3.3.6.考虑偏载的待码放型号摞Bean
 */
@Data
public class CPLWaitToStackModelPile {
    String partModel; //工件型号
    String partFlow; //工件流向
    int partQty; //工件数量
    double partThickness; //单工件厚度
    double partWeight; //单工件重量
    double pileHeight; //摞高度
    double pileWeight; //摞重量
    double partLength; //标准工件长
    double partWidth; //标准工件宽
    int partRows; //标准工件跨行数
    int partCols; //标准工件跨列数
    int partGridQty; //标准工件占用网格数（跨行数*跨列数）
    double coreX; //重心相对于工件左上角的X坐标
    double coreY; //重心相对于工件左上角的Y坐标
    List<ModelPilePart> partInfoList; //工件信息列表
    String palletBasicId; //托盘基础信息实体ID
    String palletPostStackPartId; //托盘已码放工件记录id
    int partPositionNo; //工件位置号
    int startRow; //开始行号
    int startCol; //开始列号
    int endRow; //结束行号

    int endCol; //结束列号
    double putAngle; //放置角度
    double pileTorqueX; //X方向扭矩
    double pileTorqueY; //Y方向扭矩

    double score; //力矩贡献得分
    double toTorqueLine; //与力矩比例直线距离
    double toPalletCenter; //与托盘中心距离

    String leftOrRightAndCenter;//左上右下还是中间0左上1右下2中间
}
