package com.tjpd.matching.ccs.schedue;

import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;

import java.util.List;

public class Station3TaskExeStatusBean {

    Station station3; //三级工位实体
    Tasks task; //生产任务实体
    List<TaskTargetPallets> taskTargetPalletsList; //生产任务目标托盘实体列表
    List<TaskSourcePallets> taskSourcePalletsList; //生产任务来料托盘实体列表
    String station3NoRelatedToTruss; // 桁架对应的三级工位编号

    public Station getStation3() {
        return station3;
    }

    public void setStation3(Station station3) {
        this.station3 = station3;
    }

    public Tasks getTask() {
        return task;
    }

    public void setTask(Tasks task) {
        this.task = task;
    }

    public List<TaskTargetPallets> getTaskTargetPalletsList() {
        return taskTargetPalletsList;
    }

    public void setTaskTargetPalletsList(List<TaskTargetPallets> taskTargetPalletsList) {
        this.taskTargetPalletsList = taskTargetPalletsList;
    }

    public List<TaskSourcePallets> getTaskSourcePalletsList() {
        return taskSourcePalletsList;
    }

    public void setTaskSourcePalletsList(List<TaskSourcePallets> taskSourcePalletsList) {
        this.taskSourcePalletsList = taskSourcePalletsList;
    }

    public String getStation3NoRelatedToTruss() {
        return station3NoRelatedToTruss;
    }

    public void setStation3NoRelatedToTruss(String station3NoRelatedToTruss) {
        this.station3NoRelatedToTruss = station3NoRelatedToTruss;
    }
}
