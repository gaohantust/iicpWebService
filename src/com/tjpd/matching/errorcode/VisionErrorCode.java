package com.tjpd.matching.errorcode;

/**
 * @author zhangyong
 * @date 2023/10/24 13:13
 * 统一状态码响应类
 */
public class VisionErrorCode {
    /**
     * 3.3 发送识别托盘工件码放位置信息
     */
    //发送识别托盘工件码放位置信息成功
    public final static Integer ATS_SEND_IDENTIFY_PALLET_TO_VISION_SUCCESS = 0;
    //发送识别托盘工件码放位置信息失败
    public final static Integer ATS_SEND_IDENTIFY_PALLET_TO_VISION_FAILED = 23301;
    /**
     * 3.4 发送可抓取工件详细信息
     */
    //发送可抓取工件详细信息成功
    public final static Integer ATS_SEND_GRABABLE_PARTDETAILS_TO_VISION_SUCCESS = 0;
    //发送可抓取工件详细信息失败
    public final static Integer ATS_SEND_GRABABLE_PARTDETAILS_TO_VISION_FAILED = 23401;
    /**
     * 3.5 保存工件配盘/合盘结果
     */
    //保存工件配盘/合盘结果成功
    public final static Integer VISION_SEND_MATCHING_RESULT_TO_ATS_SUCCESS = 0;
    //保存工件配盘/合盘结果失败
    public final static Integer VISION_SEND_MATCHING_RESULT_TO_ATS_FAILED = 23501;
    /**
     * 3.6	接收异常信息
     */
    //接收异常信息成功
    public final static Integer VISION_RECEIVE_MATCHING_RESULT_TO_ATS_SUCCESS = 0;
    //接收异常信息失败
    public final static Integer VISION_RECEIVE_MATCHING_RESULT_TO_ATS_FAILED = 23601;
    /**
     * 3.7	发送强制结束配盘合盘信号
     */
    //发送强制结束配盘合盘信号成功
    public final static Integer ATS_SEND_END_SIGNAL_TO_VISION_SUCCESS = 0;
    //发送强制结束配盘合盘信号失败
    public final static Integer ATS_SEND_END_SIGNAL_TO_VISION_FAILED = 23701;
    /**
     * 3.8	接收安全标志
     */
    //接收安全标志成功
    public final static Integer VISION_RECEIVE_SAFETY_SIGNAL_TO_ATS_SUCCESS = 0;
    //接收安全标志失败
    public final static Integer VISION_RECEIVE_SAFETY_SIGNAL_TO_ATS_FAILED = 23801;
}
