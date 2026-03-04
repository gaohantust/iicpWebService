package com.tjpd.extension.plugin.sortingStrategy.sortingStrategy8;

import lombok.Data;

/**
 * 3.3.9.托盘完整信息Bean
 */
@Data
public class Pallet {
    /**
     * 属性为监控中心“7.6.返回工位下的托盘位置信息”接口返回值的data数据创建
     */
    //  stationNo2	二级工位编号		string
    private String stationNo2;
    //  stationNo3	三级工位编号		string
    private String stationNo3;
    //  palletPositionNo	托盘位置编号		string
    private String palletPositionNo;
    //  palletPositionStatus	托盘位置状态 0：已禁用，1：已启用		int32
    private int palletPositionStatus;
    //  isSubPallet	是否子托盘 true：是，false：否		bool
    private boolean isSubPallet;
    //  isStandbyStation	是否备用工位 true：是，false：否		bool
    private boolean isStandbyStation;
    //  sortNumber	顺序号		int32
    private int sortNumber;
    //  parentPositionNo	父托盘位置编号		string
    private String parentPositionNo;
    //  flexiblePositionGroup	柔性托盘位置组		string
    private String flexiblePositionGroup;
    //  palletShortName	托盘位置简称		string

    private String palletShortName;
    //  palletUsage	允许托盘用途 -1未指定（默认），0分拣系统托盘，1来料托盘，2目标托盘		int32
    private int palletUsage;
    //  limitedPartFlow	限制托盘的工件流向		string
    private String limitedPartFlow;
    //  palletStrategy	码盘策略		int32
    private int palletStrategy;
    //  backStrategy	拉回托盘策略		int32
    private int backStrategy;
    //  isMixed	是否混码 true：是，false：否		bool
    private boolean isMixed;
    //  isLost	是否异常料筐 0否（默认值），1是		bool
    private boolean isLost;
    //  putPartType	放置工件方式 1：凌空固定高度放置工件，2：凌空计算最小高度放置工件，3：按当前垛高度放置工件		int32
    private int putPartType;
    //  suckerFixedHeight	端拾器固定释放高度 单位mm		double
    private double suckerFixedHeight;
    //  suckerMaxHeight	端拾器动态最大释放高度 单位mm		double
    private double suckerMaxHeight;
    //  xOnParentPallet	在父托盘位置X 托盘左上角距父托盘左上角横向长度。虚拟子托盘为必须项		double
    private double xOnParentPallet;
    //  yOnParentPallet	在父托盘位置Y 托盘左上角距父托盘左上角纵向长度。虚拟子托盘为必须项		double
    private double yOnParentPallet;
    //  palletTypeNo	托盘类型编号		string
    private String palletTypeNo;
    //  palletTypeName	托盘类型名称		string
    private String palletTypeName;
    //  palletLength	托盘长度 单位mm		double
    private double palletLength;
    //  palletWidth	托盘宽度 单位mm		double
    private double palletWidth;
    //  palletBorderHeight	托盘边框高度 单位mm		double
    private double palletBorderHeight;
    //  maxQty	最大码放数量		int32
    private int maxQty;
    //  maxHeight	最大码放高度		double
    private double maxHeight;
    //  maxWeight	最大码放重量 单位kg		double
    private double maxWeight;
    //  isVirtual	是否虚拟托盘 true：是，false：否		bool
    private boolean isVirtual;
    //  partTypes	可放置工件尺寸类型 多种尺寸类型用，尺寸类型编号拼接。例如10,20		string
    private String partTypes;
    //  emptyGridMaxRate	满盘空网格最大占比 可设置为0.15，表示空网格数低于15%时，该托盘无法再找到新的工件位置		double
    private double emptyGridMaxRate;
    //
    //	以下为托盘基础信息表中小驼峰格式的属性：
    //  palletNo	托盘编号		string
    private String palletNo;
    //  ccsPalletNo	中控托盘编号		string
    private String ccsPalletNo;
    //  startTime	码垛开始时间		string
    private String startTime;
    //  endTime	码垛结束时间		string
    private String endTime;
    //  partFlow	工件流向		string
    private String partFlow;
    //  preWeight	预码放重量		double
    private double preWeight;
    //  preQty	预码放数量		int32
    private int preQty;
    //  palletizedWeight	已码放重量		double
    private double palletizedWeight;
    //  palletizedQty	已码放数量		int32
    private int palletizedQty;
    //  isPrePalletized	是否已预码放		int32
    private int isPrePalletized;
    //  isFull	是否已满		int32
    //  partInterval	工件间安全距离		int32
    private int partInterval;
    //  palletGridRows	托盘网格行数		int32
    private int palletGridRows;
    //  palletGridColumns	托盘网格列数		int32
    private int palletGridColumns;
    //  status	（就绪）状态		int32
    private int status;
    //  emptyGridRate	未占用网格占比		double
    private double emptyGridRate;
    //  isFirstUse	是否第一次使用		int32
    private int isFirstUse;
    //  readyTime	托盘就绪时间		string
    private String readyTime;
    //  actualPalletUsage	实际托盘用途 -1未指定（默认），0分拣系统托盘，1来料托盘，2目标托盘		int32
    private int actualPalletUsage;
    //  isDelivered	是否呼叫中 true：是，false：否（默认值）取自“托盘已呼叫表”		bool
    private boolean isDelivered;
    private double allowHorizontalOffsetLoad; //允许水平偏载扭矩
    private double allowVerticalOffsetLoad; //允许垂直偏载扭矩
}
