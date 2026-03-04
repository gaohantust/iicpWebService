package com.tjpd.extension.plugin.sortingStrategy.bean;

import java.util.LinkedList;
import java.util.List;

public class PartsOfStation3 implements Cloneable{
    private String stationNo3; //三级工位编号
    private List<Part> parts = new LinkedList<>(); //工件列表

    public String getSortingStationNo3() {
        return stationNo3;
    }

    public void setSortingStationNo3(String sortingStationNo3) {
        this.stationNo3 = sortingStationNo3;
    }

    public List<Part> getParts() {
        return parts;
    }

    public void setParts(List<Part> parts) {
        this.parts = parts;
    }

    @Override
    public PartsOfStation3 clone() {
        try {
            // TODO: copy mutable state here, so the clone can't change the internals of the original
            return (PartsOfStation3) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
