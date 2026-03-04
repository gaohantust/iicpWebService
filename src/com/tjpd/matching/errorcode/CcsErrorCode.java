package com.tjpd.matching.errorcode;

import javax.persistence.criteria.CriteriaBuilder;

/**
 * @author zhangyong
 * @date 2023/10/24 13:13
 * 统一状态码响应类
 */
public class CcsErrorCode {
    /**
     * 4.2 LES向ATS发送标准工件图纸
     */
    //LES向ATS发送标准工件图纸成功
    public final static Integer LES_SEND_STANDARD_PART_TO_ATS_SUCCESS = 0;
    //LES向ATS发送标准工件图纸成功
    public final static Integer LES_SEND_STANDARD_PART_TO_ATS_FAILED = 14201;

    /**
     * 4.3 ATS向LES发送工件图纸解析结果
     */
    //ATS向LES发送工件图纸解析结果成功
    public final static Integer ATS_SEND_STANDARD_PART_TO_LES_SUCCESS = 0;
    //ATS向LES发送工件图纸解析结果失败
    public final static Integer ATS_SEND_STANDARD_PART_TO_LES_FAILED = 14301;

    /**
     * 4.4 LES向ATS发送合盘结构件信息
     */
    //LES向ATS发送合盘结构件信息成功
    public final static Integer LES_SEND_COMBINE_TO_ATS_SUCCESS = 0;
    //【LES向ATS发送合盘结构件信息】结构件型号(structure_model)存在执行中的任务
    public final static Integer LES_SEND_COMBINE_TO_ATS_STRUCTURE_MODEL_ISRUNNING = 41101;
    //【LES向ATS发送合盘结构件信息】图纸形式(casing_form)不能为空
    public final static Integer LES_SEND_COMBINE_TO_ATS_CASING_FORM_EMPTY = 41102;
    //【LES向ATS发送合盘结构件信息】图纸形式(casing_form)只能是1或2
    public final static Integer LES_SEND_COMBINE_TO_ATS_CASING_FORM_IS1OR2 = 41103;
    //【LES向ATS发送合盘结构件信息】总层数(total_layers)不能为空
    public final static Integer LES_SEND_COMBINE_TO_ATS_TOTAL_LAYERS_EMPTY = 41104;
    //【LES向ATS发送合盘结构件信息】总层数(total_layers)应为大于0的正整数
    public final static Integer LES_SEND_COMBINE_TO_ATS_TOTAL_LAYERS_ISNUM = 41105;
    //【LES向ATS发送合盘结构件信息】层号(layer_number)不能为空
    public final static Integer LES_SEND_COMBINE_TO_ATS_LAYER_NUMBER_EMPTY = 41106;
    //【LES向ATS发送合盘结构件信息】层号(layer_number)应为大于0的正整数
    public final static Integer LES_SEND_COMBINE_TO_ATS_LAYER_NUMBER_ISNUM = 41107;
    //【LES向ATS发送合盘结构件信息】层号(layer_number)应小于等于总层数(total_layers)
    public final static Integer LES_SEND_COMBINE_TO_ATS_LAYER_NUMBER_TOTAL_LAYERS = 41108;

    /**
     * 4.5 ATS向LES发送合盘结构件图纸解析结果
     */
    //ATS向LES发送合盘结构件图纸解析结果成功
    public final static Integer ATS_SEND_COMBINE_TO_LES_SUCCESS = 0;
    //ATS向LES发送合盘结构件图纸解析结果失败
    public final static Integer ATS_SEND_COMBINE_TO_LES_FAILED = 14501;

    /**
     * 4.6 LES向ATS发送配盘或合盘任务
     */
    //LES向ATS发送配盘或合盘任务成功
    public final static Integer LES_SEND_TASK_TO_ATS_SUCCESS = 0;
    //LES向ATS发送配盘或合盘任务失败
    public final static Integer LES_SEND_TASK_TO_ATS_FAILED = 14601;
    //【LES向ATS发送配盘或合盘任务】任务编号（task_no）不能为空"
    public final static Integer LES_SEND_TASK_TO_ATS_TASKNONULL = 4301;
    //【LES向ATS发送配盘或合盘任务】任务编号（task_no）已存在，但任务状态不“-1“：已下发（未开始）
    public final static Integer LES_SEND_TASK_TO_ATS_TASKNOEXIST_TASK_NOTDOWN = 4302;
    //【LES向ATS发送配盘或合盘任务】没找到结构件型号（structure_model）
    public final static Integer LES_SEND_TASK_TO_ATS_NOTFOUND_STRUMODEL = 4303;
    //【LES向ATS发送配盘或合盘任务】结构件型号（structure_model）所有层的套料图都未下发
    public final static Integer LES_SEND_TASK_TO_ATS_STRUMODEL_NOTDOWN = 4304;
    //【LES向ATS发送配盘或合盘任务】结构件型号（structure_model）的套料图下发不完整
    public final static Integer LES_SEND_TASK_TO_ATS_STRUMODEL_CASING_INCOMPLETE = 4305;
    //【LES向ATS发送配盘或合盘任务】结构件型号（structure_model）的套料图未解析成功
    public final static Integer LES_SEND_TASK_TO_ATS_STRUMODEL_CASING_UNSOLVED = 4306;
    //【LES向ATS发送配盘或合盘任务】目标托盘尺寸类型（pallet_size_type）不能为空
    public final static Integer LES_SEND_TASK_TO_ATS_TARGETPALLET_EMPTY = 4310;
    //【LES向ATS发送配盘或合盘任务】目标托盘尺寸类型（pallet_size_type）无效
    public final static Integer LES_SEND_TASK_TO_ATS_TARGETPALLET_SIZETYPE_INVALID = 4311;
    //LES向ATS发送配盘或合盘任务】二级工位编号（station_no2）和机器人或桁架工位编号（station_no3）不能都为空
    public final static Integer LES_SEND_TASK_TO_ATS_STA2ORSTA3_EMPTY = 4312;
    //【LES向ATS发送配盘或合盘任务】机器人或桁架工位编号（station_no3）不存在或未启用
    public final static Integer LES_SEND_TASK_TO_ATS_STA3_NOEXEIST_OR_DISABLED = 4313;
    //LES向ATS发送配盘或合盘任务】机器人或桁架工位编号（station_no3）与二级工位编号（station_no2）不匹配
    public final static Integer LES_SEND_TASK_TO_ATS_STA2_NOMATCH_STA3 = 4314;
    //【LES向ATS发送配盘或合盘任务】二级工位编号（station_no2）不存在或未启用
    public final static Integer LES_SEND_TASK_TO_ATS_STA2_NOEXEIST_OR_DISABLED = 4315;
    //【LES向ATS发送配盘或合盘任务】工位类型与任务类型不匹配
    public final static Integer LES_SEND_TASK_TO_ATS_STATIONTYPE_NOMATCH_TASKTYPE = 4316;
    //【LES向ATS发送配盘或合盘任务】中控托盘编号（ccs_pallet_no）正在被任务使用
    public final static Integer LES_SEND_TASK_TO_ATS_CCSPALLETNO_TASK_IN_USE = 4317;
    //【LES向ATS发送配盘或合盘任务】任务的工件型号列表（part_models）不能为空
    public final static Integer LES_SEND_TASK_TO_ATS_TASK_PARTMODEL_NULL = 4318;
    //【LES向ATS发送配盘或合盘任务】工件型号（part_model）不能为空
    public final static Integer LES_SEND_TASK_TO_ATS_PARTMODEL_NULL = 4319;
    //【LES向ATS发送配盘或合盘任务】工件型号数量（part_model_qty）不能小于等于0或空
    public final static Integer LES_SEND_TASK_TO_ATS_PARTMODEL_QTY_NULL_LOWERZERO = 4320;
    //【LES向ATS发送配盘或合盘任务】工件型号（part_model）的标准工件不存在
    public final static Integer LES_SEND_TASK_TO_ATS_PARTMODEL_STANDARDPART_NOEXIST = 4321;
    //【LES向ATS发送配盘或合盘任务】工件型号（part_model）的标准工件正在解析配置中
    public final static Integer LES_SEND_TASK_TO_ATS_PARTMODEL_STANDARDPART_ANALYSING = 4322;
    //【LES向ATS发送配盘或合盘任务】工件型号（part_model）的标准工件解析配置失败
    public final static Integer LES_SEND_TASK_TO_ATS_PARTMODEL_STANDARDPART_FAILED_ANALYS = 4323;
    //【LES向ATS发送配盘或合盘任务】任务中工件型号（part_model）数量大于结构件中该工件型号数量
    public final static Integer LES_SEND_TASK_TO_ATS_PARTMODEL_STANDARDPART_HIGHER = 4324;

    public final static Integer LES_SEND_TASK_TO_ATS_PARTMODEL_CASINGPART_NOEXIST = 4325;

    /**
     * 4.7 ATS向LES请求来料托盘清单
     */
    //ATS向LES请求来料托盘清单成功
    public final static Integer ATS_REQUEST_PALLET_LIST_TO_LES_SUCCESS = 0;
    //ATS向LES请求来料托盘清单失败
    public final static Integer ATS_REQUEST_PALLET_LIST_TO_LES_FAILED = 14701;

    /**
     * 4.8	LES向ATS发送来料托盘清单
     */
    //LES向ATS发送来料托盘清单成功
    public final static Integer LES_REQUEST_PALLET_LIST_TO_ATS_SUCCESS = 0;
    //LES向ATS发送来料托盘清单失败
    public final static Integer LES_REQUEST_PALLET_LIST_TO_ATS_FAILED = 14801;

    /**
     * 4.9	ATS向LES呼叫托盘
     */
    //ATS向LES呼叫托盘成功
    public final static Integer ATS_REQUEST_CALL_PALLET_TO_LES_SUCCESS = 0;
    //ATS向LES呼叫托盘失败
    public final static Integer ATS_REQUEST_CALL_PALLET_TO_LES_FAILED = 14901;

    /**
     * 4.10	LES向ATS发送托盘就绪
     */
    //LES向ATS发送托盘就绪成功
    public final static Integer LES_REQUEST_CALL_PALLET_READY_TO_ATS_SUCCESS = 0;
    //LES向ATS发送托盘就绪失败
    public final static Integer LES_REQUEST_CALL_PALLET_READY_TO_ATS_FAILED = 141001;

    /**
     * 4.11	ATS向LES申请拉走托盘
     */
    //ATS向LES申请拉走托盘成功
    public final static Integer ATS_REQUEST_PULL_PALLET_TO_LES_SUCCESS = 0;
    //ATS向LES申请拉走托盘失败
    public final static Integer ATS_REQUEST_PULL_PALLET_TO_LES_FAILED = 141101;

    /**
     * 4.12	LES向ATS发送托盘已拉走信号
     */
    //LES向ATS发送托盘已拉走信号成功
    public final static Integer LES_SEND_PULL_PALLET_TO_ATS_SUCCESS = 0;
    //LES向ATS发送托盘已拉走信号失败
    public final static Integer LES_SEND_PULL_PALLET_TO_ATS_FAILED = 141201;

    /**
     * 4.13	ATS向LES申请托盘转运
     */
    //ATS向LES申请托盘转运成功
    public final static Integer ATS_REQUEST_TRANSPORT_PALLET_TO_LES_SUCCESS = 0;
    //ATS向LES申请托盘转运失败
    public final static Integer ATS_REQUEST_TRANSPORT_PALLET_TO_LES_FAILED = 141301;

    /**
     * 4.14	ATS向LES申请取消托盘转运
     */
    //ATS向LES申请取消托盘转运成功
    public final static Integer ATS_REQUEST_UNTRANSPORT_PALLET_TO_LES_SUCCESS = 0;
    //ATS向LES申请取消托盘转运失败
    public final static Integer ATS_REQUEST_UNTRANSPORT_PALLET_TO_LES_FAILED = 141401;

    /**
     * 4.15	LES向ATS发送目标托盘从人工区拉回
     */
    //LES向ATS发送目标托盘从人工区拉回成功
    public final static Integer LES_SEND_PALLET_FROM_ARTIFICIAL_TO_ATS_SUCCESS = 0;

    //【LES向ATS发送目标托盘从人工区拉回】没有中控托盘编号的转运记录
    public final static Integer LES_SEND_PALLET_FROM_ARTIFICIAL_TO_ATS_NO_RECORDING = 41501;

    //【LES向ATS发送目标托盘从人工区拉回】托盘转运记录的状态不为[6人工工位转运中]，不能从人工区拉回
    public final static Integer LES_SEND_PALLET_FROM_ARTIFICIAL_TO_ATS_ERROR_STATUS = 41502;
    //【LES向ATS发送目标托盘从人工区拉回】没有中控托盘编号的生产任务，不能从人工区拉回
    public final static Integer LES_SEND_PALLET_FROM_ARTIFICIAL_TO_ATS_NO_TASK = 41503;
    //LES向ATS发送目标托盘从人工区拉回失败
    public final static Integer LES_SEND_PALLET_FROM_ARTIFICIAL_TO_ATS_EXCEPTION = 141501;

    /**
     * 4.16	ATS向LES上报异常信息
     */
    //ATS向LES上报异常信息发送成功
    public final static Integer ATS_REQUEST_EXCEPTION_TO_LES_SUCCESS = 0;
    //ATS向LES上报异常信息发送失败
    public final static Integer ATS_REQUEST_EXCEPTION_TO_LES_FAILED = 141601;

}
