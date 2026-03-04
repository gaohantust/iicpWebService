package com.tjpd.sortingMatching.palletPostStackPart.domain;

import com.tjpd.extension.plugin.palletizerStrategy.FindPalletPositionResultEnum;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.Date;
import java.util.Map;

@Table(name = "pallet_post_stack_part")
@Entity
@org.hibernate.annotations.Table(appliesTo="pallet_post_stack_part",comment="托盘已码放工件信息表")
public class PalletPostStackPart extends BusinessEntity {

    /**
     * 托盘基础信息表ID
     */
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘基础信息表id",order=1)
    private String pallet_basic_id;

    /**
     * 工件位置号
     */
    @Column(nullable = true)
    @ColumnExt(comment="工件位置号,从1开始",order=2)
    private Integer part_position_no;

    /**
     * 工件绑定矩形左上角占用的网格
     */
    @Column(nullable = true)
    @ColumnExt(comment="工件第一个网格行号",order=10)
    private Integer first_grid_row;

    /**
     * 工件绑定矩形左上角占用的网格
     */
    @Column(nullable = true)
    @ColumnExt(comment="工件第一个网格列号",order=20)
    private Integer first_grid_column;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="放置工件型号",order=30)
    private String part_model;

//    @Column(nullable = true,length = 40)
//    @ColumnExt(comment="放置工件型号",order=32)
//    private String request_id;


    /**
     * 0-360°
     */
    @Column(nullable = true)
    @ColumnExt(comment="放置角度",order=40)
    private Double place_angle;

    @Column(nullable = true)
    @ColumnExt(comment="已码放工件数量",order=50)
    private Integer palletized_qty;

    /**
     * 单位为毫米
     */
    @Column(nullable = true)
    @ColumnExt(comment="已码放工件高度",order=60)
    private Double palletized_height;

    @Column(nullable = true)
    @ColumnExt(comment="预码放工件数量",order=70)
    private Integer pre_palletized_qty;

    /**
     * 单位为毫米
     */
    @Column(nullable = true)
    @ColumnExt(comment="预码放工件高度",order=80)
    private Double pre_palletized_height;

    /*
    * 预码放开始时间
    * */
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="预码放开始时间",order=81)
    private Date pre_start_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="预码放结束时间",order=82)
    private Date pre_end_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="已码放开始时间",order=83)
    private Date palletized_start_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="已码放结束时间",order=84)
    private Date palletized_end_time;

    /**
     * 单位为毫米，存在小数情况
     */
    @Column(nullable = true)
    @ColumnExt(comment="单个工件厚度",order=90)
    private Double thickness;

    /**
     * 单位为千克
     */
    @Column(nullable = true)
    @ColumnExt(comment="单个工件重量",order=100)
    private Double weight;

    /**
     * 0未码放，1码放成功，2码放失败。
     */
    @Column(nullable = true)
    @ColumnExt(comment="码放状态",order=110)
    private Integer status;

    /**
     * 0否，1是
     */
    @Column(nullable = true)
    @ColumnExt(comment="是否预码满",order=111)
    private int is_pre_full;

    /**
     * 0否，1是【已码放高度=最大码放高度；已码放高度+单个工件厚度>最大码放高度】
     */
    @Column(nullable = true)
    @ColumnExt(comment="是否已码满",order=120)
    private int is_full;

    /**
     * 即虚拟子托盘编号，特用于混码策略
     */
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="区域编号",order=130)
    private String area_no;

    /**
     * 是否第一次使用
     * 0否，1是
     */
    @Transient
    private int is_first_use;

    /**
     * 端拾器放置高度
     */
    @Transient
    private Double suckerPlacementHeight;

    /*
    *是否分拣（0：跳过， 1：正常， 2：工件尺寸超过托盘，3：工件流向不同无可用托盘，4：请求工件非已分拣工件）
    * */
    @Transient
    private Integer is_sort;

    /**
     * 是否调用拉走托盘策略  0，默认    1，无需调用拉走托盘策略    2需要调用拉走托盘策略
     */
    @Transient
    private int is_call_pullaway_pallet_strategy;

    /**
     * 是否更换过混码托盘 true 更换过/false 没更换过
     */
    @Transient
    private boolean isReplacedMixPallet;

    /**
     * 是否找到更换的托盘 true 找到更换托盘/false 未找到更换托盘
     */
    @Transient
    private boolean is_pulling;

    /**
     * 是否托盘禁用 true 已禁用/false 为禁用
     */
    @Transient
    private boolean is_disabled_pallet;

    /**
     * 查找托盘位置结果集合”Map<String托盘位置编号，FindPalletPositionResultEnum findResult查找托盘位置结果>
     */
    @Transient
    private Map<String, FindPalletPositionResultEnum> findResultMap;

    public Map<String, FindPalletPositionResultEnum> getFindResultMap() {
        return findResultMap;
    }

    public void setFindResultMap(Map<String, FindPalletPositionResultEnum> findResultMap) {
        this.findResultMap = findResultMap;
    }

    public boolean getIs_disabled_pallet() {
        return is_disabled_pallet;
    }

    public void setIs_disabled_pallet(boolean is_disabled_pallet) {
        this.is_disabled_pallet = is_disabled_pallet;
    }

    public boolean getIsReplacedMixPallet() {
        return isReplacedMixPallet;
    }

    public void setIsReplacedMixPallet(boolean replacedMixPallet) {
        isReplacedMixPallet = replacedMixPallet;
    }

    public int getIs_call_pullaway_pallet_strategy() {
        return is_call_pullaway_pallet_strategy;
    }

    public void setIs_call_pullaway_pallet_strategy(int is_call_pullaway_pallet_strategy) {
        this.is_call_pullaway_pallet_strategy = is_call_pullaway_pallet_strategy;
    }

    public boolean getIs_pulling() {
        return is_pulling;
    }

    public void setIs_pulling(boolean is_pulling) {
        this.is_pulling = is_pulling;
    }

    public String getPallet_basic_id() {
        return pallet_basic_id;
    }

    public void setPallet_basic_id(String pallet_basic_id) {
        this.pallet_basic_id = pallet_basic_id;
    }

    public Integer getPart_position_no() {
        return part_position_no;
    }

    public void setPart_position_no(Integer part_position_no) {
        this.part_position_no = part_position_no;
    }

    public Integer getFirst_grid_row() {
        return first_grid_row;
    }

    public void setFirst_grid_row(Integer first_grid_row) {
        this.first_grid_row = first_grid_row;
    }

    public Integer getFirst_grid_column() {
        return first_grid_column;
    }

    public void setFirst_grid_column(Integer first_grid_column) {
        this.first_grid_column = first_grid_column;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public Double getPlace_angle() {
        return place_angle;
    }

    public void setPlace_angle(Double place_angle) {
        this.place_angle = place_angle;
    }

    public Integer getPalletized_qty() {
        return palletized_qty;
    }

    public void setPalletized_qty(Integer palletized_qty) {
        this.palletized_qty = palletized_qty;
    }

    public Double getPalletized_height() {
        return palletized_height;
    }

    public void setPalletized_height(Double palletized_height) {
        this.palletized_height = palletized_height;
    }

    public Integer getPre_palletized_qty() {
        return pre_palletized_qty;
    }

    public void setPre_palletized_qty(Integer pre_palletized_qty) {
        this.pre_palletized_qty = pre_palletized_qty;
    }

    public Double getPre_palletized_height() {
        return pre_palletized_height;
    }

    public void setPre_palletized_height(Double pre_palletized_height) {
        this.pre_palletized_height = pre_palletized_height;
    }

    public Date getPre_start_time() {
        return pre_start_time;
    }

    public void setPre_start_time(Date pre_start_time) {
        this.pre_start_time = pre_start_time;
    }

    public Date getPre_end_time() {
        return pre_end_time;
    }

    public void setPre_end_time(Date pre_end_time) {
        this.pre_end_time = pre_end_time;
    }

    public Date getPalletized_start_time() {
        return palletized_start_time;
    }

    public void setPalletized_start_time(Date palletized_start_time) {
        this.palletized_start_time = palletized_start_time;
    }

    public Date getPalletized_end_time() {
        return palletized_end_time;
    }

    public void setPalletized_end_time(Date palletized_end_time) {
        this.palletized_end_time = palletized_end_time;
    }

    public Double getThickness() {
        return thickness;
    }

    public void setThickness(Double thickness) {
        this.thickness = thickness;
    }

    public Double getWeight() {
        return weight;
    }

    public void setWeight(Double weight) {
        this.weight = weight;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public int getIs_pre_full() {
        return is_pre_full;
    }

    public void setIs_pre_full(int is_pre_full) {
        this.is_pre_full = is_pre_full;
    }

    public int getIs_full() {
        return is_full;
    }

    public void setIs_full(int is_full) {
        this.is_full = is_full;
    }

    public int getIs_first_use() {
        return is_first_use;
    }

    public void setIs_first_use(int is_first_use) {
        this.is_first_use = is_first_use;
    }

    public Double getSuckerPlacementHeight() {
        return suckerPlacementHeight;
    }

    public void setSuckerPlacementHeight(Double suckerPlacementHeight) {
        this.suckerPlacementHeight = suckerPlacementHeight;
    }

    public Integer getIs_sort() {
        return this.is_sort;
    }

    public Boolean getIs_sort_eq(int value) {
        if(this.is_sort == null)
            return false;
        else
            return this.is_sort == value;
    }

    public void setIs_sort(Integer is_sort) {
        this.is_sort = is_sort;
    }

    public String getArea_no() {
        return area_no;
    }

    public void setArea_no(String area_no) {
        this.area_no = area_no;
    }

    @Override
    public String toString() {
        return "PalletPostStackPart{" +
                "pallet_basic_id='" + pallet_basic_id + '\'' +
                ", first_grid_row=" + first_grid_row +
                ", part_position_no=" + part_position_no +
//                ", request_id='" + request_id + '\'' +
                ", first_grid_column=" + first_grid_column +
                ", part_model='" + part_model + '\'' +
                ", place_angle=" + place_angle +
                ", palletized_qty=" + palletized_qty +
                ", palletized_height=" + palletized_height +
                ", pre_palletized_qty=" + pre_palletized_qty +
                ", pre_palletized_height=" + pre_palletized_height +
                ", thickness=" + thickness +
                ", weight=" + weight +
                ", status=" + status +
                ", is_pre_full=" + is_pre_full +
                ", is_full=" + is_full +
                ", pre_start_time=" + pre_start_time +
                ", pre_end_time=" + pre_end_time +
                ", palletized_start_time=" + palletized_start_time +
                ", palletized_end_time=" + palletized_end_time +
                ", is_first_use=" + is_first_use +
                ", suckerPlacementHeight=" + suckerPlacementHeight +
                ", is_sort=" + is_sort +
                '}';
    }
}
