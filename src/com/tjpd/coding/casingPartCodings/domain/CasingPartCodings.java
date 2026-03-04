package com.tjpd.coding.casingPartCodings.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "casing_part_codings")
@Entity
@org.hibernate.annotations.Table(appliesTo="casing_part_codings",comment="套料图工件打码位置表")
public class CasingPartCodings extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图工件ID",order=1)
    private String casing_part_id;

    @Column(nullable = true)
    @ColumnExt(comment="基于钢板的打码位置中心点X坐标",order=10)
    private double code_x_steel;

    @Column(nullable = true)
    @ColumnExt(comment="基于钢板的打码位置中心点Y坐标",order=20)
    private double code_y_steel;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件的打码位置中心点X坐标",order=30)
    private double code_x_part;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件的打码位置中心点Y坐标",order=40)
    private double code_y_part;

    @Column(nullable = true)
    @ColumnExt(comment="打码旋转角度",order=50)
    private double rotation_angle;

    @Column(nullable = true)
    @ColumnExt(comment="打码框长度",order=60)
    private double length;

    @Column(nullable = true)
    @ColumnExt(comment="打码框宽度",order=50)
    private double width;

    public String getCasing_part_id() {
        return casing_part_id;
    }

    public void setCasing_part_id(String casing_part_id) {
        this.casing_part_id = casing_part_id;
    }

    public double getCode_x_steel() {
        return code_x_steel;
    }

    public void setCode_x_steel(double code_x_steel) {
        this.code_x_steel = code_x_steel;
    }

    public double getCode_y_steel() {
        return code_y_steel;
    }

    public void setCode_y_steel(double code_y_steel) {
        this.code_y_steel = code_y_steel;
    }

    public double getCode_x_part() {
        return code_x_part;
    }

    public void setCode_x_part(double code_x_part) {
        this.code_x_part = code_x_part;
    }

    public double getCode_y_part() {
        return code_y_part;
    }

    public void setCode_y_part(double code_y_part) {
        this.code_y_part = code_y_part;
    }

    public double getRotation_angle() {
        return rotation_angle;
    }

    public void setRotation_angle(double rotation_angle) {
        this.rotation_angle = rotation_angle;
    }

    public double getLength() {
        return length;
    }

    public void setLength(double length) {
        this.length = length;
    }

    public double getWidth() {
        return width;
    }

    public void setWidth(double width) {
        this.width = width;
    }
}
