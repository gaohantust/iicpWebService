angular.module('app')
    .controller('partCodingDiskStatisticsCtrl',['$scope', 'commonService', '$timeout','$compile','$stateParams', function ($scope, commonService,$timeout,$compile,$stateParams) {
        $scope.viewType = 0;//默认值   默认为”时“
        $scope.stations={}
        $scope.stationTree = {};
        $scope.pages={
            rows:[]
        }
        $scope.showSuccessRate1 = true;
        $scope.showSuccessRate2 = true;
        $scope.changeSuccessRate1 = function(){
            $scope.showSuccessRate1 =!$scope.showSuccessRate1 ;
            console.log($scope.showSuccessRate1)
            $timeout(function () {
                //是否第一次创建表格
                if (is_first_flag) {
                    console.log("加载了getOptions")
                    $('#partCodingDiskStatistics table.datatable').datatable($scope.getOptions());
                    is_first_flag = false;
                    console.log("加载了getOptions完成++++++++++++++")
                } else {
                    $('#partCodingDiskStatistics table.datatable').datatable('load');
                }
                //是否显示滚动条
                /*if ($scope.pages.length !== 0) {
                    console.log("不显示")
                    $('.datatable>.scroll-wrapper').css('display', 'none');
                }*/
                //编译按钮,否则删除按钮失效
                $compile($('#partCodingDiskStatistics .controllbtn'))($scope);
            }, 500, true);

        }
        $scope.changeSuccessRate2 = function(){
            $scope.showSuccessRate2 =!$scope.showSuccessRate2 ;
            console.log($scope.showSuccessRate2)
            $timeout(function () {
                //是否第一次创建表格
                if (is_first_flag) {
                    console.log("加载了getOptions")
                    $('#partCodingDiskStatistics table.datatable').datatable($scope.getOptions());
                    is_first_flag = false;
                    console.log("加载了getOptions完成++++++++++++++")
                } else {
                    $('#partCodingDiskStatistics table.datatable').datatable('load');
                }
                //是否显示滚动条
                /*if ($scope.pages.length !== 0) {
                    console.log("不显示")
                    $('.datatable>.scroll-wrapper').css('display', 'none');
                }*/
                //编译按钮,否则删除按钮失效
                $compile($('#partCodingDiskStatistics .controllbtn'))($scope);
            }, 500, true);

        }
        $scope.typeName = "时";
        if ($stateParams.b_date) {
            $scope.b_date = $stateParams.b_date;//开始检测时间 起
        }
        if ($stateParams.b_time) {
            $scope.b_time = $stateParams.b_time;//开始检测时间 起
        }
        if ($stateParams.e_date) {
            $scope.e_date = $stateParams.e_date;//开始检测时间 止
        }
        if ($stateParams.e_time) {
            $scope.e_time = $stateParams.e_time;//开始检测时间 止
        }
        $scope.dateFormat = function(date){
            var seperator1 = "-";
            var seperator2 = ":";
            var month = date.getMonth() + 1;
            var strDate = date.getDate();
            var hours = date.getHours();
            var minutes = date.getMinutes();
            var seconds = date.getSeconds();
            if (month >= 1 && month <= 9) {
                month = "0" + month;
            }
            if (strDate >= 0 && strDate <= 9) {
                strDate = "0" + strDate;
            }

            var currentdate = date.getFullYear() + "-" + month + "-" + strDate;
            return currentdate;
        };
        if(!$scope.b_date){
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
        }
        if(!$scope.be_date){
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        }
        $scope.initValue = function (val){
            if(val == 'b_time'){
                $scope[val] = "00:00:00";
            }
            if(val == 'e_time'){
                $scope[val] = "23:59:59";
            }
        }
        $scope.reset = function () {
            $scope.stations.station_no = "";
            $scope.sort_station = "";
            $scope.part_model = "";
            $scope.viewType = 0;
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        };
        console.log("$scope.xAxisData",$scope.xAxisData)
        $scope.getOptions = function () {
            return {
                fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: false,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                storage: true, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth: '15%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                fixedRightWidth: '17%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
                minColWidth: '20',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
                minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
                minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
            }
        }
        var is_first_flag =true;

        $scope.query = function (type) {
            if ($scope.b_date == null || $scope.e_date == null) {
                commonService.showErrorMes("请先选择时间范围！");
                return;
            }
            var title ="按时统计码盘工件数";//默认按时
            if (type !== undefined){
                if (type === 1){
                    title ="按天统计码盘工件数";
                    $scope.typeName = "天";
                }else if (type == 2){
                    title ="按周统计码盘工件数";
                    $scope.typeName = "周";
                }else if (type == 3){
                    title ="按月统计码盘工件数";
                    $scope.typeName = "月";
                }else if (type == 0){
                    title ="按时统计码盘工件数";
                    $scope.typeName = "时";
                }
            }
            var url = "stationSortingResult/queryList.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            var b_date = ""; //开始日期
            var b_time = ""; //开始时间
            var e_date = ""; //结束日期
            var e_time = ""; //结束时间
            if($scope.b_date){
                b_date = $scope.dateFormat($scope.b_date);
                b_time = ($scope.b_time == undefined || $scope.b_time == '' ? '00:00:00' : $scope.b_time);
                b_date = b_date +" "+ b_time;
                condition.filters.push({"property":"start_time","operator":"ge","type":'String',"value":b_date});
            }
            if($scope.e_date){
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date +" "+ e_time;
                condition.filters.push({"property":"end_time","operator":"le","type":'String',"value":e_date});
            }
            if ($scope.b_date && $scope.e_date && new Date(b_date) > new Date(e_date)) {
                commonService.showErrorMes("检测时间的开始时间不能大于结束时间！");
                return;
            }
            // if($scope.model_not_null){
            // 	condition.filters.push({"property":"model","operator":"isNotNull","type":'String',"value":true});
            // 	$scope.model_not_null = null; //只用一次
            // }
            //验证24小时时间格式
            var reg = /^([01]?[0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]$/;
            if ($scope.b_date && !reg.test(b_time)) {
                $scope.b_time = "00:00:00";
                commonService.showErrorMes("请输入正确的开始时间！");
                return;
            }
            if ($scope.e_date && !reg.test(e_time)) {
                $scope.e_time = "00:00:00";
                commonService.showErrorMes("请输入正确的结束时间！");
                return;
            }
            if (!$scope.e_date && $scope.e_time) {
                $scope.e_time = "";
                commonService.showErrorMes("请先输入结束日期！");
                return;
            }
            if(!$scope.b_date || !$scope.b_time){
                commonService.showErrorMes("请输入开始时间！");
                return;
            }
            if(!$scope.e_date || !$scope.e_time){
                commonService.showErrorMes("请输入结束时间！");
                return;
            }
            if ($scope.viewType == 1) {
                $scope.XName = "天";
            } else if ($scope.viewType == 2) {
                $scope.XName = "周";
            } else if ($scope.viewType == 3) {
                $scope.XName = "月份";
            } else if ($scope.viewType == 0) {
                $scope.XName = "时";
            }
            condition.filters.push({
                "property": "viewType",
                "operator": "eq",
                "type": 'String',
                "value": $scope.viewType
            });
            condition.filters.push({
                "property": "station_no",
                "operator": "eq",
                "type": 'String',
                "value": $scope.sort_station
            })
            condition.filters.push({
                "property": "stack_station_no",
                "operator": "eq",
                "type": 'String',
                "value": $scope.stations.station_no
            })
            condition.filters.push({
                "property": "part_model",
                "operator": "eq",
                "type": 'String',
                "value": $scope.part_model
            })
            var params = {
                condition:condition,
                type:7
            }
            commonService.post(url,params).success(function (data, status, headers, config) {
                $scope.pages = data;
                console.log("$scope.pages",$scope.pages);
                $scope.diskSuccessRateAll = "0.00%";
                $scope.diskSuccessProportionAll = "0.00%";
                $scope.sortingSuccessRateAll = "0.00%";
                $scope.sortingSuccessRateAll2 = "0.00%";
                $scope.pages.rows.forEach(function(item) {
                    var diskSuccessRate = ((item.disk_succeed_nums) / (item.disk_succeed_nums + item.disk_failed_nums)) * 100;
                    var lostNumsRate = ((item.lost_nums) / (item.disk_succeed_nums + item.disk_failed_nums)) * 100;
                    var diskSuccessProportion = ((item.disk_succeed_nums) / (item.sorting_succeed_nums )) * 100;
                    var sortingSuccessRate = ((item.sorting_succeed_nums) / (item.configured_failed_nums + item.sorting_succeed_nums+ item.sorting_failed_nums+ item.force_finished_nums)) * 100;
                    var sortingSuccessRate2 = ((item.sorting_succeed_nums) / (item.configured_failed_nums + item.sorting_succeed_nums+ item.sorting_failed_nums)) * 100;
                    if (item.disk_succeed_nums === 0){
                        item.disk_success_rate = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && (item.disk_succeed_nums + item.disk_failed_nums) > 0){
                        item.disk_success_rate = diskSuccessRate.toFixed(2) + "%";//码盘成功率
                    }
                    if (item.lost_nums === 0){
                        item.lost_nums_rate = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && (item.disk_succeed_nums + item.disk_failed_nums) > 0){
                        item.lost_nums_rate = lostNumsRate.toFixed(2) + "%";//码盘成功率
                    }
                    if (item.disk_succeed_nums === 0){
                        item.disk_success_proportion = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && item.sorting_succeed_nums > 0){
                        item.disk_success_proportion = diskSuccessProportion.toFixed(2) + "%";//码盘成功比例
                    }
                    if (item.sorting_succeed_nums === 0){
                        item.sorting_success_rate = "0.00%";
                    }else if (item.sorting_succeed_nums !== 0 && (item.configured_failed_nums + item.sorting_succeed_nums+ item.sorting_failed_nums+ item.force_finished_nums) > 0){
                        item.sorting_success_rate = sortingSuccessRate.toFixed(2) + "%";//分拣成功率
                    }

                    if (item.sorting_succeed_nums === 0){
                        item.sorting_success_rate2 = "0.00%";
                    }else if (item.sorting_succeed_nums !== 0 && (item.configured_failed_nums + item.sorting_succeed_nums+ item.sorting_failed_nums) > 0){
                        item.sorting_success_rate2 = sortingSuccessRate2.toFixed(2) + "%";//分拣成功率
                    }

                    if ($scope.getTotal('lost_nums') === 0){
                        $scope.lostNumsRateAll = "0.00%";
                    }else if ($scope.getTotal('lost_nums') !== 0 && ($scope.getTotal('disk_succeed_nums')+$scope.getTotal('disk_failed_nums')) > 0){
                        $scope.lostNumsRateAll = (($scope.getTotal('lost_nums')/($scope.getTotal('disk_succeed_nums')+$scope.getTotal('disk_failed_nums')))*100).toFixed(2)+"%";
                    }
                    if ($scope.getTotal('disk_succeed_nums') === 0){
                        $scope.diskSuccessRateAll = "0.00%";
                    }else if ($scope.getTotal('disk_succeed_nums') !== 0 && ($scope.getTotal('disk_succeed_nums')+$scope.getTotal('disk_failed_nums')) > 0){
                        $scope.diskSuccessRateAll = (($scope.getTotal('disk_succeed_nums')/($scope.getTotal('disk_succeed_nums')+$scope.getTotal('disk_failed_nums')))*100).toFixed(2)+"%";
                    }
                    if ($scope.getTotal('disk_succeed_nums') === 0){
                        $scope.diskSuccessProportionAll = "0.00%";
                    }else if ($scope.getTotal('disk_succeed_nums') !== 0 && ($scope.getTotal('sorting_succeed_nums')) > 0){
                        $scope.diskSuccessProportionAll = (($scope.getTotal('disk_succeed_nums')/($scope.getTotal('sorting_succeed_nums')))*100).toFixed(2)+"%";
                    }
                    if ($scope.getTotal('sorting_succeed_nums') === 0){
                        $scope.sortingSuccessRateAll = "0.00%";
                    }else if ($scope.getTotal('sorting_succeed_nums') !== 0 && ($scope.getTotal('configured_failed_nums')+$scope.getTotal('sorting_succeed_nums')+$scope.getTotal('sorting_failed_nums')+$scope.getTotal('force_finished_nums')) > 0){
                        $scope.sortingSuccessRateAll = (($scope.getTotal('sorting_succeed_nums')/($scope.getTotal('configured_failed_nums')+$scope.getTotal('sorting_succeed_nums')+$scope.getTotal('sorting_failed_nums')+$scope.getTotal('force_finished_nums')))*100).toFixed(2)+"%";
                    }

                    if ($scope.getTotal('sorting_succeed_nums') === 0){
                        $scope.sortingSuccessRateAll2 = "0.00%";
                    }else if ($scope.getTotal('sorting_succeed_nums') !== 0 && ($scope.getTotal('configured_failed_nums')+$scope.getTotal('sorting_succeed_nums')+$scope.getTotal('sorting_failed_nums')) > 0){
                        $scope.sortingSuccessRateAll2 = (($scope.getTotal('sorting_succeed_nums')/($scope.getTotal('configured_failed_nums')+$scope.getTotal('sorting_succeed_nums')+$scope.getTotal('sorting_failed_nums')))*100).toFixed(2)+"%";
                    }


                    //0时 1天 2周 3月
                    if ($scope.viewType === 0) {
                        item.dateForTable = item.work_hour;
                    }
                    if ($scope.viewType === 1) {
                        item.dateForTable = item.work_date;
                    }
                    if ($scope.viewType === 2) {
                        item.dateForTable = item.work_month + " " + item.work_week;
                    }
                    if ($scope.viewType === 3) {
                        item.dateForTable = item.work_month;
                    }
                });
                // 创建一个对象，用于存储每个日期对应的数量
                var xAxisRateMap = new Map();
                $scope.series = [];
                $scope.yAxisDataDisk_part_num = [];
                $scope.yAxisDataSucceed_nums = [];
                $scope.yAxisDataFailed_nums = [];
                $scope.yAxisDataRoute_limited_nums = [];
                $scope.yAxisDataDisk_failed_nums = [];
                $scope.yAxisDataDisk_lost_nums = [];
                $scope.yAxisDataRobotSortSuccess_nums = [];
                $scope.yAxisDataRobotSortFail_nums = [];
                $scope.yAxisDataTrussSortSuccess_nums = [];
                $scope.yAxisDataTrussSortFail_nums = [];
                // 遍历数据，统计每个日期对应的数量
                $scope.pages.rows.forEach(function(item) {
                    //0时 1天 2周 3月
                    var date;
                    if ($scope.viewType === 0) {
                        item.dateForTable = item.work_hour;
                        date = item.work_hour;
                    }
                    if ($scope.viewType === 1) {
                        item.dateForTable = item.work_date;
                        date = item.work_date;
                    }
                    if ($scope.viewType === 2) {
                        /*item.dateForTable = item.work_month.split("-")[0] + " " + item.work_week;
                        date = item.work_week;*/
                        var workDate = new Date(item.work_date);
                        var firstDayOfMonth = new Date(workDate.getFullYear(), workDate.getMonth(), 1);
                        var daysDiff = workDate.getDate() - firstDayOfMonth.getDate();
                        var weekOfMonth = Math.ceil((daysDiff + firstDayOfMonth.getDay() + 1) / 7);

                        item.dateForTable = item.work_date.split("-")[0] + "-" + item.work_date.split("-")[1] + " " + weekOfMonth;
                        date = item.work_date.split("-")[0] + "-" + item.work_date.split("-")[1] + "-" + weekOfMonth;
                    }
                    if ($scope.viewType === 3) {
                        item.dateForTable = item.work_month;
                        date = item.work_month;
                    }
                    // 如果日期已存在，则累加数量
                    $scope.yAxisDataDisk_part_num.push(item.disk_part_num);
                    $scope.yAxisDataSucceed_nums.push(item.sorting_succeed_nums);
                    $scope.yAxisDataFailed_nums.push(item.sorting_part_num-item.sorting_succeed_nums);
                    $scope.yAxisDataRoute_limited_nums.push(item.route_limited_nums);
                    $scope.yAxisDataDisk_failed_nums.push(item.disk_failed_nums);
                    $scope.yAxisDataDisk_lost_nums.push(item.lost_nums);
                    $scope.yAxisDataRobotSortSuccess_nums.push(item.robot_succeed_nums1); //机器人分拣成功数
                    $scope.yAxisDataRobotSortFail_nums.push(item.robot_failed_nums1); //机器人分拣失败数
                    $scope.yAxisDataTrussSortSuccess_nums.push(item.truss_succeed_nums1); //桁架分拣工件成功数
                    $scope.yAxisDataTrussSortFail_nums.push(item.truss_failed_nums1); //桁架分拣工件失败数

                    var rateObj = {};
                    rateObj.sorting_success_rate = item.sorting_success_rate;
                    rateObj.sorting_fail_rate = (100-item.sorting_success_rate.replaceAll("%","")*1).toFixed(2).padStart(5, '0')+"%";
                    rateObj.disk_success_rate = item.disk_success_rate;
                    rateObj.disk_fail_rate = (100-item.disk_success_rate.replaceAll("%","")*1).toFixed(2).padStart(5, '0')+"%";
                    rateObj.lost_nums_rate = item.lost_nums_rate;
                    rateObj.robot_succeed_rate = (item.robot_succeed_nums1+item.robot_failed_nums1==0?0:100*(item.robot_succeed_nums1/(item.robot_succeed_nums1+item.robot_failed_nums1))).toFixed(2).padStart(5, '0')+"%";
                    rateObj.truss_succeed_rate = (item.truss_succeed_nums1+item.truss_failed_nums1==0?0:100*(item.truss_succeed_nums1/(item.truss_succeed_nums1+item.truss_failed_nums1))).toFixed(2).padStart(5, '0')+"%";
                    xAxisRateMap.put(date, rateObj);
                });
                var xAxisData = xAxisRateMap.keys;
                var obj = {
                    type: 'bar',
                    smooth: true,
                    label: {
                        normal:{
                            show: false, // 不显示柱状图上面文本提示
                            position: 'top',
                            formatter:function  (params) {
                                if (params.value > 0){
                                    return params.value;
                                } else {
                                    return ''
                                }
                            }
                        }
                    }
                };

                let copy1 = angular.copy(obj);
                copy1.name = '分拣工件成功数';
                copy1.data =  $scope.yAxisDataSucceed_nums;
                $scope.series.push(copy1);

                let copy2 = angular.copy(obj);
                copy2.name = '分拣工件失败数';
                copy2.data =  $scope.yAxisDataFailed_nums;
                $scope.series.push(copy2);

                let copy21 = angular.copy(obj);
                copy21.name = '机器人分拣成功数';
                copy21.data =  $scope.yAxisDataRobotSortSuccess_nums;
                $scope.series.push(copy21);

                let copy22 = angular.copy(obj);
                copy22.name = '机器人失败数';
                copy22.data =  $scope.yAxisDataRobotSortFail_nums;
                $scope.series.push(copy22);

                let copy23 = angular.copy(obj);
                copy23.name = '桁架分拣成功数';
                copy23.data =  $scope.yAxisDataTrussSortSuccess_nums;
                $scope.series.push(copy23);

                let copy24 = angular.copy(obj);
                copy24.name = '桁架分拣失败数';
                copy24.data =  $scope.yAxisDataTrussSortFail_nums;
                $scope.series.push(copy24);

                let copy3 = angular.copy(obj);
                copy3.name = '行程受限数';
                copy3.data =  $scope.yAxisDataRoute_limited_nums;
                $scope.series.push(copy3);

                let copy4 = angular.copy(obj);
                copy4.name = '码盘工件数';
                copy4.data =  $scope.yAxisDataDisk_part_num;
                $scope.series.push(copy4);

                let copy5 = angular.copy(obj);
                copy5.name = '码盘失败数';
                copy5.data =  $scope.yAxisDataDisk_failed_nums;
                $scope.series.push(copy5);

                let copy6 = angular.copy(obj);
                copy6.name = '流件数';
                copy6.data =  $scope.yAxisDataDisk_lost_nums;
                $scope.series.push(copy6);

                $scope.legendData = ['分拣工件成功数','分拣工件失败数','机器人分拣成功数',
                '机器人失败数','桁架分拣成功数','桁架分拣失败数','行程受限数','码盘工件数','码盘失败数','流件数'];
                // 定义图表的配置项和数据
                option = {
                    title: {
                        text: title,
                        textStyle: {
                            fontSize: 16,
                            color: '#333',
                            fontWeight: 'bold'
                        },
                        left: 'center',
                        top: '2%'
                    },
                    legend: {
                        data: $scope.legendData,
                        orient: 'vertical',
                        left: 10,
                        top: 20,
                    },
                    grid: {
                        left: '10%',
                        right: '10%',
                        bottom: '10%',
                        top: '20%',
                        containLabel: true
                    },
                    toolbox: {
                        show : true, //是否显示工具栏组件
                        orient:"horizontal", //工具栏 icon 的布局朝向'horizontal' 'vertical'
                        itemSize:15, //工具栏 icon 的大小
                        itemGap:10, //工具栏 icon 每项之间的间隔
                        showTitle:true, //是否在鼠标 hover 的时候显示每个工具 icon 的标题
                        feature : {
                            mark : { // '辅助线开关'
                                show: true
                            },
                            magicType: { //动态类型切换
                                show: true,
                                title:"切换", //各个类型的标题文本，可以分别配置。
                                type: ['line', 'bar'], //启用的动态类型，包括'line'(切换为折线图), 'bar'(切换为柱状图), 'stack'(切换为堆叠模式), 'tiled'(切换为平铺模式)
                            },
                            saveAsImage : { //保存为图片。
                                show: true, //是否显示该工具。
                                type:"png", //保存的图片格式。支持 'png' 和 'jpeg'。
                                name:"按"+$scope.typeName+"统计工件码盘产量", //保存的文件名称，默认使用 title.text 作为名称
                                backgroundColor:"#ffffff", //保存的图片背景色，默认使用 backgroundColor，如果backgroundColor不存在的话会取白色
                                title:"保存为图片",
                                pixelRatio:1 //保存图片的分辨率比例，默认跟容器相同大小，如果需要保存更高分辨率的，可以设置为大于 1 的值，例如 2
                            }
                        },
                        zlevel:0, //所属图形的Canvas分层，zlevel 大的 Canvas 会放在 zlevel 小的 Canvas 的上面
                        z:2, //所属组件的z分层，z值小的图形会被z值大的图形覆盖
                        left:"right", //组件离容器左侧的距离,'left', 'center', 'right','20%'
                        top:"top", //组件离容器上侧的距离,'top', 'middle', 'bottom','20%'
                        right:"auto", //组件离容器右侧的距离,'20%'
                        bottom:"auto", //组件离容器下侧的距离,'20%'
                        width:"auto", //图例宽度
                        height:"auto", //图例高度
                    },
                    tooltip: {
                        trigger: 'axis',
                        axisPointer: {
                            type: 'cross',
                            label: {
                                backgroundColor: '#6a7985',
                            },
                        },
                        formatter: function (params) {
                            var xData = params[0].name;
                            let result = '码盘时间'+"("+$scope.typeName+"):"+ xData + '<br>' // 获取横轴对应的数据作为提示信息的标题
                            let rateData = xAxisRateMap.get(xData);
                            var sorting_success_rate = rateData.sorting_success_rate;
                            var sorting_fail_rate = rateData.sorting_fail_rate;
                            var disk_success_rate = rateData.disk_success_rate;
                            var disk_fail_rate = rateData.disk_fail_rate;
                            var lost_nums_rate = rateData.lost_nums_rate;
                            var robot_succeed_rate = rateData.robot_succeed_rate;
                            var truss_succeed_rate = rateData.truss_succeed_rate;

                            params.forEach(function (item) {
                                result += item.marker + ' ' + item.seriesName + ':' + item.value  // 对折线图数据进行格式化
                                switch (item.seriesName){
                                    case '分拣工件成功数':
                                        result +=  " 分拣成功率:"+sorting_success_rate;
                                        break;
                                    case '分拣工件失败数':
                                        result +=  " 分拣失败率:"+sorting_fail_rate;
                                        break;
                                    case '码盘工件数':
                                        result +=  " 码盘成功率:"+disk_success_rate;
                                        break;
                                    case '码盘失败数':
                                        result +=  " 码盘失败率:"+disk_fail_rate;
                                        break;
                                    case '流件数':
                                        result +=  " 流件率:"+robot_succeed_rate;
                                        break;
                                    case '机器人分拣成功数':
                                        result +=  " 机器人分拣成功率:"+robot_succeed_rate;
                                        break;
                                    case '桁架分拣成功数':
                                        result +=  " 桁架分拣成功率:"+truss_succeed_rate;
                                        break;
                                }
                                result +=  '<br>'
                            })
                            return result
                        }
                       // formatter: '码盘时间'+"("+$scope.typeName+")"+"：{b0}<br/> {a0}:{c0}<br/>{a1}:{c1} <br/>{a2}:{c2} <br/>{a3}:{c3} <br/>{a4}:{c4} <br/>{a5}:{c5} <br/>"
                    },
                    xAxis: {
                        name: '码盘时间'+"("+$scope.typeName+")",
                        data: xAxisData
                    },
                    yAxis: {
                        name: '工件数'
                    },
                    series: $scope.series
                };
                // 初始化图表
                var chart = echarts.init(document.getElementById('partCodingDiskLineChart'));
                // 使用指定的配置项和数据渲染图表
                chart.setOption(option);
                $timeout(function () {
                    //是否第一次创建表格
                    if (is_first_flag) {
                        console.log("加载了getOptions")
                        $('#partCodingDiskStatistics table.datatable').datatable($scope.getOptions());
                        is_first_flag = false;
                        console.log("加载了getOptions完成++++++++++++++")
                    } else {
                        $('#partCodingDiskStatistics table.datatable').datatable('load');
                    }
                    //是否显示滚动条
                    /*if ($scope.pages.length !== 0) {
                        console.log("不显示")
                        $('.datatable>.scroll-wrapper').css('display', 'none');
                    }*/
                    //编译按钮,否则删除按钮失效
                    $compile($('#partCodingDiskStatistics .controllbtn'))($scope);
                }, 500, true);
                //$scope.query2(type);

            });
        };

        $scope.exportRepeat = function (type) {
            if ($scope.b_date == null || $scope.e_date == null) {
                // commonService.showErrorMes("请先选择时间范围！");
                return;
            }
            var title ="按时统计码盘工件数";//默认按时
            if (type !== undefined){
                if (type === 1){
                    title ="按天统计码盘工件数";
                    $scope.typeName = "天";
                }else if (type == 2){
                    title ="按周统计码盘工件数";
                    $scope.typeName = "周";
                }else if (type == 3){
                    title ="按月统计码盘工件数";
                    $scope.typeName = "月";
                }else if (type == 0){
                    title ="按时统计码盘工件数";
                    $scope.typeName = "时";
                }
            }
            var url = "stationSortingResult/queryList.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            condition.pageSize = -1;
            var b_date = ""; //开始日期
            var b_time = ""; //开始时间
            var e_date = ""; //结束日期
            var e_time = ""; //结束时间
            if($scope.b_date){
                b_date = $scope.dateFormat($scope.b_date);
                b_time = ($scope.b_time == undefined || $scope.b_time == '' ? '00:00:00' : $scope.b_time);
                b_date = b_date +" "+ b_time;
                condition.filters.push({"property":"start_time","operator":"ge","type":'String',"value":b_date});
            }
            if($scope.e_date){
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date +" "+ e_time;
                condition.filters.push({"property":"end_time","operator":"le","type":'String',"value":e_date});
            }
            if ($scope.b_date && $scope.e_date && new Date(b_date) > new Date(e_date)) {
                commonService.showErrorMes("检测时间的开始时间不能大于结束时间！");
                return;
            }
            // if($scope.model_not_null){
            // 	condition.filters.push({"property":"model","operator":"isNotNull","type":'String',"value":true});
            // 	$scope.model_not_null = null; //只用一次
            // }
            //验证24小时时间格式
            var reg = /^([01]?[0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]$/;
            if ($scope.b_date && !reg.test(b_time)) {
                $scope.b_time = "00:00:00";
                commonService.showErrorMes("请输入正确的开始时间！");
                return;
            }
            if ($scope.e_date && !reg.test(e_time)) {
                $scope.e_time = "00:00:00";
                commonService.showErrorMes("请输入正确的结束时间！");
                return;
            }
            if (!$scope.e_date && $scope.e_time) {
                $scope.e_time = "";
                commonService.showErrorMes("请先输入结束日期！");
                return;
            }
            if(!$scope.b_date || !$scope.b_time){
                commonService.showErrorMes("请输入开始时间！");
                return;
            }
            if(!$scope.e_date || !$scope.e_time){
                commonService.showErrorMes("请输入结束时间！");
                return;
            }
            if ($scope.viewType == 1) {
                $scope.XName = "天";
            } else if ($scope.viewType == 2) {
                $scope.XName = "周";
            } else if ($scope.viewType == 3) {
                $scope.XName = "月份";
            } else if ($scope.viewType == 0) {
                $scope.XName = "时";
            }
            condition.filters.push({
                "property": "viewType",
                "operator": "eq",
                "type": 'String',
                "value": $scope.viewType
            });
            condition.filters.push({
                "property": "station_no",
                "operator": "eq",
                "type": 'String',
                "value": $scope.sort_station
            })
            condition.filters.push({
                "property": "stack_station_no",
                "operator": "eq",
                "type": 'String',
                "value": $scope.stations.station_no
            })
            condition.filters.push({
                "property": "part_model",
                "operator": "eq",
                "type": 'String',
                "value": $scope.part_model
            })
            var params = {
                condition:condition,
                type:7
            }
            console.log("condition1:",condition);

            commonService.post(url,params).success(function (data, status, headers, config) {
                $scope.pages1 = data;
                console.log("$scope.pages1",$scope.pages1);
                $scope.diskSuccessRateAll1 = "0.00%";
                $scope.diskSuccessProportionAll1 = "0.00%";
                $scope.sortingSuccessRateAll1 = "0.00%";
                $scope.sortingSuccessRateAll21 = "0.00%";
                $scope.pages1.rows.forEach(function(item) {
                    var diskSuccessRate = ((item.disk_succeed_nums) / (item.disk_succeed_nums + item.disk_failed_nums)) * 100;
                    var lostNumsRate = ((item.lost_nums) / (item.disk_succeed_nums + item.disk_failed_nums)) * 100;
                    var diskSuccessProportion = ((item.disk_succeed_nums) / (item.sorting_succeed_nums )) * 100;
                    var sortingSuccessRate = ((item.sorting_succeed_nums) / (item.configured_failed_nums + item.sorting_succeed_nums+ item.sorting_failed_nums+ item.force_finished_nums)) * 100;
                    var sortingSuccessRate2 = ((item.sorting_succeed_nums) / (item.configured_failed_nums + item.sorting_succeed_nums+ item.sorting_failed_nums)) * 100;
                    if (item.disk_succeed_nums === 0){
                        item.disk_success_rate = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && (item.disk_succeed_nums + item.disk_failed_nums) > 0){
                        item.disk_success_rate = diskSuccessRate.toFixed(2) + "%";//码盘成功率
                    }
                    if (item.lost_nums === 0){
                        item.lost_nums_rate = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && (item.disk_succeed_nums + item.disk_failed_nums) > 0){
                        item.lost_nums_rate = lostNumsRate.toFixed(2) + "%";//码盘成功率
                    }
                    if (item.disk_succeed_nums === 0){
                        item.disk_success_proportion = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && item.sorting_succeed_nums > 0){
                        item.disk_success_proportion = diskSuccessProportion.toFixed(2) + "%";//码盘成功比例
                    }
                    if (item.sorting_succeed_nums === 0){
                        item.sorting_success_rate = "0.00%";
                    }else if (item.sorting_succeed_nums !== 0 && (item.configured_failed_nums + item.sorting_succeed_nums+ item.sorting_failed_nums+ item.force_finished_nums) > 0){
                        item.sorting_success_rate = sortingSuccessRate.toFixed(2) + "%";//分拣成功率
                    }
                    if (item.sorting_succeed_nums === 0){
                        item.sorting_success_rate2 = "0.00%";
                    }else if (item.sorting_succeed_nums !== 0 && (item.configured_failed_nums + item.sorting_succeed_nums+ item.sorting_failed_nums) > 0){
                        item.sorting_success_rate2 = sortingSuccessRate2.toFixed(2) + "%";//分拣成功率
                    }
                    if ($scope.getTotal('lost_nums') === 0){
                        $scope.lostNumsRateAll1 = "0.00%";
                    }else if ($scope.getTotal('lost_nums') !== 0 && ($scope.getTotal('disk_succeed_nums')+$scope.getTotal('disk_failed_nums')) > 0){
                        $scope.lostNumsRateAll1 = (($scope.getTotal('lost_nums')/($scope.getTotal('disk_succeed_nums')+$scope.getTotal('disk_failed_nums')))*100).toFixed(2)+"%";
                    }
                    if ($scope.getTotal('disk_succeed_nums') === 0){
                        $scope.diskSuccessRateAll1 = "0.00%";
                    }else if ($scope.getTotal('disk_succeed_nums') !== 0 && ($scope.getTotal('disk_succeed_nums')+$scope.getTotal('disk_failed_nums')) > 0){
                        $scope.diskSuccessRateAll1 = (($scope.getTotal('disk_succeed_nums')/($scope.getTotal('disk_succeed_nums')+$scope.getTotal('disk_failed_nums')))*100).toFixed(2)+"%";
                    }
                    if ($scope.getTotal('disk_succeed_nums') === 0){
                        $scope.diskSuccessProportionAll1 = "0.00%";
                    }else if ($scope.getTotal('disk_succeed_nums') !== 0 && ($scope.getTotal('sorting_succeed_nums')) > 0){
                        $scope.diskSuccessProportionAll1 = (($scope.getTotal('disk_succeed_nums')/($scope.getTotal('sorting_succeed_nums')))*100).toFixed(2)+"%";
                    }
                    if ($scope.getTotal('sorting_succeed_nums') === 0){
                        $scope.sortingSuccessRateAll1 = "0.00%";
                    }else if ($scope.getTotal('sorting_succeed_nums') !== 0 && ($scope.getTotal('configured_failed_nums')+$scope.getTotal('sorting_succeed_nums')+$scope.getTotal('sorting_failed_nums')+$scope.getTotal('force_finished_nums')) > 0){
                        $scope.sortingSuccessRateAll1 = (($scope.getTotal('sorting_succeed_nums')/($scope.getTotal('configured_failed_nums')+$scope.getTotal('sorting_succeed_nums')+$scope.getTotal('sorting_failed_nums')))*100).toFixed(2)+"%";
                    }
                    if ($scope.getTotal('sorting_succeed_nums') === 0){
                        $scope.sortingSuccessRateAll21 = "0.00%";
                    }else if ($scope.getTotal('sorting_succeed_nums') !== 0 && ($scope.getTotal('configured_failed_nums')+$scope.getTotal('sorting_succeed_nums')+$scope.getTotal('sorting_failed_nums')+$scope.getTotal('force_finished_nums')) > 0){
                        $scope.sortingSuccessRateAll21 = (($scope.getTotal('sorting_succeed_nums')/($scope.getTotal('configured_failed_nums')+$scope.getTotal('sorting_succeed_nums')+$scope.getTotal('sorting_failed_nums')))*100).toFixed(2)+"%";
                    }
                    //0时 1天 2周 3月
                    if ($scope.viewType === 0) {
                        item.dateForTable = item.work_hour;
                    }
                    if ($scope.viewType === 1) {
                        item.dateForTable = item.work_date;
                    }
                    if ($scope.viewType === 2) {
                        item.dateForTable = item.work_month + " " + item.work_week;
                    }
                    if ($scope.viewType === 3) {
                        item.dateForTable = item.work_month;
                    }
                    $scope.export();
                });
            });
        };
        $scope.getTotal = function (column) {
            let total = 0;
            for (let i = 0; i < $scope.pages.rows.length; i++) {
                total += parseFloat($scope.pages.rows[i][column]) || 0;
            }
            return total;
        };
        /**
         * 加载树形查询工位结构
         */
        $scope.initStationTree = function () {
            var url = "sortingResults/initStationTree.do";
            commonService.post(url,"3").success(function (data, status, headers, config) {
                $scope.stationTree = data;
                console.log("$scope.stationTree------------------",$scope.stationTree);
            });

        }
        $scope.queryStationNo = () => {
            var url="/sortingResults/initStationTree.do"
            commonService.post(url,2).success(function (data, status, headers, config) {
                $scope.stations = data;
                console.log("$scope.stations------------------",$scope.stations)
            });
        }
        $scope.initStationTree();
        $scope.queryStationNo();
        $scope.query();
        //导出
        $scope.export = () => {
            var type = 'application/octet-stream';
            var time = "";
            if ($scope.viewType === 0) {
                time = "码盘时间（时）";
            }
            if ($scope.viewType === 1) {
                time = "码盘时间（天）";
            }
            if ($scope.viewType === 2) {
                time = "码盘时间（周）";
            }
            if ($scope.viewType === 3) {
                time = "码盘时间（月）";
            }
            // var json = {
            //     data:$scope.pages.rows,
            //     type:6, //工件码盘产量统计表
            //     diskSuccessRateAll:$scope.diskSuccessRateAll,//总码盘成功率
            //     diskSuccessProportionAll:$scope.diskSuccessProportionAll,//总码盘成功比例
            //     sortingSuccessRateAll:$scope.sortingSuccessRateAll,//总分拣成功率
            //     time: time
            // }
            var json = {
                data:$scope.pages1.rows,
                type:6, //工件码盘产量统计表
                diskSuccessRateAll:$scope.diskSuccessRateAll,//总码盘成功率
                diskSuccessProportionAll:$scope.diskSuccessProportionAll,//总码盘成功比例
                sortingSuccessRateAll:$scope.sortingSuccessRateAll,//总分拣成功率
                sortingSuccessRateAll2:$scope.sortingSuccessRateAll21,//总分拣成功率
                time: time
            }
            commonService.post('stationSortingResult/export.do',json,{responseType:"arraybuffer"}).success(function (data, status, headers, config) {
                saveAs(new Blob([data], { type: type }),Date.now()+"_工件码盘产量统计表.xlsx");
            });
        }
    }]);
