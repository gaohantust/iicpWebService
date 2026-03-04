package com.tjpd.setting.station.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "station_running_status")
@Entity
@org.hibernate.annotations.Table(appliesTo = "station_running_status", comment = "工位运行状态表")
public class StationRunStatus  extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工位编号",order=1)
    private String station_no;


    @Column(nullable = true,length = 40)
    @ColumnExt(comment="上级工位ID",order=10)
    private String parent_id;

    /*
    * 1：需接收安全标志，2：已接收安全标志，0：清除
    * */
    @Column(nullable = true)
    @ColumnExt(comment="安全标志状态",order=20)
    private int safety_mark_status;

    /*
    * 工位运行状态 停靠位 1处理中 0空闲
    * */
    @Column(nullable = true)
    @ColumnExt(comment="工位运行状态停靠位 1处理中 0空闲 ",order=21)
    private Integer running_status;

    public Integer getRunning_status() {
        return running_status;
    }

    public void setRunning_status(Integer running_status) {
        this.running_status = running_status;
    }

    public String getStation_no() {
        return station_no;
    }

    public void setStation_no(String station_no) {
        this.station_no = station_no;
    }

    public String getParent_id() {
        return parent_id;
    }

    public void setParent_id(String parent_id) {
        this.parent_id = parent_id;
    }

    public int getSafety_mark_status() {
        return safety_mark_status;
    }

    public void setSafety_mark_status(int safety_mark_status) {
        this.safety_mark_status = safety_mark_status;
    }
}
