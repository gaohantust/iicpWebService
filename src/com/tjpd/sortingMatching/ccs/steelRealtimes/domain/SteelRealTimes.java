package com.tjpd.sortingMatching.ccs.steelRealtimes.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "steel_realtimes")
@Entity
@org.hibernate.annotations.Table(appliesTo="steel_realtimes",comment="钢板信息实时表")
public class SteelRealTimes extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=1)
    private String task_no;

    @Column(nullable = true)
    @ColumnExt(comment="规整时间，第一个分拣工位时间",order=10)
    private Date begin_time;


    @Column(nullable = true)
    @ColumnExt(comment="状态  1已分拣  0未分拣",order=20)
    private int status;

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public Date getBegin_time() {
        return begin_time;
    }

    public void setBegin_time(Date begin_time) {
        this.begin_time = begin_time;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }
}
