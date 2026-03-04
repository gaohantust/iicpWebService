package com.tjpd.platform.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import org.apache.commons.io.FileUtils;
import org.apache.log4j.Logger;

import java.io.*;


/**
 * @Description:TransferDirectoryUtil
 * @author: GH
 * @date: 2020年2月4日 上午11:27:38
 */
public class TransferDirectoryUtil {
    private static Logger logger = Logger.getLogger(TransferDirectoryUtil.class);
    private static String sourceMenu = "//192.168.31.108//shareFiles1";
    private static String targetMenu = "//192.168.31.108//shareFiles2"; //左侧
    private static String targetMenu2 = "//192.168.31.108//shareFiles3"; //右侧

    public static void main(String[] args) {
        //配置共享文件夹    https://blog.csdn.net/weixin_38095675/article/details/90381912
        String timeStampStr = "2020020108302011123";
        try {
            //TransferDirectoryUtil.run(timeStampStr, sourceMenu, targetMenu);
            File scanFile = new File(sourceMenu);
            if (scanFile != null) {
                File[] scanFiles = scanFile.listFiles();
                for (File file : scanFiles) {
                    if (!file.isDirectory()) {
                        try {
                            String[] fileNames = file.getName().split("_");
                            String fileName = fileNames[fileNames.length - 1];
                            String jsonString = FileUtils.readFileToString(file);
                            JSONObject jsonObject = JSON.parseObject(jsonString);
                            if (org.apache.commons.lang3.StringUtils.equals(fileName, "getPart.json")) {
                                getPart(timeStampStr, jsonObject);
                            }
                            //file.delete();
                        } catch (IOException e) {
                            // TODO Auto-generated catch block
                            e.printStackTrace();
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void getPart(String timeStampStr, JSONObject jsonObject) {
        String station = jsonObject.get("station") == null ? null : jsonObject.get("station").toString();
        String model = jsonObject.get("model") == null ? null : jsonObject.get("model").toString();
        String sort_no = jsonObject.get("sort_no") == null ? null : jsonObject.get("sort_no").toString();
        String is_needed_pallet = jsonObject.get("is_needed_pallet") == null ? null : jsonObject.get("is_needed_pallet").toString();
        int status = 0;
        String part_info = null;
        PalletPositionService palletManageService = BeanUtil.getBean(PalletPositionService.class);
        String suckers = null;
        String feature_points = null;
        String pallet = null;
        String returnStr = "{\"status\":" + status + ",\"message\": \"" + status + "\",\"data\": {\"steel\": {\"station\":" + station + ", \"model\": \"" + model + "\"  },\"part_info\": {" + part_info + "},\"suckers\":{" + suckers + "},\"feature_points\": [" + feature_points + "],\"pallet\": {" + pallet + "}}}";
        File file = new File(targetMenu + "//" + timeStampStr + "_returnPart.json");
        try {
            FileUtils.writeStringToFile(file, returnStr);
            //调用接口  http://{MCS系统IP}:{端口}/services/v1/initializePalletsStatus
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    /**
     * @param @param  timeStampStr 接口文件的{yyyyMMddHHmmssSSS}或者{工件型号}
     * @param @param  sourceMenu 源目录
     * @param @param  targetMenu 目标目录
     * @param @throws Exception
     * @Description: 文件转移主方法
     * @author GH
     * @date 2020-02-04 03:44:33
     */
    public static void run(String timeStampStr, String sourceMenu, String targetMenu) throws Exception {
        if (!(new File(sourceMenu)).exists()) {
            throw new Exception("源文件目录" + sourceMenu + "不存在，无法复制！");
        }
        if (!(new File(targetMenu)).exists()) {
            throw new Exception("目标文件目录" + targetMenu + "不存在，无法复制！");
        }
        copyDirectory(timeStampStr, sourceMenu, targetMenu);
    }

    private static void copyDirectory(String timeStampStr, String sourceMenu, String targetMenu) throws Exception {
        if (!new File(sourceMenu).canRead()) {
            throw new Exception("源文件夹" + sourceMenu + "不可读，无法复制！");
        } else {
            logger.warn("(开始)复制文件夹《" + sourceMenu + "》内所有文件<--");
            File[] files = new File(sourceMenu).listFiles();
            for (int i = 0; i < files.length; i++) {
                String fileName = files[i].getName();
                if (files[i].isFile()) {
                    if (fileName.indexOf(timeStampStr) != -1)
                        copyFile(new File(sourceMenu + File.separator + fileName), new File(targetMenu + File.separator + fileName));
                } else if (files[i].isDirectory()) {
                    new File(targetMenu + File.separator + fileName).mkdirs();
                    copyDirectory(timeStampStr, sourceMenu + File.separator + fileName, targetMenu + File.separator + fileName);
                }
            }
            logger.warn("(结束)复制文件夹《" + sourceMenu + "》内所有文件<--");
        }
    }

    public static void copyFile(File sourceFile, File targetFile) throws Exception {
        if (!sourceFile.canRead()) {
            throw new Exception("源文件" + sourceFile.getAbsolutePath() + "不可读，无法复制！");
        } else {
            logger.warn("(开始)复制文件<" + sourceFile.getName() + ">,从" + sourceFile.getAbsolutePath() + "到" + targetFile.getAbsolutePath());
            FileInputStream fis = null;
            BufferedInputStream bis = null;
            FileOutputStream fos = null;
            BufferedOutputStream bos = null;
            try {
                fis = new FileInputStream(sourceFile);
                bis = new BufferedInputStream(fis);
                fos = new FileOutputStream(targetFile);
                bos = new BufferedOutputStream(fos);
                int len = 0;
                while ((len = bis.read()) != -1) {
                    bos.write(len);
                }
                bos.flush();

            } catch (FileNotFoundException e) {
                e.printStackTrace();
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                try {
                    if (fis != null) {
                        fis.close();
                    }
                    if (bis != null) {
                        bis.close();
                    }
                    if (fos != null) {
                        fos.close();
                    }
                    if (bos != null) {
                        bos.close();
                    }
                    logger.warn("(结束)复制文件<" + sourceFile.getName() + ">,从" + sourceFile.getAbsolutePath() + "到" + targetFile.getAbsolutePath());
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

}
