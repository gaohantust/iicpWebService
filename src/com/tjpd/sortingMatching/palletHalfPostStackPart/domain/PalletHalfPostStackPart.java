package com.tjpd.sortingMatching.palletHalfPostStackPart.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "pallet_half_post_stack_part")
@Entity
@org.hibernate.annotations.Table(appliesTo="pallet_half_post_stack_part",comment="托盘半托已码放工件信息表")
public class PalletHalfPostStackPart extends BusinessEntity {
    /**
     * 托盘基础信息表ID
     */
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘基础信息表id",order=1)
    private String pallet_basic_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="区域编号",order=5)
    private String area_no;

    public String getArea_no() {
        return area_no;
    }

    public void setArea_no(String area_no) {
        this.area_no = area_no;
    }

    /**
     * 工件位置号
     */
    @Column(nullable = true)
    @ColumnExt(comment="工件位置号",order=2)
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

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="预码放开始时间",order=90)
    private Date pre_start_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="预码放结束时间",order=100)
    private Date pre_end_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="已码放开始时间",order=110)
    private Date palletized_start_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="已码放结束时间",order=120)
    private Date palletized_end_time;

    /**
     * 单位为毫米，存在小数情况
     */
    @Column(nullable = true)
    @ColumnExt(comment="单个工件厚度",order=130)
    private Double thickness;

    /**
     * 单位为千克
     */
    @Column(nullable = true)
    @ColumnExt(comment="单个工件重量",order=140)
    private Double weight;

    /**
     * 0未码放，1码放成功，2码放失败。
     */
    @Column(nullable = true)
    @ColumnExt(comment="码放状态",order=150)
    private Integer status;

    /**
     * 0否，1是 数据移入是用“是否已码满”更新该字段
     */
    @Column(nullable = true)
    @ColumnExt(comment="是否预码满",order=159)
    private Integer is_pre_full;

    public Integer getIs_pre_full() {
        return is_pre_full;
    }

    public void setIs_pre_full(Integer is_pre_full) {
        this.is_pre_full = is_pre_full;
    }

    /**
     * 0否，1是【已码放高度=最大码放高度；已码放高度+单个工件厚度>最大码放高度】
     */
    @Column(nullable = true)
    @ColumnExt(comment="是否已码满",order=160)
    private Integer is_full;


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

    public Integer getIs_full() {
        return is_full;
    }

    public void setIs_full(Integer is_full) {
        this.is_full = is_full;
    }
}
