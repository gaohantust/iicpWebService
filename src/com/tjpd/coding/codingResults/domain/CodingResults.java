package com.tjpd.coding.codingResults.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "coding_results")
@Entity
@org.hibernate.annotations.Table(appliesTo="coding_results",comment="打码结果基础表")
public class CodingResults extends BusinessEntity {

    @Column(nullable = true)
    @ColumnExt(comment="开始时间",order=1)
    private Date start_time;

    @Column(nullable = true)
    @ColumnExt(comment="结束时间",order=10)
    private Date end_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=20)
    private String task_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="一级工位编号",order=30)
    private String station_no;
    @Column(nullable = true,length = 41)
    @ColumnExt(comment="二级工位编号",order=30)
    private String station_no2;

    @Column(nullable = true)
    @ColumnExt(comment="打码方式（1自动，2人工）",order=40)
    private Integer code_way;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="打码旋转角度",order=50)
    private String casing_model;

    @Column(nullable = true)
    @ColumnExt(comment="工件总数量",order=60)
    private Integer qty;

    @Column(nullable = true)
    @ColumnExt(comment="需打码数量",order=50)
    private Integer need_code_qty;

    public String getStation_no2() {
        return station_no2;
    }

    public void setStation_no2(String station_no2) {
        this.station_no2 = station_no2;
    }

    public Date getStart_time() {
        return start_time;
    }

    public void setStart_time(Date start_time) {
        this.start_time = start_time;
    }

    public Date getEnd_time() {
        return end_time;
    }

    public void setEnd_time(Date end_time) {
        this.end_time = end_time;
    }

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public String getStation_no() {
        return station_no;
    }

    public void setStation_no(String station_no) {
        this.station_no = station_no;
    }

    public Integer getCode_way() {
        return code_way;
    }

    public void setCode_way(Integer code_way) {
        this.code_way = code_way;
    }

    public String getCasing_model() {
        return casing_model;
    }

    public void setCasing_model(String casing_model) {
        this.casing_model = casing_model;
    }

    public Integer getQty() {
        return qty;
    }

    public void setQty(Integer qty) {
        this.qty = qty;
    }

    public Integer getNeed_code_qty() {
        return need_code_qty;
    }

    public void setNeed_code_qty(Integer need_code_qty) {
        this.need_code_qty = need_code_qty;
    }
}
