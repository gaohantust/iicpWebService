package com.tjpd.sortingMatching.palletToBeChanged.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "pallet_to_be_changed")
@Entity
@org.hibernate.annotations.Table(appliesTo="pallet_to_be_changed",comment="托盘待更换表")
public class PalletToBeChanged extends BusinessEntity {

    public PalletToBeChanged(){
        this.destination = 0;
    }

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="拉走托盘位置ID",order=1)
    private String take_away_pallet_position_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="拉走托盘类型ID",order=10)
    private String take_away_pallet_type_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="拉走托盘基础信息表ID",order=20)
    private String take_away_pallet_basic_id;

    //0:系统判断换盘，1：人工点击按钮换盘
    @Column(nullable = true)
    @ColumnExt(comment="触发换盘时机",order=25)
    private Integer trigger_opportunity;

    public Integer getTrigger_opportunity() {
        return trigger_opportunity;
    }

    public void setTrigger_opportunity(Integer trigger_opportunity) {
        this.trigger_opportunity = trigger_opportunity;
    }

    //    @Column(nullable = true)
//    @ColumnExt(comment="拉走托盘目的地(1：立库，2：半筐缓存区)",order=30)
//    private Integer take_away_pallet_destination;

    @Column(nullable = true)
    @ColumnExt(comment="拉走托盘目的地(0：默认，1：倒垛拉到立库)",order=30)
    private Integer destination;

    public Integer getDestination() {
        return destination;
    }

    public void setDestination(Integer destination) {
        this.destination = destination;
    }

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="拉回托盘位置ID",order=40)
    private String back_pallet_position_id;

    @Column(nullable = true)
    @ColumnExt(comment="拉回中控托盘编号",order=41)
    private String back_ccs_pallet_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="拉回托盘类型ID",order=50)
    private String back_pallet_type_id;

    @Column(nullable = true)
    @ColumnExt(comment="是否虚拟托盘(0否，1是。)",order=60)
    private int is_virtual;

    public String getTake_away_pallet_position_id() {
        return take_away_pallet_position_id;
    }

    public void setTake_away_pallet_position_id(String take_away_pallet_position_id) {
        this.take_away_pallet_position_id = take_away_pallet_position_id;
    }

    public String getTake_away_pallet_type_id() {
        return take_away_pallet_type_id;
    }

    public void setTake_away_pallet_type_id(String take_away_pallet_type_id) {
        this.take_away_pallet_type_id = take_away_pallet_type_id;
    }

    public String getTake_away_pallet_basic_id() {
        return take_away_pallet_basic_id;
    }

    public void setTake_away_pallet_basic_id(String take_away_pallet_basic_id) {
        this.take_away_pallet_basic_id = take_away_pallet_basic_id;
    }

//    public Integer getTake_away_pallet_destination() {
//        return take_away_pallet_destination;
//    }
//
//    public void setTake_away_pallet_destination(Integer take_away_pallet_destination) {
//        this.take_away_pallet_destination = take_away_pallet_destination;
//    }

    public String getBack_pallet_position_id() {
        return back_pallet_position_id;
    }

    public void setBack_pallet_position_id(String back_pallet_position_id) {
        this.back_pallet_position_id = back_pallet_position_id;
    }

    public String getBack_pallet_type_id() {
        return back_pallet_type_id;
    }

    public void setBack_pallet_type_id(String back_pallet_type_id) {
        this.back_pallet_type_id = back_pallet_type_id;
    }

    public String getBack_ccs_pallet_no() {
        return back_ccs_pallet_no;
    }

    public void setBack_ccs_pallet_no(String back_ccs_pallet_no) {
        this.back_ccs_pallet_no = back_ccs_pallet_no;
    }

    public int getIs_virtual() {
        return is_virtual;
    }

    public void setIs_virtual(int is_virtual) {
        this.is_virtual = is_virtual;
    }
}
