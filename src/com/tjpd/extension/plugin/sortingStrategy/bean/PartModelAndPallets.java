package com.tjpd.extension.plugin.sortingStrategy.bean;

import java.util.*;
import java.util.stream.Collectors;

public class PartModelAndPallets implements Comparable<PartModelAndPallets>, Cloneable{

    String partModel; //工件型号
    List<String> palletNos; //托盘编号列表

    public String getPartModel() {
        return partModel;
    }

    public void setPartModel(String partModel) {
        this.partModel = partModel;
    }

    public List<String> getPalletNos() {
        return palletNos;
    }

    public void setPalletNos(List<String> palletNos) {
        this.palletNos = palletNos;
    }

    public PartModelAndPallets() {
    }

    public PartModelAndPallets(String partModel, List<String> palletNos) {
        this.partModel = partModel;
        this.palletNos = palletNos;
    }

    @Override
    public int compareTo(PartModelAndPallets other) {
        if (this.equals(other)){
            return 0;
        }
        int result = 0;
        int size1 = this.palletNos.size();
        //this.palletNos. 按照字符内容自然排序
        Collections.sort(this.palletNos);
        int size2 = other.palletNos.size();
        //other.palletNos. 按照字符内容自然排序
        Collections.sort(other.palletNos);
        if (size1 == size2) {
            result= Objects.compare(this.partModel, other.partModel, String::compareTo);
            if (result != 0) {
                return result;
            }
            for (int i = 0; i < size1; i++) {
                result = Objects.compare(this.palletNos.get(i), other.palletNos.get(i), String::compareTo);
                if (result != 0) {
                    return result;
                }
            }
        }
        // 使用Objects.compare处理可能的null值
        //按照size倒序排 数量多的排前面
        result = Integer.compare(size2, size1);
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        PartModelAndPallets other = (PartModelAndPallets) obj;
        return Objects.equals(partModel, other.partModel) &&
                Objects.equals(toUnorderedSet(palletNos), toUnorderedSet(other.palletNos));
    }

    @Override
    public int hashCode() {
        return Objects.hash(partModel, toUnorderedSet(palletNos));
    }

    private static Set<String> toUnorderedSet(List<String> list) {
        return list.stream().collect(Collectors.toSet());
    }

    @Override
    public String toString() {
        return "PartModelAndPallets{" +
                "partModel='" + partModel + '\'' +
                ", palletNos=" + palletNos +
                '}';
    }

    public static void main(String[] args) {


        PartModelAndPallets partModelAndPallets4 = new PartModelAndPallets();
        partModelAndPallets4.setPartModel("A");
        ArrayList<String> arrayList = new ArrayList<>();
        arrayList.add("123");
        arrayList.add("456");
        partModelAndPallets4.setPalletNos(arrayList);

        PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
        partModelAndPallets.setPartModel("B");
        ArrayList<String> arrayList2 = new ArrayList<>();
        arrayList2.add("123");
        arrayList2.add("456");
        partModelAndPallets.setPalletNos(arrayList2);


        TreeSet<PartModelAndPallets> treeSet = new TreeSet<>();
        treeSet.add(partModelAndPallets4);
        treeSet.add(partModelAndPallets);

        TreeSet<PartModelAndPallets> treeSet2 = new TreeSet<>();
        TreeSet<PartModelAndPallets> treeSet3 = new TreeSet<>();


        for (PartModelAndPallets partModelAndPallets1 : treeSet) {
            if (partModelAndPallets1.getPartModel().equals("B")) {
                // 创建一个新实例，而不是直接修改现有实例
                PartModelAndPallets partModelAndPallets3 = new PartModelAndPallets();
                partModelAndPallets3.setPartModel(partModelAndPallets1.getPartModel());
                ArrayList<String> list = new ArrayList<>(partModelAndPallets1.getPalletNos());
                list.add("789");
                partModelAndPallets3.setPalletNos(list);
                treeSet2.add(partModelAndPallets3);
                treeSet3.add(partModelAndPallets1);
            }
        }


        treeSet.addAll(treeSet2);
        treeSet.removeAll(treeSet3);

        System.out.println(treeSet);

    }
}
