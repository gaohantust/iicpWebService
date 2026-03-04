package com.tjpd.matching.sourcepalletpreplan.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * @author hanyubao
 */
@Table(name = "source_pallet_preplan")
@Entity
@org.hibernate.annotations.Table(appliesTo="source_pallet_preplan",comment="来料托盘预规划记录表")
public class SourcePalletPreplan extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=10)
    private String task_no;
    @Column(nullable = true,length = 50)
    @ColumnExt(comment="需规划工件型号",order=20)
    private String part_model;
    @Column(nullable = true)
    @ColumnExt(comment="工件尺寸类型编号",order=30)
    private int size_type_no;
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件尺寸类型id",order=40)
    private String size_type_id;
    @Column(nullable = true)
    @ColumnExt(comment="需规划工件数量",order=50)
    private int palletized_qty;

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }


    public String getSize_type_id() {
        return size_type_id;
    }

    public void setSize_type_id(String size_type_id) {
        this.size_type_id = size_type_id;
    }

    public int getSize_type_no() {
        return size_type_no;
    }

    public void setSize_type_no(int size_type_no) {
        this.size_type_no = size_type_no;
    }

    public int getPalletized_qty() {
        return palletized_qty;
    }

    public void setPalletized_qty(int palletized_qty) {
        this.palletized_qty = palletized_qty;
    }
}
