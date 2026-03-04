package com.tjpd.sorting.stationPartTemplateRealtimes.damain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "station_part_template_realtimes")
@Entity
@org.hibernate.annotations.Table(appliesTo="station_part_template_realtimes",comment="工位工件模板实时表")
public class StationPartTemplateRealtimes extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=1)
    private String task_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图型号",order=10)
    private String casing_model;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工位号(一级分拣工位)",order=20)
    private String station_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工位号(二级分拣工位)",order=25)
    private String station_no2;

    @Column(nullable = true,length = 200)
    @ColumnExt(comment="工件型号",order=30)
    private String part_model;

    @Column(nullable = true,length = 255)
    @ColumnExt(comment="工件型号",order=30)
    private String send_url;

    @Column(nullable = true,length = 100)
    @ColumnExt(comment="发送状态(0：失败，1：成功)",order=40)
    private Integer send_status;


    public String getStation_no2() {
        return station_no2;
    }

    public void setStation_no2(String station_no2) {
        this.station_no2 = station_no2;
    }

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public String getCasing_model() {
        return casing_model;
    }

    public void setCasing_model(String casing_model) {
        this.casing_model = casing_model;
    }

    public String getStation_id() {
        return station_id;
    }

    public void setStation_id(String station_id) {
        this.station_id = station_id;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public String getSend_url() {
        return send_url;
    }

    public void setSend_url(String send_url) {
        this.send_url = send_url;
    }

    public Integer getSend_status() {
        return send_status;
    }

    public void setSend_status(Integer send_status) {
        this.send_status = send_status;
    }
}
