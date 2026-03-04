package com.tjpd.sortingMatching.standardPartFeatures.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "standard_part_features")
@Entity
@org.hibernate.annotations.Table(appliesTo="standard_part_features",comment="标准工件特征点表")
public class StandardPartFeatures extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="标准工件ID",order=1)
    private String standard_part_id;
    @Column(nullable = true)
    @ColumnExt(comment="基于工件左上角的X坐标",order=10)
    private double left_top_x_part;
    @Column(nullable = true)
    @ColumnExt(comment="基于工件左上角的y坐标",order=20)
    private double left_top_y_part;

    public String getStandard_part_id() {
        return standard_part_id;
    }

    public void setStandard_part_id(String standard_part_id) {
        this.standard_part_id = standard_part_id;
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
