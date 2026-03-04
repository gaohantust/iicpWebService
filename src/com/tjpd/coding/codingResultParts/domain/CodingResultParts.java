package com.tjpd.coding.codingResultParts.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "coding_result_parts")
@Entity
@org.hibernate.annotations.Table(appliesTo="coding_result_parts",comment="打码结果工件表")
public class CodingResultParts extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="打码结果基础表ID",order=1)
    private String coding_result_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工位编号(一级工位)",order=10)
    private String station_no;

    @Column(nullable = true,length = 41)
    @ColumnExt(comment="停靠位(二级工位编号)",order=10)
    private String station_no2;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="机器人/桁架",order=20)
    private String station_no3;

    @Column(nullable = true)
    @ColumnExt(comment="开始时间",order=30)
    private Date start_time;

    @Column(nullable = true)
    @ColumnExt(comment="结束时间",order=40)
    private Date end_time;

    @Column(nullable = true)
    @ColumnExt(comment="工件序号",order=50)
    private Integer sort_number;
    @Column(nullable = true)
    @ColumnExt(comment="打码顺序号",order=51)
    private Integer code_sort_number;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件SN",order=60)
    private String part_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件型号",order=70)
    private String part_model;

    @Column(nullable = true)
    @ColumnExt(comment="基于钢板托盘原点的打码中心点X坐标",order=71)
    private Double code_x_steel;

    @Column(nullable = true)
    @ColumnExt(comment="基于钢板托盘原点的打码中心点Y坐标",order=77)
    private Double code_y_steel;

    @Column(nullable = true)
    @ColumnExt(comment="打码结果",order=80)
    private Integer coding_result;

    @Column(nullable = true,length = 200)
    @ColumnExt(comment="图形码内容",order=90)
    private String graph_code_content;


    @Column(nullable = true,length = 200)
    @ColumnExt(comment="明码内容",order=100)
    private String plain_code_content;


    @Column(nullable = true,length = 40)
    @ColumnExt(comment="操作员账号",order=110)
    private String operator;


    @Column(nullable = true,length = 255)
    @ColumnExt(comment="失败原因",order=120)
    private String failed_message;

    public Integer getCode_sort_number() {
        return code_sort_number;
    }

    public void setCode_sort_number(Integer code_sort_number) {
        this.code_sort_number = code_sort_number;
    }

    public Double getCode_x_steel() {
        return code_x_steel;
    }

    public void setCode_x_steel(Double code_x_steel) {
        this.code_x_steel = code_x_steel;
    }

    public Double getCode_y_steel() {
        return code_y_steel;
    }

    public void setCode_y_steel(Double code_y_steel) {
        this.code_y_steel = code_y_steel;
    }

    public String getCoding_result_id() {
        return coding_result_id;
    }

    public void setCoding_result_id(String coding_result_id) {
        this.coding_result_id = coding_result_id;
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

    public Integer getSort_number() {
        return sort_number;
    }

    public void setSort_number(Integer sort_number) {
        this.sort_number = sort_number;
    }

    public String getPart_no() {
        return part_no;
    }

    public void setPart_no(String part_no) {
        this.part_no = part_no;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public Integer getCoding_result() {
        return coding_result;
    }

    public void setCoding_result(Integer coding_result) {
        this.coding_result = coding_result;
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

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getFailed_message() {
        return failed_message;
    }

    public void setFailed_message(String failed_message) {
        this.failed_message = failed_message;
    }
}