package com.tjpd.sortingMatching.sortingResults.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "sorting_results")
@Entity
@org.hibernate.annotations.Table(appliesTo="sorting_results",comment="分拣结果基础表")
public class SortingResults extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务组编号",order=1)
    private String task_group_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=10)
    private String task_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图型号",order=20)
    private String casing_model;

    public String getTask_group_no() {
        return task_group_no;
    }

    public void setTask_group_no(String task_group_no) {
        this.task_group_no = task_group_no;
    }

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
}
