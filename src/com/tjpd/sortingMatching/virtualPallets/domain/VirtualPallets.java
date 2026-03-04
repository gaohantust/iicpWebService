package com.tjpd.sortingMatching.virtualPallets.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "virtual_pallets")
@Entity
@org.hibernate.annotations.Table(appliesTo="virtual_pallets",comment="虚拟托盘基础信息表")
public class VirtualPallets extends BusinessEntity {
    /**
     * 分拣工位停靠位
     */
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="分拣工位",order=1)
    private String sort_station_no;

    /**
     * 系统内唯一标识（不使用托盘表id，因为此处只是用于提供模板时排序）
     */
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="虚拟托盘位置编号",order=10)
    private String pallet_position_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图型号",order=20)
    private String casing_model;

    /**
     * 对应钢板编号/任务号
     */
    @Column(nullable = true,length = 255)
    @ColumnExt(comment="任务编号",order=30)
    private String task_no;

    @Column(nullable = true)
    @ColumnExt(comment="开始时间",order=40)
    private Date start_time;

    @Column(nullable = true)
    @ColumnExt(comment="结束时间",order=50)
    private Date end_time;

    /**
     * 1分拣进行中，2分拣已完成，3打码进行中，4打码已完成，5码盘进行中
     */
    @Column(nullable = true)
    @ColumnExt(comment="状态",order=60)
    private int status;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="码盘工位",order=70)
    private String stack_station_no;

    @Column(nullable = true,length = 200)
    @ColumnExt(comment="钢板就位报文文件名",order=80)
    private String start_soring_filename;

    /**
     * 0：默认，1：需结束，2：已结束
     */
    @Column(nullable = true)
    @ColumnExt(comment="强制结束任务状态",order=90)
    private int force_finish_status = 0;

    /**
     * 0：默认，1：需报工，2：已报工
     */
    @Column(nullable = true)
    @ColumnExt(comment="强制报工状态",order=100)
    private int report_status = 0;

    /**
     * 虚拟托盘在实际钢板分拣过程中的顺序号，从1开始，递增值为1
     */
    @Column(nullable = true)
    @ColumnExt(comment="虚拟托盘顺序号",order=110)
    private int sort_number;


    public String getStart_soring_filename() {
        return start_soring_filename;
    }

    public void setStart_soring_filename(String start_soring_filename) {
        this.start_soring_filename = start_soring_filename;
    }

    public String getSort_station_no() {
        return sort_station_no;
    }

    public void setSort_station_no(String sort_station_no) {
        this.sort_station_no = sort_station_no;
    }

    public String getPallet_position_no() {
        return pallet_position_no;
    }

    public void setPallet_position_no(String pallet_position_no) {
        this.pallet_position_no = pallet_position_no;
    }

    public String getCasing_model() {
        return casing_model;
    }

    public void setCasing_model(String casing_model) {
        this.casing_model = casing_model;
    }

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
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

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getStack_station_no() {
        return stack_station_no;
    }

    public void setStack_station_no(String stack_station_no) {
        this.stack_station_no = stack_station_no;
    }

    public int getForce_finish_status() {
        return force_finish_status;
    }

    public void setForce_finish_status(int force_finish_status) {
        this.force_finish_status = force_finish_status;
    }

    public int getReport_status() {
        return report_status;
    }

    public void setReport_status(int report_status) {
        this.report_status = report_status;
    }

    public int getSort_number() {
        return sort_number;
    }

    public void setSort_number(int sort_number) {
        this.sort_number = sort_number;
    }
}
