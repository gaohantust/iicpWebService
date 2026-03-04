package com.tjpd.sortingMatching.palletBasicHistory.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "pallet_basic_history")
@Entity
@org.hibernate.annotations.Table(appliesTo="pallet_basic_history",comment="托盘基础信息历史表")
public class PalletBasicHistory extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘编号",order=1)
    private String pallet_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="中控托盘编号 从RFID标签中可以读取到托盘编号,每个托盘的唯一编号",order=10)
    private String ccs_pallet_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘位置ID 即托盘位置编号",order=20)
    private String pallet_position_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘类型ID",order=30)
    private String pallet_type_id;

    @Column(nullable = true)
    @ColumnExt(comment="码垛开始时间",order=50)
    private Date start_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="码垛结束时间",order=60)
    private Date end_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="可放置工件尺寸类型",order=61)
    private String part_types;

    @Column(nullable = true,length = 500)
    @ColumnExt(comment="工件流向",order=70)
    private String part_flow;

    @Column(nullable = true)
    @ColumnExt(comment="码盘策略",order=71)
    private int pallet_strategy;

    @Column(nullable = true)
    @ColumnExt(comment="放置工件方式 1：凌空固定高度放置工件，2：凌空计算最小高度放置工件，3：按当前垛高度放置工件",order=72)
    private Integer put_part_type;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器固定释放高度,单位mm",order=73)
    private double sucker_fixed_height;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器动态最大释放高度,单位mm",order=74)
    private double sucker_max_height;

    @Column(nullable = true)
    @ColumnExt(comment="预码放重量",order=75)
    private double pre_weight;

    @Column(nullable = true)
    @ColumnExt(comment="预码放数量",order=76)
    private Integer pre_qty;

    @Column(nullable = true)
    @ColumnExt(comment="已码放重量",order=80)
    private double palletized_weight;

    @Column(nullable = true)
    @ColumnExt(comment="已码放数量",order=90)
    private int palletized_qty;

    @Column(nullable = true)
    @ColumnExt(comment="空置区域数量",order=100)
    private int empty_area_qty;

    @Column(nullable = true)
    @ColumnExt(comment="是否已预码放",order=110)
    private int is_pre_palletized;

    @Column(nullable = true)
    @ColumnExt(comment="是否混码",order=120)
    private int is_mixed;

    @Column(nullable = true)
    @ColumnExt(comment="是否已满",order=121)
    private int is_full;

    @Column(nullable = true)
    @ColumnExt(comment="工件间安全距离",order=130)
    private int part_interval;

    @Column(nullable = true)
    @ColumnExt(comment="托盘网格行数",order=140)
    private Integer pallet_grid_rows;

    @Column(nullable = true)
    @ColumnExt(comment="托盘网格列数",order=150)
    private Integer pallet_grid_columns;

    @Column(nullable = true)
    @ColumnExt(comment="状态",order=160)
    private Integer status;

    @Column(nullable = true)
    @ColumnExt(comment="未占用网格占比",order=161)
    private Double empty_grid_rate;

    @Column(nullable = true)
    @ColumnExt(comment="托盘用途",order=170)
    private Integer pallet_usage;

    @Column(nullable = true)
    @ColumnExt(comment="是否第一次使用",order=180)
    private Integer is_first_use;



    public int getPallet_strategy() {
        return pallet_strategy;
    }

    public void setPallet_strategy(int pallet_strategy) {
        this.pallet_strategy = pallet_strategy;
    }

    public Integer getPut_part_type() {
        return put_part_type;
    }

    public void setPut_part_type(Integer put_part_type) {
        this.put_part_type = put_part_type;
    }

    public double getSucker_fixed_height() {
        return sucker_fixed_height;
    }

    public void setSucker_fixed_height(double sucker_fixed_height) {
        this.sucker_fixed_height = sucker_fixed_height;
    }

    public double getSucker_max_height() {
        return sucker_max_height;
    }

    public void setSucker_max_height(double sucker_max_height) {
        this.sucker_max_height = sucker_max_height;
    }

    public int getIs_full() {
        return is_full;
    }

    public void setIs_full(int is_full) {
        this.is_full = is_full;
    }

    public String getPart_types() {
        return part_types;
    }

    public void setPart_types(String part_types) {
        this.part_types = part_types;
    }

    public String getPallet_no() {
        return pallet_no;
    }

    public void setPallet_no(String pallet_no) {
        this.pallet_no = pallet_no;
    }

    public String getCcs_pallet_no() {
        return ccs_pallet_no;
    }

    public void setCcs_pallet_no(String ccs_pallet_no) {
        this.ccs_pallet_no = ccs_pallet_no;
    }

    public String getPallet_position_id() {
        return pallet_position_id;
    }

    public void setPallet_position_id(String pallet_position_id) {
        this.pallet_position_id = pallet_position_id;
    }

    public String getPallet_type_id() {
        return pallet_type_id;
    }

    public void setPallet_type_id(String pallet_type_id) {
        this.pallet_type_id = pallet_type_id;
    }

    public Date getStart_time() {
        return start_time;
    }

    public void setStart_time(Date start_time) {
        this.start_time = start_time;
    }

    public Date getEnd_time() {
        return end_time;
    }

    public void setEnd_time(Date end_time) {
        this.end_time = end_time;
    }

    public String getPart_flow() {
        return part_flow;
    }

    public void setPart_flow(String part_flow) {
        this.part_flow = part_flow;
    }

    public double getPalletized_weight() {
        return palletized_weight;
    }

    public void setPalletized_weight(double palletized_weight) {
        this.palletized_weight = palletized_weight;
    }

    public int getPalletized_qty() {
        return palletized_qty;
    }

    public void setPalletized_qty(int palletized_qty) {
        this.palletized_qty = palletized_qty;
    }

    public int getEmpty_area_qty() {
        return empty_area_qty;
    }

    public void setEmpty_area_qty(int empty_area_qty) {
        this.empty_area_qty = empty_area_qty;
    }

    public int getIs_pre_palletized() {
        return is_pre_palletized;
    }

    public void setIs_pre_palletized(int is_pre_palletized) {
        this.is_pre_palletized = is_pre_palletized;
    }

    public int getIs_mixed() {
        return is_mixed;
    }

    public void setIs_mixed(int is_mixed) {
        this.is_mixed = is_mixed;
    }

    public int getPart_interval() {
        return part_interval;
    }

    public void setPart_interval(int part_interval) {
        this.part_interval = part_interval;
    }

    public Integer getPallet_grid_rows() {
        return pallet_grid_rows;
    }

    public void setPallet_grid_rows(Integer pallet_grid_rows) {
        this.pallet_grid_rows = pallet_grid_rows;
    }

    public Integer getPallet_grid_columns() {
        return pallet_grid_columns;
    }

    public void setPallet_grid_columns(Integer pallet_grid_columns) {
        this.pallet_grid_columns = pallet_grid_columns;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public double getPre_weight() {
        return pre_weight;
    }

    public void setPre_weight(double pre_weight) {
        this.pre_weight = pre_weight;
    }

    public Integer getPre_qty() {
        return pre_qty;
    }

    public void setPre_qty(Integer pre_qty) {
        this.pre_qty = pre_qty;
    }

    public Double getEmpty_grid_rate() {
        return empty_grid_rate;
    }

    public void setEmpty_grid_rate(Double empty_grid_rate) {
        this.empty_grid_rate = empty_grid_rate;
    }

    public Integer getPallet_usage() {
        return pallet_usage;
    }

    public void setPallet_usage(Integer pallet_usage) {
        this.pallet_usage = pallet_usage;
    }

    public Integer getIs_first_use() {
        return is_first_use;
    }

    public void setIs_first_use(Integer is_first_use) {
        this.is_first_use = is_first_use;
    }
}
