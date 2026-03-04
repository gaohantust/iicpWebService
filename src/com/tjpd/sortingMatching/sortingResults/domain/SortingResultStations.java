package com.tjpd.sortingMatching.sortingResults.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "sorting_result_stations")
@Entity
@org.hibernate.annotations.Table(appliesTo="sorting_result_stations",comment="分拣结果工位记录表")
public class SortingResultStations extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="分拣结果基础ID",order=1)
    private String sorting_results_id;

    //一级工位
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="分拣工位",order=10)
    private String station_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="停靠位",order=20)
    private String station_no2;

    @Column(nullable = true)
    @ColumnExt(comment="开始时间",order=30)
    private Date start_time;

    @Column(nullable = true)
    @ColumnExt(comment="结束时间",order=40)
    private Date end_time;

    // @Column(nullable = true)
    // @ColumnExt(comment="工件总数量",order=50)
    // private int qty;
    //
    // @Column(nullable = true)
    // @ColumnExt(comment="无需抓取数量",order=60)
    // private int noneed_grab_qty;
    //
    // @Column(nullable = true)
    // @ColumnExt(comment="需抓取数量",order=70)
    // private int need_grab_qty;

    public String getSorting_results_id() {
        return sorting_results_id;
    }

    public void setSorting_results_id(String sorting_results_id) {
        this.sorting_results_id = sorting_results_id;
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

    // public int getQty() {
    //     return qty;
    // }
    //
    // public void setQty(int qty) {
    //     this.qty = qty;
    // }
    //
    // public int getNoneed_grab_qty() {
    //     return noneed_grab_qty;
    // }
    //
    // public void setNoneed_grab_qty(int noneed_grab_qty) {
    //     this.noneed_grab_qty = noneed_grab_qty;
    // }
    //
    // public int getNeed_grab_qty() {
    //     return need_grab_qty;
    // }
    //
    // public void setNeed_grab_qty(int need_grab_qty) {
    //     this.need_grab_qty = need_grab_qty;
    // }
}
