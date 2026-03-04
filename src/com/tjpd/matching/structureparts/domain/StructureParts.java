package com.tjpd.matching.structureparts.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
/**
 * @author maohaiyang
 * @date 2023/10/23
 */
@Table(name = "structure_parts")
@Entity
@org.hibernate.annotations.Table(appliesTo="structure_parts",comment="结构件表")
public class StructureParts extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment = "结构件型号")
    private String structure_model;
    @Column(nullable = true)
    @ColumnExt(comment = "总层数")
    private int total_layers;
    @Column(nullable = true)
    @ColumnExt(comment = "工桩高度")
    private double stake_height;
    @Column(nullable = true)
    @ColumnExt(comment = "图纸形式")
    private int casing_form;

    public String getStructure_model() {
        return structure_model;
    }

    public void setStructure_model(String structure_model) {
        this.structure_model = structure_model;
    }

    public int getTotal_layers() {
        return total_layers;
    }

    public void setTotal_layers(int total_layers) {
        this.total_layers = total_layers;
    }

    public double getStake_height() {
        return stake_height;
    }

    public void setStake_height(double stake_height) {
        this.stake_height = stake_height;
    }

    public int getCasing_form() {
        return casing_form;
    }

    public void setCasing_form(int casing_form) {
        this.casing_form = casing_form;
    }
}
