package com.tjpd.sortingMatching.casingPartFeatures.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "casing_part_features")
@Entity
@org.hibernate.annotations.Table(appliesTo="casing_part_features",comment="套料图工件特征点表")
public class CasingPartFeatures extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图工件ID 对应套料图工件表id",order=1)
    private String casing_part_id;


    @Column(nullable = true)
    @ColumnExt(comment="基于钢板左上角的X坐标 mm",order=10)
    private double left_top_x_steel;

    @Column(nullable = true)
    @ColumnExt(comment="基于钢板左上角的Y坐标 mm",order=20)
    private double left_top_y_steel;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件左上角的X坐标 mm",order=30)
    private double left_top_x_part;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件左上角的Y坐标 mm",order=40)
    private double left_top_y_part;

    public String getCasing_part_id() {
        return casing_part_id;
    }

    public void setCasing_part_id(String casing_part_id) {
        this.casing_part_id = casing_part_id;
    }

    public double getLeft_top_x_steel() {
        return left_top_x_steel;
    }

    public void setLeft_top_x_steel(double left_top_x_steel) {
        this.left_top_x_steel = left_top_x_steel;
    }

    public double getLeft_top_y_steel() {
        return left_top_y_steel;
    }

    public void setLeft_top_y_steel(double left_top_y_steel) {
        this.left_top_y_steel = left_top_y_steel;
    }

    public double getLeft_top_x_part() {
        return left_top_x_part;
    }

    public void setLeft_top_x_part(double left_top_x_part) {
        this.left_top_x_part = left_top_x_part;
    }

    public double getLeft_top_y_part() {
        return left_top_y_part;
    }

    public void setLeft_top_y_part(double left_top_y_part) {
        this.left_top_y_part = left_top_y_part;
    }
}
