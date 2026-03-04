package com.tjpd.sortingMatching.gotPositionNotReturnResult.domain;


import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "got_position_not_return_result")
@Entity
@org.hibernate.annotations.Table(appliesTo="got_position_not_return_result",comment="已请求托盘位置未返回码盘结果表")
public class GotPositionNotReturnResult extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=1)
    private String task_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图型号",order=10)
    private String casing_model;

    @Column(nullable = true)
    @ColumnExt(comment="工件序号",order=30)
    private int sort_number;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件型号",order=40)
    private String part_model;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="一级工位编号",order=50)
    private String station_no1;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="二级工位编号",order=60)
    private String station_no2;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="三级工位编号",order=70)
    private String station_no3;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="分配托盘位置编号",order=80)
    private String pallet_position_no;

    /*
    * 对于桁架静态链板线码盘工位，使用的虚拟托盘编号与此字段值相同
    * */
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="分配托盘编号",order=90)
    private String pallet_no;

    @Column(nullable = true)
    @ColumnExt(comment="工件位置号",order=100)
    private int part_position_no;

    /*
    * 即发送returnPart文件时间
    * */
    @Column(nullable = true)
    @ColumnExt(comment="请求托盘位置时间",order=110)
    private Date request_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘预码放工件信息表ID",order=120)
    private String pallet_pre_stack_part_id;
    /**
     * 南通象屿海装分拣添加字段
     * 页面点击确认分拣结果的时候，需要获取虚拟任务以及工件序号，来获取redis中需要连抓工件的真实信息。
     * 存储redis的key值，在页面点击分拣结果的时候，获取此字段值，赋值给钢板编号和工件序号，在save的时候使其能正确获取redis缓存数据，并删除缓存
     */
    @Column(nullable = true,length = 120)
    @ColumnExt(comment="redis中的key",order=130)
    private String redis_id;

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

    public int getSort_number() {
        return sort_number;
    }

    public void setSort_number(int sort_number) {
        this.sort_number = sort_number;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public String getStation_no1() {
        return station_no1;
    }

    public void setStation_no1(String station_no1) {
        this.station_no1 = station_no1;
    }

    public String getStation_no2() {
        return station_no2;
    }

    public void setStation_no2(String station_no2) {
        this.station_no2 = station_no2;
    }

    public String getStation_no3() {
        return station_no3;
    }

    public void setStation_no3(String station_no3) {
        this.station_no3 = station_no3;
    }

    public String getPallet_position_no() {
        return pallet_position_no;
    }

    public void setPallet_position_no(String pallet_position_no) {
        this.pallet_position_no = pallet_position_no;
    }

    public String getPallet_no() {
        return pallet_no;
    }

    public void setPallet_no(String pallet_no) {
        this.pallet_no = pallet_no;
    }

    public int getPart_position_no() {
        return part_position_no;
    }

    public void setPart_position_no(int part_position_no) {
        this.part_position_no = part_position_no;
    }

    public Date getRequest_time() {
        return request_time;
    }

    public void setRequest_time(Date request_time) {
        this.request_time = request_time;
    }

    public String getPallet_pre_stack_part_id() {
        return pallet_pre_stack_part_id;
    }

    public void setPallet_pre_stack_part_id(String pallet_pre_stack_part_id) {
        this.pallet_pre_stack_part_id = pallet_pre_stack_part_id;
    }

    public String getRedis_id() {
        return redis_id;
    }

    public void setRedis_id(String redis_id) {
        this.redis_id = redis_id;
    }
}
