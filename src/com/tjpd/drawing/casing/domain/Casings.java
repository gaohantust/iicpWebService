package com.tjpd.drawing.casing.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "casings")
@Entity
@org.hibernate.annotations.Table(appliesTo="casings",comment="套料图表")
public class Casings extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图型号",order=1)
    private String casing_model;

    @Column(nullable = true)
    @ColumnExt(comment="下发时间",order=10)
    private Date issue_time;

    @Column(nullable = true)
    @ColumnExt(comment="开始解析时间,时间格式为yyyy-MM-dd HH:mm:ss",order=20)
    private Date start_time;

    @Column(nullable = true)
    @ColumnExt(comment="结束解析时间,时间格式为yyyy-MM-dd HH:mm:ss",order=30)
    private Date end_time;

    @Column(nullable = true)
    @ColumnExt(comment="工件总数量",order=40)
    private int qty;

    @Column(nullable = true,length = 50)
    @ColumnExt(comment="钢板材质",order=50)
    private String steel_material;

    @Column(nullable = true)
    @ColumnExt(comment="钢板长度",order=60)
    private double steel_length;

    @Column(nullable = true)
    @ColumnExt(comment="钢板宽度",order=70)
    private double steel_width;

    @Column(nullable = true)
    @ColumnExt(comment="钢板厚度",order=80)
    private double steel_thickness;

    @Column(nullable = true)
    @ColumnExt(comment="钢板重量",order=81)
    private double steel_weight;

    @Column(nullable = true,length = 10)
    @ColumnExt(comment="钢板利用率",order=90)
    private String steel_utilization;

    @Column(nullable = true)
    @ColumnExt(comment="解析时长",order=100)
    private long duration;

    @Column(nullable = true)
    @ColumnExt(comment="打码处理方式 " +
            "0：不处理打码 " +
            "1：在套料图中解析打码位置（暂不实现） " +
            "2：在工件图中解析打码位置 " +
            "3：为钢板工件配置打码位置 " +
            "4：为标准工件配置打码位置",order=110)
    private int coding_mode;

    @Column(nullable = true)
    @ColumnExt(comment="钢板顺时针旋转角度 取值0°或180°，未提供则为默认值-1",order=120)
    private int steel_degrees;

    @Column(nullable = true)
    @ColumnExt(comment="钢板是否水平翻转 true：是 false：否，默认值",order=130)
    private boolean steel_flipH;

    @Column(nullable = true)
    @ColumnExt(comment="钢板是否垂直翻转 true：是 false：否，默认值",order=140)
    private boolean steel_flipV;

    @Column(nullable = true)
    @ColumnExt(comment="解析状态 " +
            "-1待解析， " +
            "0解析中， " +
            "1解析失败， " +
            "2解析成功 " +
            "3部分解析成功",order=150)
    private int status;


    @Column(nullable = true)
    @ColumnExt(comment="解析状态 " +
            "-1待解析， " +
            "0解析中， " +
            "1解析失败， " +
            "2解析成功 " +
            "3部分解析成功",order=150)
    private int parse_status;

    @Column(nullable = true)
    @ColumnExt(comment="特征点配置状态 " +
            "-1 无需配置， " +
            "0配置中， " +
            "1配置失败， " +
            "2配置成功 " +
            "3部分配置成功",order = 160)
    private int feature_status;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器配置状态 " +
            "-1 无需配置， " +
            "0配置中， " +
            "1配置失败， " +
            "2配置成功 " +
            "3部分配置成功",order=170)
    private int sucker_status;

    @Column(nullable = true)
    @ColumnExt(comment="打码位置配置状态 " +
            "-1 无需配置， " +
            "0配置中， " +
            "1配置失败， " +
            "2配置成功 " +
            "3部分配置成功",order=180)
    private int coding_status;

    @Column(nullable = true)
    @ColumnExt(comment="是否自动分拣工件 " +
            "1：自动分拣，默认值 " +
            "0：手动分拣 " +
            "直切钢板自动分拣，坡口切割钢板手动分拣",order=190)
    private int auto_sorting;


    @Column(nullable = true,length = 4000)
    @ColumnExt(comment="其它属性 " +
            "套料图名称 casing_name " +
            "钢板物料编码 material_id " +
            "钢板物料名称 material_name " +
            "钢板物料类型编号 material_type_id " +
            "切割耗时（机动时间） cut_time 单位秒。由上位系统提供或从图纸中获取机动时间 " +
            "套料图号 casing_no ",order=200)
    private String others;


    public int getParse_status() {
        return parse_status;
    }

    public void setParse_status(int parse_status) {
        this.parse_status = parse_status;
    }

    @ColumnExt(comment="图纸来源 source int 1上位系统接口导入，2人工导入",order=210)
    private int source;
    public int getSource() {
        return source;
    }

    public void setSource(int source) {
        this.source = source;
    }

    public String getCasing_model() {
        return casing_model;
    }

    public void setCasing_model(String casing_model) {
        this.casing_model = casing_model;
    }

    public Date getIssue_time() {
        return issue_time;
    }

    public void setIssue_time(Date issue_time) {
        this.issue_time = issue_time;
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

    public int getQty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = qty;
    }

    public String getSteel_material() {
        return steel_material;
    }

    public void setSteel_material(String steel_material) {
        this.steel_material = steel_material;
    }

    public double getSteel_length() {
        return steel_length;
    }

    public void setSteel_length(double steel_length) {
        this.steel_length = steel_length;
    }

    public double getSteel_width() {
        return steel_width;
    }

    public void setSteel_width(double steel_width) {
        this.steel_width = steel_width;
    }

    public double getSteel_thickness() {
        return steel_thickness;
    }

    public void setSteel_thickness(double steel_thickness) {
        this.steel_thickness = steel_thickness;
    }

    public double getSteel_weight() {
        return steel_weight;
    }

    public void setSteel_weight(double steel_weight) {
        this.steel_weight = steel_weight;
    }

    public String getSteel_utilization() {
        return steel_utilization;
    }

    public void setSteel_utilization(String steel_utilization) {
        this.steel_utilization = steel_utilization;
    }

    public long getDuration() {
        return duration;
    }

    public void setDuration(long duration) {
        this.duration = duration;
    }

    public int getCoding_mode() {
        return coding_mode;
    }

    public void setCoding_mode(int coding_mode) {
        this.coding_mode = coding_mode;
    }

    public int getSteel_degrees() {
        return steel_degrees;
    }

    public void setSteel_degrees(int steel_degrees) {
        this.steel_degrees = steel_degrees;
    }

    public boolean isSteel_flipH() {
        return steel_flipH;
    }

    public void setSteel_flipH(boolean steel_flipH) {
        this.steel_flipH = steel_flipH;
    }

    public boolean isSteel_flipV() {
        return steel_flipV;
    }

    public void setSteel_flipV(boolean steel_flipV) {
        this.steel_flipV = steel_flipV;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public int getFeature_status() {
        return feature_status;
    }

    public void setFeature_status(int feature_status) {
        this.feature_status = feature_status;
    }

    public int getSucker_status() {
        return sucker_status;
    }

    public void setSucker_status(int sucker_status) {
        this.sucker_status = sucker_status;
    }

    public int getCoding_status() {
        return coding_status;
    }

    public void setCoding_status(int coding_status) {
        this.coding_status = coding_status;
    }

    public int getAuto_sorting() {
        return auto_sorting;
    }

    public void setAuto_sorting(int auto_sorting) {
        this.auto_sorting = auto_sorting;
    }

    public String getOthers() {
        return others;
    }

    public void setOthers(String others) {
        this.others = others;
    }
}
