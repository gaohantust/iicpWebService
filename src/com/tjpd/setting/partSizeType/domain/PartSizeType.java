package com.tjpd.setting.partSizeType.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.Transient;

@Table(name = "part_size_types")
@Entity
@org.hibernate.annotations.Table(appliesTo="part_size_types",comment="工件尺寸类型配置表")
public class PartSizeType extends BusinessEntity {

    @Column(name = "size_type_no",nullable = true)
    @ColumnExt(comment="尺寸类型编号",order=1)
    private Integer sizeTypeNo;

    @Column(name = "size_type_name",nullable = true,length = 20)
    @ColumnExt(comment="尺寸类型名称",order=10)
    private String sizeTypeName;

    @Column(name = "sort_number",nullable = true)
    @ColumnExt(comment="顺序号",order=20)
    private Integer sortNumber;

    @Column(name = "min_length",nullable = true)
    @ColumnExt(comment="最小长度(单位mm)",order=30)
    private Double minLength;

    @Column(name = "max_length",nullable = true)
    @ColumnExt(comment="最大长度(单位mm)",order=40)
    private Double maxLength;

    @Column(name = "min_width",nullable = true)
    @ColumnExt(comment="最小宽度(单位mm)",order=50)
    private Double minWidth;

    @Column(name = "max_width",nullable = true)
    @ColumnExt(comment="最大宽度(单位mm)",order=60)
    private Double maxWidth;

    @Column(name = "min_weight",nullable = true)
    @ColumnExt(comment="最小重量(单位kg)",order=70)
    private Double minWeight;

    @Column(name = "max_weight",nullable = true)
    @ColumnExt(comment="最大重量(单位kg)",order=80)
    private Double maxWeight;

    @Column(name = "min_thickness",nullable = true)
    @ColumnExt(comment="最小厚度(单位mm)",order=70)
    private Double minThickness;

    @Column(name = "max_thickness",nullable = true)
    @ColumnExt(comment="最大厚度(单位mm)",order=80)
    private Double maxThickness;

 /*   @Column(name = "process_route",nullable = true,length = 200)
    @ColumnExt(comment="工艺路线",order=85)
    private String processRoute;

    public String getProcessRoute() {
        return processRoute;
    }

    public void setProcessRoute(String processRoute) {
        this.processRoute = processRoute;
    }*/

    @Column(name = "status",nullable = true)
    @ColumnExt(comment="状态(0未启用，1已启用，默认值为1)",order=90)
    private Integer status;

    @Column(name = "feature_num",nullable = true)
    @ColumnExt(comment="配置特征点数量(0表示不需配置。一般配置2个)",order=100)
    private Integer featureNum;
    @Column(name = "code_qty",nullable = true)
    @ColumnExt(comment="配置打码位置数量",order=110)
    private Integer code_qty;
    @Column(name = "coding_form",nullable = true)
    @ColumnExt(comment="打码显示方式1：二维码（默认值） 2：明码 3：二维码和明码上下排版 4：明码和二维码上下排版 5：二维码和明码左右排版 6：明码和二维码左右排版 11：二维码和明码上下排版，明码可选",order=101)
    private Integer coding_form;

/*    @Column(name = "screw_min_length",nullable = true)
    @ColumnExt(comment="建议丝杠最小拉伸长度(单位mm)",order=110)
    private Double screwMinLength;

    @Column(name = "screw_max_length",nullable = true)
    @ColumnExt(comment="建议丝杠最大拉伸长度(单位mm)",order=120)
    private Double screwMaxLength;*/

    @Column(name = "code_length",nullable = true)
    @ColumnExt(comment="图形码长度大(单位mm)",order=130)
    private Integer codeLength;

    @Column(name = "code_width",nullable = true)
    @ColumnExt(comment="图形码宽度大(单位mm)",order=140)
    private Integer codeWidth;

    @Column(name = "forecast_sorting_time",nullable = true)
    @ColumnExt(comment="预估分拣时间(单位ms)",order=150)
    private Integer forecastSortingTime;

    @Column(name = "code_length_middle",nullable = true)
    @ColumnExt(comment="图形码长度中(单位mm)",order=160)
    private Integer codeLengthMiddle;

    @Column(name = "code_width_middle",nullable = true)
    @ColumnExt(comment="图形码宽度中(单位mm)",order=170)
    private Integer codeWidthMiddle;

    @Column(name = "code_length_small",nullable = true)
    @ColumnExt(comment="图形码长度小(单位mm)",order=180)
    private Integer codeLengthSmall;

    @Column(name = "code_width_small",nullable = true)
    @ColumnExt(comment="图形码宽度小(单位mm)",order=190)
    private Integer codeWidthSmall;


    @Column(name = "plain_length",nullable = true)
    @ColumnExt(comment="明码长度大(单位mm)",order=200)
    private Integer plainLength;

    @Column(name = "plain_width",nullable = true)
    @ColumnExt(comment="明码宽度大(单位mm)",order=210)
    private Integer plainWidth;

    @Column(name = "plain_length_middle",nullable = true)
    @ColumnExt(comment="明码长度中(单位mm)",order=220)
    private Integer plainLengthMiddle;

    @Column(name = "plain_width_middle",nullable = true)
    @ColumnExt(comment="明码宽度中(单位mm)",order=230)
    private Integer plainWidthMiddle;

    @Column(name = "plain_length_small",nullable = true)
    @ColumnExt(comment="明码长度小(单位mm)",order=240)
    private Integer plainLengthSmall;

    @Column(name = "plain_width_small",nullable = true)
    @ColumnExt(comment="明码宽度小(单位mm)",order=250)
    private Integer plainWidthSmall;


    //是否需要自动分拣该尺寸类型工件 已匹配了分拣端拾器的需要自动分拣
    @Transient
    private boolean needAutoSorting;
    //是否在分拣工位双抓该类型工件
    @Transient
    private boolean doubleGrabAtSorting;
    //是否在码盘工位双抓该类型工件
    @Transient
    private boolean doubleGrabAtStack;

    public Integer getCoding_form() {
        return coding_form;
    }

    public void setCoding_form(Integer coding_form) {
        this.coding_form = coding_form;
    }

    public Integer getSizeTypeNo() {
        return sizeTypeNo;
    }

    public void setSizeTypeNo(Integer sizeTypeNo) {
        this.sizeTypeNo = sizeTypeNo;
    }

    public String getSizeTypeName() {
        return sizeTypeName;
    }

    public void setSizeTypeName(String sizeTypeName) {
        this.sizeTypeName = sizeTypeName;
    }

    public Integer getSortNumber() {
        return sortNumber;
    }

    public void setSortNumber(Integer sortNumber) {
        this.sortNumber = sortNumber;
    }

    public Double getMinLength() {
        return minLength;
    }

    public void setMinLength(Double minLength) {
        this.minLength = minLength;
    }

    public Double getMaxLength() {
        return maxLength;
    }

    public void setMaxLength(Double maxLength) {
        this.maxLength = maxLength;
    }

    public Double getMinWidth() {
        return minWidth;
    }

    public void setMinWidth(Double minWidth) {
        this.minWidth = minWidth;
    }

    public Double getMaxWidth() {
        return maxWidth;
    }

    public void setMaxWidth(Double maxWidth) {
        this.maxWidth = maxWidth;
    }

    public Double getMinWeight() {
        return minWeight;
    }

    public void setMinWeight(Double minWeight) {
        this.minWeight = minWeight;
    }

    public Double getMaxWeight() {
        return maxWeight;
    }

    public void setMaxWeight(Double maxWeight) {
        this.maxWeight = maxWeight;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getFeatureNum() {
        return featureNum;
    }

    public void setFeatureNum(Integer featureNum) {
        this.featureNum = featureNum;
    }

    public Double getMinThickness() {
        return minThickness;
    }

    public void setMinThickness(Double minThickness) {
        this.minThickness = minThickness;
    }

    public Double getMaxThickness() {
        return maxThickness;
    }

    public void setMaxThickness(Double maxThickness) {
        this.maxThickness = maxThickness;
    }

    /*    public Double getScrewMinLength() {
        return screwMinLength;
    }

    public void setScrewMinLength(Double screwMinLength) {
        this.screwMinLength = screwMinLength;
    }

    public Double getScrewMaxLength() {
        return screwMaxLength;
    }

    public void setScrewMaxLength(Double screwMaxLength) {
        this.screwMaxLength = screwMaxLength;
    }*/

    public Integer getCodeLength() {
        return codeLength;
    }

    public void setCodeLength(Integer codeLength) {
        this.codeLength = codeLength;
    }

    public Integer getCodeWidth() {
        return codeWidth;
    }

    public void setCodeWidth(Integer codeWidth) {
        this.codeWidth = codeWidth;
    }

    public Integer getForecastSortingTime() {
        return forecastSortingTime;
    }

    public void setForecastSortingTime(Integer forecastSortingTime) {
        this.forecastSortingTime = forecastSortingTime;
    }

    public boolean isNeedAutoSorting() {
        return needAutoSorting;
    }

    public void setNeedAutoSorting(boolean needAutoSorting) {
        this.needAutoSorting = needAutoSorting;
    }

    public boolean isDoubleGrabAtSorting() {
        return doubleGrabAtSorting;
    }

    public void setDoubleGrabAtSorting(boolean doubleGrabAtSorting) {
        this.doubleGrabAtSorting = doubleGrabAtSorting;
    }

    public boolean isDoubleGrabAtStack() {
        return doubleGrabAtStack;
    }

    public void setDoubleGrabAtStack(boolean doubleGrabAtStack) {
        this.doubleGrabAtStack = doubleGrabAtStack;
    }

    public Integer getCodeLengthMiddle() {
        return codeLengthMiddle;
    }

    public void setCodeLengthMiddle(Integer codeLengthMiddle) {
        this.codeLengthMiddle = codeLengthMiddle;
    }

    public Integer getCodeWidthMiddle() {
        return codeWidthMiddle;
    }

    public void setCodeWidthMiddle(Integer codeWidthMiddle) {
        this.codeWidthMiddle = codeWidthMiddle;
    }

    public Integer getCodeLengthSmall() {
        return codeLengthSmall;
    }

    public void setCodeLengthSmall(Integer codeLengthSmall) {
        this.codeLengthSmall = codeLengthSmall;
    }

    public Integer getCodeWidthSmall() {
        return codeWidthSmall;
    }

    public void setCodeWidthSmall(Integer codeWidthSmall) {
        this.codeWidthSmall = codeWidthSmall;
    }

    public Integer getPlainLength() {
        return plainLength;
    }

    public void setPlainLength(Integer plainLength) {
        this.plainLength = plainLength;
    }

    public Integer getPlainWidth() {
        return plainWidth;
    }

    public void setPlainWidth(Integer plainWidth) {
        this.plainWidth = plainWidth;
    }

    public Integer getPlainLengthMiddle() {
        return plainLengthMiddle;
    }

    public void setPlainLengthMiddle(Integer plainLengthMiddle) {
        this.plainLengthMiddle = plainLengthMiddle;
    }

    public Integer getPlainWidthMiddle() {
        return plainWidthMiddle;
    }

    public void setPlainWidthMiddle(Integer plainWidthMiddle) {
        this.plainWidthMiddle = plainWidthMiddle;
    }

    public Integer getPlainLengthSmall() {
        return plainLengthSmall;
    }

    public void setPlainLengthSmall(Integer plainLengthSmall) {
        this.plainLengthSmall = plainLengthSmall;
    }

    public Integer getPlainWidthSmall() {
        return plainWidthSmall;
    }

    public void setPlainWidthSmall(Integer plainWidthSmall) {
        this.plainWidthSmall = plainWidthSmall;
    }

    public Integer getCode_qty() {
        return code_qty;
    }

    public void setCode_qty(Integer code_qty) {
        this.code_qty = code_qty;
    }
}
