package com.tjpd.sortingMatching.palletPreStackPart.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "pallet_pre_stack_part")
@Entity
@org.hibernate.annotations.Table(appliesTo="pallet_pre_stack_part",comment="托盘预码放工件信息表")
public class PalletPreStackPart extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘基础信息表id",order=1)
    private String pallet_basic_id;

    @Column(nullable = true)
    @ColumnExt(comment="工件位置号（从1开始，每个托盘中数值唯一）",order=2)
    private Integer part_position_no;

    @Column(nullable = true)
    @ColumnExt(comment="工件第一个网格行号",order=10)
    private Integer first_grid_row;

    @Column(nullable = true)
    @ColumnExt(comment="工件第一个网格列号",order=20)
    private Integer first_grid_column;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件型号",order=30)
    private String part_model;

    @Column(nullable = true)
    @ColumnExt(comment="放置角度",order=40)
    private Double place_angle;

    @Column(nullable = true)
    @ColumnExt(comment="托盘长度",order=50)
    private Double pallet_length;

    @Column(nullable = true)
    @ColumnExt(comment="托盘宽度",order=60)
    private Double pallet_width;

    @Column(nullable = true)
    @ColumnExt(comment="工件水平方向跨区域数",order=70)
    private Integer area_rows;

    @Column(nullable = true)
    @ColumnExt(comment="工件垂直方向跨区域数",order=80)
    private Integer area_cols;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件是否横向超出",order=90)
    private Integer is_over_row;

    @Column(nullable = true)
    @ColumnExt(comment="工件是否纵向超出",order=100)
    private Integer is_over_col;

    @Column(nullable = true)
    @ColumnExt(comment="工件第一个网格左上角X坐标",order=110)
    private Double first_grid_x;

    @Column(nullable = true)
    @ColumnExt(comment="工件第一个网格左上角Y坐标",order=120)
    private Double first_grid_y;

    @Column(nullable = true)
    @ColumnExt(comment="工件左上角X坐标",order=130)
    private Double left_top_x;

    @Column(nullable = true)
    @ColumnExt(comment="工件左上角Y坐标",order=140)
    private Double left_top_y;

    @Column(nullable = true)
    @ColumnExt(comment="工件放置点X坐标",order=150)
    private Double put_x;

    @Column(nullable = true)
    @ColumnExt(comment="工件放置点Y坐标",order=160)
    private Double put_y;

    @Column(nullable = true)
    @ColumnExt(comment="放置工件端拾器旋转角度",order=161)
    private Double put_rotation_angle;

    @Column(nullable = true)
    @ColumnExt(comment="工件放置点X坐标2",order=170)
    private Double put_x2;

    @Column(nullable = true)
    @ColumnExt(comment="工件放置点Y坐标2",order=180)
    private Double put_y2;

    @Column(nullable = true)
    @ColumnExt(comment="放置工件端拾器旋转角度2",order=181)
    private Double put_rotation_angle2;

    @Column(nullable = true)
    @ColumnExt(comment="工件放置高度",order=190)
    private Double put_height;

    /**
     * 即虚拟子托盘编号，特用于混码策略
     */
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="区域编号",order=200)
    private String area_no;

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

    public Double getPallet_length() {
        return pallet_length;
    }

    public void setPallet_length(Double pallet_length) {
        this.pallet_length = pallet_length;
    }

    public Double getPallet_width() {
        return pallet_width;
    }

    public void setPallet_width(Double pallet_width) {
        this.pallet_width = pallet_width;
    }

    public Integer getArea_rows() {
        return area_rows;
    }

    public void setArea_rows(Integer area_rows) {
        this.area_rows = area_rows;
    }

    public Integer getArea_cols() {
        return area_cols;
    }

    public void setArea_cols(Integer area_cols) {
        this.area_cols = area_cols;
    }

    public Integer getIs_over_row() {
        return is_over_row;
    }

    public void setIs_over_row(Integer is_over_row) {
        this.is_over_row = is_over_row;
    }

    public Integer getIs_over_col() {
        return is_over_col;
    }

    public void setIs_over_col(Integer is_over_col) {
        this.is_over_col = is_over_col;
    }

    public Double getLeft_top_x() {
        return left_top_x;
    }

    public void setLeft_top_x(Double left_top_x) {
        this.left_top_x = left_top_x;
    }

    public Double getLeft_top_y() {
        return left_top_y;
    }

    public void setLeft_top_y(Double left_top_y) {
        this.left_top_y = left_top_y;
    }

    public Double getFirst_grid_x() {
        return first_grid_x;
    }

    public void setFirst_grid_x(Double first_grid_x) {
        this.first_grid_x = first_grid_x;
    }

    public Double getFirst_grid_y() {
        return first_grid_y;
    }

    public void setFirst_grid_y(Double first_grid_y) {
        this.first_grid_y = first_grid_y;
    }

    public Double getPut_x() {
        return put_x;
    }

    public void setPut_x(Double put_x) {
        this.put_x = put_x;
    }

    public Double getPut_y() {
        return put_y;
    }

    public void setPut_y(Double put_y) {
        this.put_y = put_y;
    }

    public Double getPut_rotation_angle() {
        if (put_rotation_angle==null){
            put_rotation_angle=0.0;
        }
        return put_rotation_angle;
    }

    public void setPut_rotation_angle(Double put_rotation_angle) {
        if (put_rotation_angle==null){
            put_rotation_angle=0.0;
        }
        this.put_rotation_angle = put_rotation_angle;
    }

    public Double getPut_x2() {
        return put_x2;
    }

    public void setPut_x2(Double put_x2) {
        this.put_x2 = put_x2;
    }

    public Double getPut_y2() {
        return put_y2;
    }

    public void setPut_y2(Double put_y2) {
        this.put_y2 = put_y2;
    }

    public Double getPut_rotation_angle2() {
        if (put_rotation_angle2==null){
            put_rotation_angle2=0.0;
        }
        return put_rotation_angle2;
    }

    public void setPut_rotation_angle2(Double put_rotation_angle2) {
        if (put_rotation_angle2==null){
            put_rotation_angle2=0.0;
        }
        this.put_rotation_angle2 = put_rotation_angle2;
    }

    public Double getPut_height() {
        return put_height;
    }

    public void setPut_height(Double put_height) {
        this.put_height = put_height;
    }

    public String getArea_no() {
        return area_no;
    }

    public void setArea_no(String area_no) {
        this.area_no = area_no;
    }
}
