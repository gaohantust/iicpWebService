package com.tjpd.sortingMatching.ccs.plc.stopOrRecover;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.S7Connector;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.S7Serializer;

public interface StopOrRecover {

    /**
     * 从PLC接收停线或恢复信号(徐工消防)
     * stop_or_recover 1停线或2恢复、scope范围（1整线；2：机器人小件输送线；3：桁架中大件输送线；）
     * @param status
     * @param stop_or_recover 1停线或2恢复
     * @param scope  范围（1整线；2：机器人小件输送线；3：桁架中大件输送线；）
     * @param interface_en_name

     */
    void process(int status, int stop_or_recover, int scope, String interface_en_name);
}
