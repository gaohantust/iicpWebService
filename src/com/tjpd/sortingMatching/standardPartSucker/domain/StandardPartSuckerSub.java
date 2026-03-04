package com.tjpd.sortingMatching.standardPartSucker.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "standard_part_sucker_sub")
@Entity
@org.hibernate.annotations.Table(appliesTo="standard_part_sucker_sub",comment="标准工件配置端拾器子表")
public class StandardPartSuckerSub extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="标准工件配置端拾器表ID",order=1)
    private String standard_part_sucker_id;

    @Column(nullable = true)
    @ColumnExt(comment="子端拾器序号",order=10)
    private int sub_sucker_sort_number;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="吸盘片ID",order=20)
    private String slice_id;

    @Column(nullable = true)
    @ColumnExt(comment="吸盘片顺序号",order=30)
    private int slice_sort_number;

    @Column(nullable = true)
    @ColumnExt(comment="抓取工件吸盘旋转角度",order=40)
    private double grab_rotation_angle;

/*    @Column(nullable = true,length = 500)
    @ColumnExt(comment="通电吸柱顺序号",order=50)
    private String cylinder_sort_numbers;*/

    @Column(nullable = true)
    @ColumnExt(comment="吸柱通电数据3",order=60)
    private long electrified3;

    @Column(nullable = true)
    @ColumnExt(comment="吸柱通电数据2",order=70)
    private long electrified2;

    @Column(nullable = true)
    @ColumnExt(comment="吸柱通电数据1",order=80)
    private long electrified1;

    @Column(nullable = true)
    @ColumnExt(comment="吸柱通电数据0",order=90)
    private long electrified0;

    public String getStandard_part_sucker_id() {
        return standard_part_sucker_id;
    }

    public void setStandard_part_sucker_id(String standard_part_sucker_id) {
        this.standard_part_sucker_id = standard_part_sucker_id;
    }

    public int getSub_sucker_sort_number() {
        return sub_sucker_sort_number;
    }

    public void setSub_sucker_sort_number(int sub_sucker_sort_number) {
        this.sub_sucker_sort_number = sub_sucker_sort_number;
    }

    public String getSlice_id() {
        return slice_id;
    }

    public void setSlice_id(String slice_id) {
        this.slice_id = slice_id;
    }

    public int getSlice_sort_number() {
        return slice_sort_number;
    }

    public void setSlice_sort_number(int slice_sort_number) {
        this.slice_sort_number = slice_sort_number;
    }

    public double getGrab_rotation_angle() {
        return grab_rotation_angle;
    }

    public void setGrab_rotation_angle(double grab_rotation_angle) {
        this.grab_rotation_angle = grab_rotation_angle;
    }

   /* public String getCylinder_sort_numbers() {
        return cylinder_sort_numbers;
    }

    public void setCylinder_sort_numbers(String cylinder_sort_numbers) {
        this.cylinder_sort_numbers = cylinder_sort_numbers;
    }*/

    public long getElectrified3() {
        return electrified3;
    }

    public void setElectrified3(long electrified3) {
        this.electrified3 = electrified3;
    }

    public long getElectrified2() {
        return electrified2;
    }

    public void setElectrified2(long electrified2) {
        this.electrified2 = electrified2;
    }

    public long getElectrified1() {
        return electrified1;
    }

    public void setElectrified1(long electrified1) {
        this.electrified1 = electrified1;
    }

    public long getElectrified0() {
        return electrified0;
    }

    public void setElectrified0(long electrified0) {
        this.electrified0 = electrified0;
    }
}
