package com.tjpd.sortingMatching.vision.startSorting;

import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;

import java.util.List;

public class TaskAndParts {
    /**
     * 生产任务编号 String taskNo
     * 套料图型号 String casingModel
     * 工件实体列表 List<PartsOfStation3>
     */
    private String taskNo;
    private String casingModel;
    private List<PartsOfStation3> partsOfStation3List;

    public String getTaskNo() {
        return taskNo;
    }

    public void setTaskNo(String taskNo) {
        this.taskNo = taskNo;
    }

    public String getCasingModel() {
        return casingModel;
    }

    public void setCasingModel(String casingModel) {
        this.casingModel = casingModel;
    }

    public List<PartsOfStation3> getPartsOfStation3List() {
        return partsOfStation3List;
    }

    public void setPartsOfStation3List(List<PartsOfStation3> partsOfStation3List) {
        this.partsOfStation3List = partsOfStation3List;
    }
}
