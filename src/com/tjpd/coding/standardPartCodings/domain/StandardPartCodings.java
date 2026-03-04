package com.tjpd.coding.standardPartCodings.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "standard_part_codings")
@Entity
@org.hibernate.annotations.Table(appliesTo="standard_part_codings",comment="标准工件打码位置表")
public class StandardPartCodings extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="标准工件ID",order=1)
    private String standard_part_id;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件的打码位置中心点X坐标",order=10)
    private double code_x_part;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件的打码位置中心点Y坐标",order=20)
    private double code_y_part;

    @Column(nullable = true)
    @ColumnExt(comment="打码旋转角度",order=30)
    private double rotation_angle;

    @Column(nullable = true)
    @ColumnExt(comment="打码框长度",order=40)
    private double length;

    @Column(nullable = true)
    @ColumnExt(comment="打码框宽度",order=50)
    private double width;

    public String getStandard_part_id() {
        return standard_part_id;
    }

    public void setStandard_part_id(String standard_part_id) {
        this.standard_part_id = standard_part_id;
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
