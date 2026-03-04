package com.tjpd.extension.plugin.sortingStrategy.sortingStrategy8;

import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 3.3.7.托盘型号摞工件Bean（继承托盘预分配工件实时实体）
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ModelPilePart extends PalletPreAllocatePartRealtimes {
    double partTopLeftX; //工件在托盘中的左上角坐标X
    double partTopLeftY; //工件在托盘中的左上角坐标Y
    double putY; //放置点y
    double putX; //放置点x
    double putRotationAngle; //放置工件端拾器旋转角度
    double minPutHeight; //最小放置高度
}
