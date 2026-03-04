package com.tjpd.extension.plugin.palletizerStrategy;

public enum FindPalletPositionResultEnum {
    FIND_AVAILABLE_POSITION(0,"找到可用位置",50),
    OVER_WEIGHT(1,"超重",50),
    MIX_OVER_HEIGHT_PRE_FULL(2,"混码托盘超高且已预码满",50),
    PART_SIZE_OVER_PALLET(3,"工件尺寸大于托盘",50),
    PART_SUCKER_SIZE_OVER_PALLET(4,"工件与端拾器尺寸大于托盘",50),
    MIX_REACH_AREA_LIMITED(5,"混码托盘可达范围受限",50),
    SUCKER_HIT_BORDER(6,"端拾器碰边框",50),
    SUCKER_HIT_OTHER_PILES(7,"端拾器碰其他摞工件",50),
    NOT_SORTED_PART(8,"请求工件非已分拣工件",50),
    MIX_PALLET_WITHOUT_PART_FLOW(9,"无此工件流向的混码托盘",50),
    FOUR_ANGLES_GRIDDING_ERROR(10,"在当前托盘的端拾器中心点和边缘受限情况下工件无法放置，不再抓取",50),
    NOT_EXIST_PALLET(11,"没有就绪的可用托盘",50),
    PALLET_WITHOUT_PART_FLOW(12,"无此工件流向的实际托盘",49),//因为bug9347将这个原因的权重调低
    PALLET_WITHOUT_PART_MODEL(13,"无此工件型号的实际托盘",50),
    PALLET_UNABLE_PLACE_SIZE_PART(14,"托盘无法放置当前尺寸类型工件",50),
    PART_SHOULD_STACK_OTHER_STATION3(15,"当前工件应放在其他三级工位下",50),
    NOT_EXIST_MIX_PALLET(16,"打码失败的工件需要码放混码盘，没有就绪的可用混码托盘",50),
    PALLET_GRID_ERROR(97,"托盘网格错误",50),
    PART_GRID_ERROR(98,"工件网格错误",50),
    NO_AVAILABLE_POSITION(99,"无可用位置",50),
    TEMP_INNER_NO_AVAILABLE(100,"内部逻辑临时无可用位置，不在外部使用",-1);
    private int code;
    private String description;
    /**
     * 权重
     * 1、当一个托盘有多个无法放置工件原因时，会用权重高的替换权重低的，
     *    在com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy类saveDifferentKey方法中实现
     * 2、当打印日志时，权重小于0的，不会在日志中添加无法放置工件的原因，
     *    在com.tjpd.setting.palletPosition.service.PalletPositionService类getPalletDetail方法中实现
     * */
    private int weight;

    private FindPalletPositionResultEnum(int code,String description,int weight){
        this.code = code;
        this.description = description;
        this.weight = weight;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = weight;
    }
}
