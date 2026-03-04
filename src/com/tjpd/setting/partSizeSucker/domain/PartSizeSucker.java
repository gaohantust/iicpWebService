package com.tjpd.setting.partSizeSucker.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;


@Table(name = "part_size_sucker")
@Entity
@org.hibernate.annotations.Table(appliesTo="part_size_sucker",comment="工件尺寸类型与端拾器关系表")
public class PartSizeSucker extends BusinessEntity {
    @Column(nullable = true)
    @ColumnExt(comment="工件尺寸类型编号",order=1)
    private int size_type_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工位号",order=10)
    private String station_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="端拾器ID",order=30)
    private String sucker_id;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器类型",order=40)
    private Integer sucker_type;

    @Column(nullable = true)
    @ColumnExt(comment="是否允许吸柱超出工件",order=41)
    private Integer allow_exceed;

    @Column(nullable = true)
    @ColumnExt(comment="最少需匹配吸柱数",order=50)
    private Integer min_cylinder_num;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器最小吸力系数",order=60)
    private double min_suction_factor;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器最大吸力系数",order=70)
    private double max_suction_factor;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器最大负载",order=71)
    private double sucker_max_load;

    @Column(nullable = true)
    @ColumnExt(comment="抓取码放类型",order=72)
    private Integer grab_put_type;

    @Column(nullable = true)
    @ColumnExt(comment="联抓型号类型",order=73)
    private Integer joint_grab_model_type;

    @Column(nullable = true)
    @ColumnExt(comment="联抓窗口长度",order=74)
    private Integer joint_grab_view_length;

    @Column(nullable = true)
    @ColumnExt(comment="联抓窗口宽度",order=75)
    private Integer joint_grab_view_width;

    @Column(nullable = true)
    @ColumnExt(comment="联抓工件朝向",order=76)
    private Integer joint_grab_orientation;


    //0：不分拣，1：分拣不码盘（流件盘），2：分拣码放正常盘，3：分拣码放混码盘（暂不实现）
    @Column(nullable = true)
    @ColumnExt(comment="打码失败分拣码盘要求",order=79)
    private Integer coding_failed_demand;

    @Column(nullable = true)
    @ColumnExt(comment="状态",order=80)
    private Integer status;

    public int getSize_type_no() {
        return size_type_no;
    }

    public void setSize_type_no(int size_type_no) {
        this.size_type_no = size_type_no;
    }

    public String getStation_no() {
        return station_no;
    }

    public void setStation_no(String station_no) {
        this.station_no = station_no;
    }

    public String getSucker_id() {
        return sucker_id;
    }

    public void setSucker_id(String sucker_id) {
        this.sucker_id = sucker_id;
    }

    public Integer getSucker_type() {
        return sucker_type;
    }

    public void setSucker_type(Integer sucker_type) {
        this.sucker_type = sucker_type;
    }

    public Integer getMin_cylinder_num() {
        return min_cylinder_num;
    }

    public void setMin_cylinder_num(Integer min_cylinder_num) {
        this.min_cylinder_num = min_cylinder_num;
    }

    public double getMin_suction_factor() {
        return min_suction_factor;
    }

    public void setMin_suction_factor(double min_suction_factor) {
        this.min_suction_factor = min_suction_factor;
    }

    public double getMax_suction_factor() {
        return max_suction_factor;
    }

    public void setMax_suction_factor(double max_suction_factor) {
        this.max_suction_factor = max_suction_factor;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getCoding_failed_demand() {
        return coding_failed_demand;
    }

    public void setCoding_failed_demand(Integer coding_failed_demand) {
        this.coding_failed_demand = coding_failed_demand;
    }
    public Integer isAllow_exceed() {
        return allow_exceed;
    }

    public void setAllow_exceed(Integer allow_exceed) {
        this.allow_exceed = allow_exceed;
    }

    public Integer getAllow_exceed() {
        return allow_exceed;
    }

    public double getSucker_max_load() {
        return sucker_max_load;
    }

    public void setSucker_max_load(double sucker_max_load) {
        this.sucker_max_load = sucker_max_load;
    }

    public Integer getGrab_put_type() {
        return grab_put_type;
    }

    public void setGrab_put_type(Integer grab_put_type) {
        this.grab_put_type = grab_put_type;
    }

    public Integer getJoint_grab_model_type() {
        return joint_grab_model_type;
    }

    public void setJoint_grab_model_type(Integer joint_grab_model_type) {
        this.joint_grab_model_type = joint_grab_model_type;
    }

    public Integer getJoint_grab_view_length() {
        return joint_grab_view_length;
    }

    public void setJoint_grab_view_length(Integer joint_grab_view_length) {
        this.joint_grab_view_length = joint_grab_view_length;
    }

    public Integer getJoint_grab_view_width() {
        return joint_grab_view_width;
    }

    public void setJoint_grab_view_width(Integer joint_grab_view_width) {
        this.joint_grab_view_width = joint_grab_view_width;
    }

    public Integer getJoint_grab_orientation() {
        return joint_grab_orientation;
    }

    public void setJoint_grab_orientation(Integer joint_grab_orientation) {
        this.joint_grab_orientation = joint_grab_orientation;
    }
}
