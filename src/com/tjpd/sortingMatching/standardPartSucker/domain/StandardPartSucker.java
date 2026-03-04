package com.tjpd.sortingMatching.standardPartSucker.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "standard_part_sucker")
@Entity
@org.hibernate.annotations.Table(appliesTo="standard_part_sucker",comment="标准工件配置端拾器表")
public class StandardPartSucker extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="标准工件ID",order=1)
    private String standard_part_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工位号",order=10)
    private String station_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="主端拾器ID",order=20)
    private String sucker_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="子端拾器ID",order=30)
    private String sub_sucker_id;

    @Column(nullable = true)
    @ColumnExt(comment="子端拾器序号",order=40)
    private int sub_sucker_sort_number;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件左上角的抓取点位置x坐标",order=50)
    private double grab_x;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件左上角的抓取点位置y坐标",order=60)
    private double grab_y;

    @Column(nullable = true)
    @ColumnExt(comment="抓取工件端拾器旋转角度",order=70)
    private double grab_rotation_angle;

    @Column(nullable = true)
    @ColumnExt(comment="丝杠理论长度",order=80)
    private double screw_distance;

    @Column(nullable = true)
    @ColumnExt(comment="丝杠实际长度",order=90)
    private Double actual_screw_distance;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器上方超出距离",order=100)
    private double put_top;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器下方超出距离",order=110)
    private double put_bottom;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器左侧超出距离",order=120)
    private double put_left;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器右侧超出距离",order=130)
    private double put_right;

    @Column(nullable = true)
    @ColumnExt(comment="吸力挡位",order=140)
    private int magnetic_grade;

    public String getStandard_part_id() {
        return standard_part_id;
    }

    public void setStandard_part_id(String standard_part_id) {
        this.standard_part_id = standard_part_id;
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

    public String getSub_sucker_id() {
        return sub_sucker_id;
    }

    public void setSub_sucker_id(String sub_sucker_id) {
        this.sub_sucker_id = sub_sucker_id;
    }

    public int getSub_sucker_sort_number() {
        return sub_sucker_sort_number;
    }

    public void setSub_sucker_sort_number(int sub_sucker_sort_number) {
        this.sub_sucker_sort_number = sub_sucker_sort_number;
    }

    public double getGrab_x() {
        return grab_x;
    }

    public void setGrab_x(double grab_x) {
        this.grab_x = grab_x;
    }

    public double getGrab_y() {
        return grab_y;
    }

    public void setGrab_y(double grab_y) {
        this.grab_y = grab_y;
    }

    public double getGrab_rotation_angle() {
        return grab_rotation_angle;
    }

    public void setGrab_rotation_angle(double grab_rotation_angle) {
        this.grab_rotation_angle = grab_rotation_angle;
    }

    public double getScrew_distance() {
        return screw_distance;
    }

    public void setScrew_distance(double screw_distance) {
        this.screw_distance = screw_distance;
    }

    public double getActual_screw_distance() {
        return actual_screw_distance;
    }

    public void setActual_screw_distance(double actual_screw_distance) {
        this.actual_screw_distance = actual_screw_distance;
    }

    public double getPut_top() {
        return put_top;
    }

    public void setPut_top(double put_top) {
        this.put_top = put_top;
    }

    public double getPut_bottom() {
        return put_bottom;
    }

    public void setPut_bottom(double put_bottom) {
        this.put_bottom = put_bottom;
    }

    public double getPut_left() {
        return put_left;
    }

    public void setPut_left(double put_left) {
        this.put_left = put_left;
    }

    public double getPut_right() {
        return put_right;
    }

    public void setPut_right(double put_right) {
        this.put_right = put_right;
    }

    public int getMagnetic_grade() {
        return magnetic_grade;
    }

    public void setMagnetic_grade(int magnetic_grade) {
        this.magnetic_grade = magnetic_grade;
    }
}
