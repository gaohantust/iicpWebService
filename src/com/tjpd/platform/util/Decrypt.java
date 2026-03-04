package com.tjpd.platform.util;

import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.DESKeySpec;

/**
 * DES解密
 *
 * @author 张亚亮
 */
public class Decrypt {
    /**
     * DES算法密钥
     */
    //安全密钥
    private static final byte[] DES_KEY = {100, -021, 011, 114, -024, 024, 051, 051};

    /**
     * 数据解密，算法（DES）
     *
     * @param cryptData 加密数据
     * @return 解密后的数据
     */
    public static String decryptBasedDes(String cryptData) {
        String decryptedData = null;
        try {
            // DES算法要求有一个可信任的随机数源  
            SecureRandom sr = new SecureRandom();
            DESKeySpec deskey = new DESKeySpec(DES_KEY);
            // 创建一个密匙工厂，然后用它把DESKeySpec转换成一个SecretKey对象  
            SecretKeyFactory keyFactory = SecretKeyFactory.getInstance("DES");
            SecretKey key = keyFactory.generateSecret(deskey);
            // 解密对象  
            Cipher cipher = Cipher.getInstance("DES");
            cipher.init(Cipher.DECRYPT_MODE, key, sr);
            // 把字符串解码为字节数组，并解密
            decryptedData = new String(cipher.doFinal(new sun.misc.BASE64Decoder().decodeBuffer(cryptData)));
        } catch (Exception e) {
//            log.error("解密错误，错误信息：", e);  
            throw new RuntimeException("解密错误，错误信息：", e);
        }
        return decryptedData.replaceAll("[\\s*\t\n\r]", "");
    }

    public static void main(String[] args) {

        String aa = Decrypt.decryptBasedDes(Decrypt.decryptBasedDes("p4cIMsJpzrzTwPphKOjk2vQpBzlSPpMLu7dGtg+IwpwJ39ApziFLvgSMrDeoEoKbdQb9n/BTVHPIQ8QSnWyuug=="));
        String aa2 = Decrypt.decryptBasedDes(Decrypt.decryptBasedDes("p4cIMsJpzrzTwPphKOjk2jS2Sxg398sjjTeFf5tSHUBgYq94t8F7U6mH+pZIpNgC"));
    }


}
