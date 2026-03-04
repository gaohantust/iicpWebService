package com.tjpd.pulish.polisher.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import com.tjpd.platform.util.json.annotation.RefJsonWrite;

import javax.persistence.*;
import java.util.Date;

@Table(name = "polishers")
@Entity
@org.hibernate.annotations.Table(appliesTo="polishers",comment="磨具配置参数表")
public class Polisher extends BusinessEntity {
    @Column(name = "polisher_no",nullable = true,length = 40)
    @ColumnExt(comment="磨具编号",order=1)
    private String polisher_no;

    @Column(name = "polisher_name",nullable = true,length = 40)
    @ColumnExt(comment="磨具名称",order=10)
    private String polisher_name;

    @Column(name = "polisher_type",nullable = true)
    @ColumnExt(comment="磨具类型",order=20)
    private Integer polisher_type;

    @Column(name = "polisher_length",nullable = true)
    @ColumnExt(comment="磨具长度",order=30)
    private Double polisher_length;

    @Column(name = "polisher_width",nullable = true)
    @ColumnExt(comment="磨具宽度",order=40)
    private Double polisher_width;

    @Column(name = "tip_diameter",nullable = true)
    @ColumnExt(comment="尖部直径",order=50)
    private Double tip_diameter;

    @Column(name = "fat_diameter",nullable = true)
    @ColumnExt(comment="粗刀直径",order=51)
    private Double fat_diameter;

    @Column(name = "thin_diameter",nullable = true)
    @ColumnExt(comment="细刀直径",order=52)
    private Double thin_diameter;

    @Column(name = "min_work_height",nullable = true)
    @ColumnExt(comment="最小工作高度",order=60)
    private Double min_work_height;

    @Column(name = "polish_depth",nullable = true)
    @ColumnExt(comment="打磨深度",order=70)
    private Double polish_depth;

    @Column(name = "max_part_templates",nullable = true)
    @ColumnExt(comment="最大工件模板数",order=80)
    private Integer max_part_templates;

    @Column(name = "start_use_date",nullable = true)
    @ColumnExt(comment="开始使用日期",order=90)
    private Date start_use_date;

    @Column(name = "service_life",nullable = true)
    @ColumnExt(comment="使用寿命",order=100)
    private Integer service_life;

    @Column(name = "vision_dirs",nullable = true,length = 512)
    @ColumnExt(comment="视觉工控机报文目录",order=110)
    private String vision_dirs;

    @Column(name = "status",nullable = true)
    @ColumnExt(comment="状态",order=120)
    private Integer status;

    // 最后更新时间
    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = true)
    @RefJsonWrite
    @ColumnExt(comment="最后更新时间",order=130)
    private Date last_update_time;

    @Column(name = "rotation_direction",nullable = true)
    @ColumnExt(comment="旋转方向",order=140)
    private Integer rotation_direction;

    @Column(name = "station_no",nullable = true,length = 40)
    @ColumnExt(comment="工位编号",order=150)
    private String station_no;

    public Integer getRotation_direction() {
        return rotation_direction;
    }

    public void setRotation_direction(Integer rotation_direction) {
        this.rotation_direction = rotation_direction;
    }

    public String getStation_no() {
        return station_no;
    }

    public void setStation_no(String station_no) {
        this.station_no = station_no;
    }

    public Date getLast_update_time() {
        return last_update_time;
    }

    public void setLast_update_time(Date last_update_time) {
        this.last_update_time = last_update_time;
    }

    public String getPolisher_no() {
        return polisher_no;
    }

    public void setPolisher_no(String polisher_no) {
        this.polisher_no = polisher_no;
    }

    public String getPolisher_name() {
        return polisher_name;
    }

    public void setPolisher_name(String polisher_name) {
        this.polisher_name = polisher_name;
    }

    public Integer getPolisher_type() {
        return polisher_type;
    }

    public void setPolisher_type(Integer polisher_type) {
        this.polisher_type = polisher_type;
    }

    public Double getPolisher_length() {
        return polisher_length;
    }

    public void setPolisher_length(Double polisher_length) {
        this.polisher_length = polisher_length;
    }

    public Double getPolisher_width() {
        return polisher_width;
    }

    public void setPolisher_width(Double polisher_width) {
        this.polisher_width = polisher_width;
    }

    public Double getTip_diameter() {
        return tip_diameter;
    }

    public void setTip_diameter(Double tip_diameter) {
        this.tip_diameter = tip_diameter;
    }

    public Double getFat_diameter() {
        return fat_diameter;
    }

    public void setFat_diameter(Double fat_diameter) {
        this.fat_diameter = fat_diameter;
    }

    public Double getThin_diameter() {
        return thin_diameter;
    }

    public void setThin_diameter(Double thin_diameter) {
        this.thin_diameter = thin_diameter;
    }

    public Double getMin_work_height() {
        return min_work_height;
    }

    public void setMin_work_height(Double min_work_height) {
        this.min_work_height = min_work_height;
    }

    public Double getPolish_depth() {
        return polish_depth;
    }

    public void setPolish_depth(Double polish_depth) {
        this.polish_depth = polish_depth;
    }

    public Integer getMax_part_templates() {
        return max_part_templates;
    }

    public void setMax_part_templates(Integer max_part_templates) {
        this.max_part_templates = max_part_templates;
    }

    public Date getStart_use_date() {
        return start_use_date;
    }

    public void setStart_use_date(Date start_use_date) {
        this.start_use_date = start_use_date;
    }

    public Integer getService_life() {
        return service_life;
    }

    public void setService_life(Integer service_life) {
        this.service_life = service_life;
    }

    public String getVision_dirs() {
        return vision_dirs;
    }

    public void setVision_dirs(String vision_dirs) {
        this.vision_dirs = vision_dirs;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
