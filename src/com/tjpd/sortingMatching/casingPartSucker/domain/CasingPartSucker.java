package com.tjpd.sortingMatching.casingPartSucker.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "casing_part_sucker")
@Entity
@org.hibernate.annotations.Table(appliesTo="casing_part_sucker",comment="套料图工件配置端拾器表")
public class CasingPartSucker extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图工件ID 对应套料图工件表id",order=1)
    private String casing_part_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工位号 分拣工位一级工位号",order=10)
    private String station_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="主端拾器ID 端拾器表id",order=20)
    private String sucker_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="子端拾器ID 端拾器表id 对于9：双桁架联抬类型会有两条主表记录",order=30)
    private String sub_sucker_id;

    @Column(nullable = true)
    @ColumnExt(comment="子端拾器序号 第一个为1，第二个为2。",order=40)
    private int sub_sucker_sort_number;

    @Column(nullable = true,length = 20)
    @ColumnExt(comment="联抓编号 钢板上联抓编号非空且相同的工件一起分拣 格式为[联抓工件数量]+“_”+[联抓顺序号]。联抓工件数量不足2位前补0。联抓顺序号从9999开始递减。",order=44)
    private String joint_grab_no;

    @Column(nullable = true,length = 254)
    @ColumnExt(comment="吸柱通电情况HEX格式表示值 具体数据格式见《分拣子系统数据接口（与视觉系统）》“吸柱通电情况HEX格式表示值数据格式说明”章节，该字段最大254个字符，可支持最多1016个吸柱通电情况，新项目使用该字段取代吸柱通电数据0-3共4个字段",order=45)
    private String cylinder_hex_values;

    @Column(nullable = true)
    @ColumnExt(comment="基于钢板左上角的抓取点位置x坐标 每个端拾器只提供一个抓取点坐标。单位mm。 ",order=50)
    private double grab_x_steel;

    @Column(nullable = true)
    @ColumnExt(comment="基于钢板左上角的抓取点位置y坐标 每个端拾器只提供一个抓取点坐标。单位mm",order=60)
    private double grab_y_steel;

    @Column(nullable = true)
    @ColumnExt(comment="抓取工件端拾器旋转角度",order=70)
    private double grab_rotation_angle;

    @Column(nullable = true)
    @ColumnExt(comment="丝杠理论长度 两个吸盘片中心间距 mm",order=80)
    private double screw_distance;

    @Column(nullable = true)
    @ColumnExt(comment="丝杠实际长度 在给视觉返回接口时临时计算，表中不存储该值",order=90)
    private double actual_screw_distance;

    @Column(nullable = true)
    @ColumnExt(comment="放置点坐标X 该坐标是基于工件左上角的坐标，放置前需要根据托盘做偏移",order=100)
    private double put_x;

    @Column(nullable = true)
    @ColumnExt(comment="放置点坐标Y 该坐标是基于工件左上角的坐标，放置前需要根据托盘做偏移",order=110)
    private double put_y;

    @Column(nullable = true)
    @ColumnExt(comment="放置工件端拾器旋转角度",order=120)
    private double put_rotation_angle;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器上方超出距离 往实际托盘放置工件时,端拾器上方超出工件外接矩形的距离。单位mm",order=130)
    private double put_top;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器下方超出距离 单位mm",order=140)
    private double put_bottom;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器左侧超出距离 单位mm",order=150)
    private double put_left;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器右侧超出距离 单位mm",order=160)
    private double put_right;

    @Column(nullable = true)
    @ColumnExt(comment="吸力挡位 根据吸力挡位配置表数据，计算该工件的吸力挡位。",order=170)
    private int magnetic_grade;

    public String getCasing_part_id() {
        return casing_part_id;
    }

    public void setCasing_part_id(String casing_part_id) {
        this.casing_part_id = casing_part_id;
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

    public double getGrab_x_steel() {
        return grab_x_steel;
    }

    public void setGrab_x_steel(double grab_x_steel) {
        this.grab_x_steel = grab_x_steel;
    }

    public double getGrab_y_steel() {
        return grab_y_steel;
    }

    public void setGrab_y_steel(double grab_y_steel) {
        this.grab_y_steel = grab_y_steel;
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

    public double getPut_x() {
        return put_x;
    }

    public void setPut_x(double put_x) {
        this.put_x = put_x;
    }

    public double getPut_y() {
        return put_y;
    }

    public void setPut_y(double put_y) {
        this.put_y = put_y;
    }

    public double getPut_rotation_angle() {
        return put_rotation_angle;
    }

    public void setPut_rotation_angle(double put_rotation_angle) {
        this.put_rotation_angle = put_rotation_angle;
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

    public String getJoint_grab_no() {
        return joint_grab_no;
    }

    public void setJoint_grab_no(String joint_grab_no) {
        this.joint_grab_no = joint_grab_no;
    }

    public String getCylinder_hex_values() {
        return cylinder_hex_values;
    }

    public void setCylinder_hex_values(String cylinder_hex_values) {
        this.cylinder_hex_values = cylinder_hex_values;
    }
}
