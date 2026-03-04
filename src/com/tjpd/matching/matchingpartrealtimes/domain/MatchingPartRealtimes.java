package com.tjpd.matching.matchingpartrealtimes.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.Date;

/**
 * @author hanyubao
 */
@Table(name = "matching_part_realtimes")
@Entity
@org.hibernate.annotations.Table(appliesTo="matching_part_realtimes",comment="配盘合盘工件实时表")
public class MatchingPartRealtimes extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=1)
    private String task_no;

    @Column(nullable = true)
    @ColumnExt(comment="任务类型(1配盘任务，2合盘任务)",order=10)
    private Integer task_type;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="三级工位编号",order=20)
    private String station_no3;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="二级工位编号",order=30)
    private String station_no2;

    @Column(nullable = true,length = 50)
    @ColumnExt(comment="工件型号",order=40)
    private String part_model;

    @Column(nullable = true)
    @ColumnExt(comment="层号(只用于合盘，非合盘任务为0)",order=50)
    private Integer layer_number;

    @Column(nullable = true)
    @ColumnExt(comment="工件序号",order=60)
    private Integer sort_number;

    @Column(nullable = true)
    @ColumnExt(comment = "工件尺寸类型编号", order = 61)
    private int size_type_no;

    @Column(nullable = true)
    @ColumnExt(comment = "工件尺寸类型id", order = 62)
    private String size_type_id;

    @Column(nullable = true)
    @ColumnExt(comment = "抓取工件类型", order = 63)
    private Integer grab_type;

    @Column(nullable = true)
    @ColumnExt(comment="结构件型号(只用于合盘)",order=70)
    private String structure_model;


    @Column(nullable = true)
    @ColumnExt(comment="预规划可分拣 0否；1是（可分拣）",order=71)
    private int preplan_sortable;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="来料托盘编号(托盘基础信息表ID)",order=80)
    private String source_pallet_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="来料托盘位置编号",order=90)
    private String source_pallet_position_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="来料托盘中控编号",order=100)
    private String source_ccs_pallet_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="目标托盘编号",order=110)
    private String target_pallet_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="目标托盘位置编号",order=120)
    private String target_pallet_position_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="目标托盘中控编号",order=130)
    private String target_ccs_pallet_no;

    @Column(nullable = true)
    @ColumnExt(comment="请求托盘位置时间",order=135)
    private Date request_pallet_position_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘已码放工件信息表ID",order=137)
    private String pallet_post_stack_part_id;

    @Column(nullable = true)
    @ColumnExt(comment="工件放置时间",order=140)
    private Date matching_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="码盘状态(-1未分拣，1无工件、2未识别、3分拣（码盘）失败、5分拣（码盘）成功、8人工分拣（码盘）成功、10 应急分拣完成、98自动强制结束、99手动强制结束)",order=150)
    private Integer status;

    @Column(nullable = true, length = 255)
    @ColumnExt(comment = "图形码内容", order = 160)
    private String graph_code_content;

    @Column(nullable = true, length = 255)
    @ColumnExt(comment = "明码内容", order = 170)
    private String plain_code_content;

    @Column(nullable = true, length = 255)
    @ColumnExt(comment = "是否上报工件信息(0未使用，1已使用)", order = 180)
    private String is_used;

    @Transient
    private String stationNameL1;//1级工位名称

    public String getStationNameL1() {
        return stationNameL1;
    }

    public Date getRequest_pallet_position_time() {
        return request_pallet_position_time;
    }

    public void setRequest_pallet_position_time(Date request_pallet_position_time) {
        this.request_pallet_position_time = request_pallet_position_time;
    }

    public String getPallet_post_stack_part_id() {
        return pallet_post_stack_part_id;
    }

    public void setPallet_post_stack_part_id(String pallet_post_stack_part_id) {
        this.pallet_post_stack_part_id = pallet_post_stack_part_id;
    }

    public void setStationNameL1(String stationNameL1) {
        this.stationNameL1 = stationNameL1;
    }

    public int getPreplan_sortable() {
        return preplan_sortable;
    }

    public void setPreplan_sortable(int preplan_sortable) {
        this.preplan_sortable = preplan_sortable;
    }
    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public Integer getTask_type() {
        return task_type;
    }

    public void setTask_type(Integer task_type) {
        this.task_type = task_type;
    }

    public String getStation_no3() {
        return station_no3;
    }

    public void setStation_no3(String station_no3) {
        this.station_no3 = station_no3;
    }

    public String getStation_no2() {
        return station_no2;
    }

    public void setStation_no2(String station_no2) {
        this.station_no2 = station_no2;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public Integer getLayer_number() {
        return layer_number;
    }

    public void setLayer_number(Integer layer_number) {
        this.layer_number = layer_number;
    }

    public Integer getSort_number() {
        return sort_number;
    }

    public void setSort_number(Integer sort_number) {
        this.sort_number = sort_number;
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

    public String getStructure_model() {
        return structure_model;
    }

    public void setStructure_model(String structure_model) {
        this.structure_model = structure_model;
    }

    public String getSource_pallet_no() {
        return source_pallet_no;
    }

    public void setSource_pallet_no(String source_pallet_no) {
        this.source_pallet_no = source_pallet_no;
    }

    public String getSource_pallet_position_no() {
        return source_pallet_position_no;
    }

    public void setSource_pallet_position_no(String source_pallet_position_no) {
        this.source_pallet_position_no = source_pallet_position_no;
    }

    public String getSource_ccs_pallet_no() {
        return source_ccs_pallet_no;
    }

    public void setSource_ccs_pallet_no(String source_ccs_pallet_no) {
        this.source_ccs_pallet_no = source_ccs_pallet_no;
    }

    public String getTarget_pallet_no() {
        return target_pallet_no;
    }

    public void setTarget_pallet_no(String target_pallet_no) {
        this.target_pallet_no = target_pallet_no;
    }

    public String getTarget_pallet_position_no() {
        return target_pallet_position_no;
    }

    public void setTarget_pallet_position_no(String target_pallet_position_no) {
        this.target_pallet_position_no = target_pallet_position_no;
    }

    public String getTarget_ccs_pallet_no() {
        return target_ccs_pallet_no;
    }

    public void setTarget_ccs_pallet_no(String target_ccs_pallet_no) {
        this.target_ccs_pallet_no = target_ccs_pallet_no;
    }

    public Date getMatching_time() {
        return matching_time;
    }

    public void setMatching_time(Date matching_time) {
        this.matching_time = matching_time;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getGraph_code_content() {
        return graph_code_content;
    }

    public void setGraph_code_content(String graph_code_content) {
        this.graph_code_content = graph_code_content;
    }

    public String getPlain_code_content() {
        return plain_code_content;
    }

    public void setPlain_code_content(String plain_code_content) {
        this.plain_code_content = plain_code_content;
    }

    public Integer getGrab_type() {
        return grab_type;
    }

    public void setGrab_type(Integer grab_type) {
        this.grab_type = grab_type;
    }

    public String getIs_used() {
        return is_used;
    }

    public void setIs_used(String is_used) {
        this.is_used = is_used;
    }
}
