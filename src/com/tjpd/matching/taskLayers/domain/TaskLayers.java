package com.tjpd.matching.taskLayers.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "task_layers")
@Entity
@org.hibernate.annotations.Table(appliesTo="task_layers",comment="生产任务层数表")
public class TaskLayers extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=1)
    private String task_no;

    @Column(nullable = true)
    @ColumnExt(comment="层号",order=20)
    private Integer layer_number;//从1开始，1为最底层

    @Column(nullable = true)
    @ColumnExt(comment="当前层任务状态",order=30)
    private Integer current_layer_status;//-1：已下发（未开始），1：执行中，2：已完成，98：自动强制结束，99：手动强制结束

    @Column(nullable = true)
    @ColumnExt(comment="总层数",order=40)
    private Integer total_layers;

    @Column(nullable = true)
    @ColumnExt(comment="工桩高度",order=50)
    private Double stake_height;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图型号",order=60)
    private String casing_model;//仅用于合盘

    @Column(nullable = true)
    @ColumnExt(comment="套料图状态",order=70)
    private Integer status;

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public Integer getLayer_number() {
        return layer_number;
    }

    public void setLayer_number(Integer layer_number) {
        this.layer_number = layer_number;
    }

    public Integer getCurrent_layer_status() {
        return current_layer_status;
    }

    public void setCurrent_layer_status(Integer current_layer_status) {
        this.current_layer_status = current_layer_status;
    }

    public Integer getTotal_layers() {
        return total_layers;
    }

    public void setTotal_layers(Integer total_layers) {
        this.total_layers = total_layers;
    }

    public Double getStake_height() {
        return stake_height;
    }

    public void setStake_height(Double stake_height) {
        this.stake_height = stake_height;
    }

    public String getCasing_model() {
        return casing_model;
    }

    public void setCasing_model(String casing_model) {
        this.casing_model = casing_model;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
