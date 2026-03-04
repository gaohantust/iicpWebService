package com.tjpd.sortingMatching.sortingResults.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "sorting_result_parts")
@Entity
@org.hibernate.annotations.Table(appliesTo="sorting_result_parts",comment="分拣/码盘结果工件记录表")
public class SortingResultParts extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="分拣结果工位记录ID",order=1)
    private String sorting_result_station_id;

    @Column(nullable = true)//1:：分拣记录，2：分拣+码盘记录，3：码盘记录
    @ColumnExt(comment="分拣结果工位记录ID",order=5)
    private Integer data_type;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="分拣工位",order=10)
    private String station_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="停靠位",order=20)
    private String station_no2;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="机器人/桁架",order=30)
    private String station_no3;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工序名称",order=31)
    private String process_name;

    @Column(nullable = true)
    @ColumnExt(comment="开始时间",order=40)
    private Date start_time;

    @Column(nullable = true)
    @ColumnExt(comment="结束时间",order=50)
    private Date end_time;
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=51)
    private String task_no;

    @Column(nullable = true)
    @ColumnExt(comment="工件序号",order=60)
    private int sort_number;

    @Column(nullable = true)
    @ColumnExt(comment="放置工件序号",order=61)
    private Integer new_sort_number;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件型号",order=70)
    private String part_model;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件SN",order=80)
    private String part_no;

    /**
     * 包括-1未分拣，1无工件、2未识别、3抓取失败、4码盘失败、
     * 5分拣（码盘）成功、8人工分拣成功、9人工码盘成功、10 应急分拣完成、
     * 98自动强制结束、99手动强制结束。
     */
    @Column(nullable = true)
    @ColumnExt(comment="分拣状态",order=90)
    private int sorted_state;

    @Column(nullable = true)
    @ColumnExt(comment="工件尺寸类型编号",order=100)
    private int size_type_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件尺寸类型id",order=110)
    private String size_type_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘位置编号",order=120)
    private String pallet_position_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘编号",order=130)
    private String pallet_no;
    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "中控托盘编号 ", order = 140)
    private String ccs_pallet_no;
    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "小塑箱编号 ", order = 150)
    private String pvc_box_no;
    @Column(nullable = true)
    @ColumnExt(comment="是否已处理",order=160)
    private Integer is_processed;

    public String getSorting_result_station_id() {
        return sorting_result_station_id;
    }

    public void setSorting_result_station_id(String sorting_result_station_id) {
        this.sorting_result_station_id = sorting_result_station_id;
    }

    public Integer getData_type() {
        return data_type;
    }

    public void setData_type(Integer data_type) {
        this.data_type = data_type;
    }

    public String getStation_no() {
        return station_no;
    }

    public void setStation_no(String station_no) {
        this.station_no = station_no;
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

    public String getProcess_name() {
        return process_name;
    }

    public void setProcess_name(String process_name) {
        this.process_name = process_name;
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

    public int getSort_number() {
        return sort_number;
    }

    public void setSort_number(int sort_number) {
        this.sort_number = sort_number;
    }

    public Integer getNew_sort_number() {
        return new_sort_number;
    }

    public void setNew_sort_number(Integer new_sort_number) {
        this.new_sort_number = new_sort_number;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public String getPart_no() {
        return part_no;
    }

    public void setPart_no(String part_no) {
        this.part_no = part_no;
    }

    public int getSorted_state() {
        return sorted_state;
    }

    public void setSorted_state(int sorted_state) {
        this.sorted_state = sorted_state;
    }

    public int getSize_type_no() {
        return size_type_no;
    }

    public void setSize_type_no(int size_type_no) {
        this.size_type_no = size_type_no;
    }

    public String getSize_type_id() {
        return size_type_id;
    }

    public void setSize_type_id(String size_type_id) {
        this.size_type_id = size_type_id;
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

    public String getCcs_pallet_no() {
        return ccs_pallet_no;
    }

    public void setCcs_pallet_no(String ccs_pallet_no) {
        this.ccs_pallet_no = ccs_pallet_no;
    }

    public String getPvc_box_no() {
        return pvc_box_no;
    }

    public void setPvc_box_no(String pvc_box_no) {
        this.pvc_box_no = pvc_box_no;
    }

    public Integer getIs_processed() {
        return is_processed;
    }

    public void setIs_processed(Integer is_processed) {
        this.is_processed = is_processed;
    }
}
