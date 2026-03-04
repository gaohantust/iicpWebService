package com.tjpd.setting.palletType.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "pallet_types")
@Entity
@org.hibernate.annotations.Table(appliesTo="pallet_types",comment="托盘类型配置表")
public class PalletType extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘类型编号",order=1)
    private String size_type_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘类型名称",order=10)
    private String size_type_name;

    @Column(nullable = true)
    @ColumnExt(comment="托盘长度(单位mm)",order=20)
    private Double length;

    @Column(nullable = true)
    @ColumnExt(comment="托盘宽度(单位mm)",order=30)
    private Double width;

    @Column(nullable = true)
    @ColumnExt(comment="托盘边框高度(单位mm)",order=40)
    private Double height;

    @Column(nullable = true)
    @ColumnExt(comment="最大码放数量",order=50)
    private Integer max_qty;

    @Column(nullable = true)
    @ColumnExt(comment="最大码放高度",order=60)
    private Double max_height;

    @Column(nullable = true)
    @ColumnExt(comment="最大码放重量(单位kg)",order=70)
    private Double max_weight;

    @Column(nullable = true)
    @ColumnExt(comment="是否虚拟托盘(0否，1是。)",order=80)
    private Integer is_virtual;

    @Column(nullable = true)
    @ColumnExt(comment="可放置工件尺寸类型",order=90)
    private String part_types;

    @Column(nullable = false)
    @ColumnExt(comment="满盘空网格最大占比,可设置为0.15，表示空网格数低于15%时，该托盘无法再找到新的工件位置",order=100)
    private Double empty_grid_rate;

    public Double getEmpty_grid_rate() {
        return empty_grid_rate;
    }

    public void setEmpty_grid_rate(Double empty_grid_rate) {
        this.empty_grid_rate = empty_grid_rate;
    }

    public String getSize_type_no() {
        return size_type_no;
    }

    public void setSize_type_no(String size_type_no) {
        this.size_type_no = size_type_no;
    }

    public String getSize_type_name() {
        return size_type_name;
    }

    public void setSize_type_name(String size_type_name) {
        this.size_type_name = size_type_name;
    }

    public Double getLength() {
        return length;
    }

    public void setLength(Double length) {
        this.length = length;
    }

    public Double getWidth() {
        return width;
    }

    public void setWidth(Double width) {
        this.width = width;
    }

    public Double getHeight() {
        return height;
    }

    public void setHeight(Double height) {
        this.height = height;
    }

    public Integer getMax_qty() {
        return max_qty;
    }

    public void setMax_qty(Integer max_qty) {
        this.max_qty = max_qty;
    }

    public Double getMax_height() {
        return max_height;
    }

    public void setMax_height(Double max_height) {
        this.max_height = max_height;
    }

    public Double getMax_weight() {
        return max_weight;
    }

    public void setMax_weight(Double max_weight) {
        this.max_weight = max_weight;
    }

    public Integer getIs_virtual() {
        return is_virtual;
    }

    public void setIs_virtual(Integer is_virtual) {
        this.is_virtual = is_virtual;
    }

    public String getPart_types() {
        return part_types;
    }

    public void setPart_types(String part_types) {
        this.part_types = part_types;
    }
}
