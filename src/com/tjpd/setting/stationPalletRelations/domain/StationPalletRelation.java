package com.tjpd.setting.stationPalletRelations.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "station_pallet_relations")
@Entity
@org.hibernate.annotations.Table(appliesTo="station_pallet_relations",comment="工位托盘关系表")
public class StationPalletRelation extends BusinessEntity {

    @Column(name = "station_id",nullable = true,length = 40)
    @ColumnExt(comment="三级工位ID",order=1)
    private String stationId;

    @Column(name = "pallet_position_id",nullable = true, length = 40)
    @ColumnExt(comment="托盘位置ID",order=10)
    private String palletPositionId;
    @Column(name = "parent_pallet_position_id",nullable = true, length = 40)
    @ColumnExt(comment="父托盘位置ID 如果为父托盘则为本身托盘位置ID",order=15)
    private String parentPalletPositionId;

    public String getParentPalletPositionId() {
        return parentPalletPositionId;
    }
    public void setParentPalletPositionId(String parentPalletPositionId) {
        this.parentPalletPositionId = parentPalletPositionId;
    }

    @Column(name = "sort_number",nullable = true)
    @ColumnExt(comment="顺序号",order=20)
    private int sortNumber;

    //0已禁用，1已启用 同托盘位置配置表中的“托盘状态”
    @Column(name = "pallet_state",nullable = true)
    @ColumnExt(comment="托盘位置状态",order=30)
    private int palletState;

    @Column(name = "is_sub_pallet",nullable = true)
    @ColumnExt(comment="是否子托盘 0否 1是",order=40)
    private Integer is_sub_pallet;

    @Column(name = "is_standby_station",nullable = true)
    @ColumnExt(comment="是否备用工位 0否 1是 配盘合盘使用",order=50)
    private Integer is_standby_station;

    public Integer getIs_sub_pallet() {
        return is_sub_pallet;
    }

    public void setIs_sub_pallet(int is_sub_pallet) {
        this.is_sub_pallet = is_sub_pallet;
    }

    public Integer getIs_standby_station() {
        return is_standby_station;
    }

    public void setIs_standby_station(int is_standby_station) {
        this.is_standby_station = is_standby_station;
    }

    public String getStationId() {
        return stationId;
    }

    public void setStationId(String stationId) {
        this.stationId = stationId;
    }

    public String getPalletPositionId() {
        return palletPositionId;
    }

    public void setPalletPositionId(String palletPositionId) {
        this.palletPositionId = palletPositionId;
    }

    public int getSortNumber() {
        return sortNumber;
    }

    public void setSortNumber(int sortNumber) {
        this.sortNumber = sortNumber;
    }

    public int getPalletState() {
        return palletState;
    }

    public void setPalletState(int palletState) {
        this.palletState = palletState;
    }

    public void setIs_sub_pallet(Integer is_sub_pallet) {
        this.is_sub_pallet = is_sub_pallet;
    }

    public void setIs_standby_station(Integer is_standby_station) {
        this.is_standby_station = is_standby_station;
    }
}
