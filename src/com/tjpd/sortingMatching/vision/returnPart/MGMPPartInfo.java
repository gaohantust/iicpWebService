package com.tjpd.sortingMatching.vision.returnPart;

import com.alibaba.fastjson.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 多次抓取多次码放工件信息Bean
 * @创建人 hexj
 * @创建时间 2025/7/11
 * @描述
 */
public class MGMPPartInfo {
    public Integer status;//0 成功，1失败
    public Integer sort_number;//工件序号
    public String part_model;//工件型号
    public String joint_grab_no;//联抓编号
    public Integer wait_next;//是否等待抓取下一个工件0：不等待，立即码放当前工件（默认值） 1：等待抓取下一个工件 当分拣工位抓取码放类型为“多工件多次抓取多次码放”启用该功能
    public Map part_info;//工件基本信息
    public LinkedHashMap<String,Object> suckers;//端拾器信息
    public LinkedHashMap<String,Object> pallet;//托盘码放信息

    public Integer getStatus() {
        return status;
    }

    public Integer getWait_next() {
        return wait_next;
    }

    public void setWait_next(Integer wait_next) {
        this.wait_next = wait_next;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getSort_number() {
        return sort_number;
    }

    public void setSort_number(Integer sort_number) {
        this.sort_number = sort_number;
    }

    public String getJoint_grab_no() {
        return joint_grab_no;
    }

    public void setJoint_grab_no(String joint_grab_no) {
        this.joint_grab_no = joint_grab_no;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public Map getPart_info() {
        return part_info;
    }

    public void setPart_info(Map part_info) {
        this.part_info = part_info;
    }

    public LinkedHashMap<String, Object> getSuckers() {
        return suckers;
    }

    public void setSuckers(LinkedHashMap<String, Object> suckers) {
        this.suckers = suckers;
    }

    public LinkedHashMap<String, Object> getPallet() {
        return pallet;
    }

    public void setPallet(LinkedHashMap<String, Object> pallet) {
        this.pallet = pallet;
    }
}
