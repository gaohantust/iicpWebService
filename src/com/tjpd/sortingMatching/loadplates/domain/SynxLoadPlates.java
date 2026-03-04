package com.tjpd.sortingMatching.loadplates.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "synx_load_plates")
@Entity
@org.hibernate.annotations.Table(appliesTo="synx_load_plates",comment="上料工位钢板上料记录表")
public class SynxLoadPlates  extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=1)
    private String task_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图型号",order=10)
    private String casing_model;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="二级工位编号",order=20)
    private String station_no;

    @Column(nullable = true)
    @ColumnExt(comment="上料时间",order=30)
    private Date start_time;

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public String getCasing_model() {
        return casing_model;
    }

    public void setCasing_model(String casing_model) {
        this.casing_model = casing_model;
    }

    public String getStation_no() {
        return station_no;
    }

    public void setStation_no(String station_no) {
        this.station_no = station_no;
    }

    public Date getStart_time() {
        return start_time;
    }

    public void setStart_time(Date start_time) {
        this.start_time = start_time;
    }
}
