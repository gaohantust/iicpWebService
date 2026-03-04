angular.module('app')
    .controller('stationSortingResult',['$scope', 'commonService','$timeout','$compile', function ($scope, commonService,$timeout,$compile) {
        if(!$scope.b_date){
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
        }
        if(!$scope.e_date){
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        }
        $scope.pages={
            rows:[]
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
        $scope.reset = function () {
            $scope.task_no = "";
            $scope.casing_model = "";
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        };
        $scope.getOptions = function () {
            return {
                fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: false,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                storage: true, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth: '32%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                minColWidth: '20',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
                minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
            }
        }
        var is_first_flag = true;
        $scope.query = function () {
            var url = "stationSortingResult/queryList.do";
            var condition = angular.copy($scope.queryCondition);
            if(!condition.filters){
                condition.filters=[];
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
            if($scope.b_date && $scope.e_date && new Date(b_date) > new Date(e_date)){
                commonService.showErrorMes("开始时间不能大于结束时间！");
                return;
            }
            // if($scope.model_not_null){
            // 	condition.filters.push({"property":"model","operator":"isNotNull","type":'String',"value":true});
            // 	$scope.model_not_null = null; //只用一次
            // }
            //验证24小时时间格式
            var reg = /^([01]?[0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]$/;
            if($scope.b_date && !reg.test(b_time)){
                $scope.b_time = "00:00:00";
                commonService.showErrorMes("请输入正确的开始时间！");
                return;
            }
            if($scope.e_date && !reg.test(e_time)){
                $scope.e_time = "00:00:00";
                commonService.showErrorMes("请输入正确的结束时间！");
                return;
            }
            if(!$scope.e_date && $scope.e_time){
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
            if($scope.task_no){
                condition.filters.push({"property":"task_no","operator":"eq","type":'String',"value":$scope.task_no});
            }
            if($scope.casing_model){
                condition.filters.push({"property":"casing_model","operator":"eq","type":'String',"value":$scope.casing_model});
            }
            var requirement = {
                condition:condition,
                type:0 //工件分拣结果按任务统计
            }
            commonService.post(url, requirement).success(function (data, status, headers, config) {
                $scope.pages = data;
                $scope.sortingSuccessRateAll = "0.00%";
                $scope.sortingSuccessRateAll2 = "0.00%";
                $scope.pages.rows.forEach(function(item) {
                    var sortingSuccessRate = ((item.succeed_nums) / (item.configured_failed_nums + item.succeed_nums+ item.failed_nums+ item.force_finished_nums)) * 100;
                    var sortingSuccessRate2 = ((item.succeed_nums) / (item.configured_failed_nums + item.succeed_nums+ item.failed_nums)) * 100;
                    if (item.sorting_succeed_nums === 0){
                        item.success_rate = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && (item.configured_failed_nums + item.succeed_nums+ item.failed_nums+ item.force_finished_nums) > 0){
                        item.success_rate = sortingSuccessRate.toFixed(2) + "%";//分拣成功率
                    }

                    item.success_rate2 = "0.00%";
                    if (item.sorting_succeed_nums === 0){
                        item.success_rate2 = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && (item.configured_failed_nums + item.succeed_nums+ item.failed_nums) > 0){
                        item.success_rate2 = sortingSuccessRate2.toFixed(2) + "%";//分拣成功率
                    }

                    if ($scope.getTotal('succeed_nums') === 0){
                        $scope.sortingSuccessRateAll = "0.00%";
                    }else if ($scope.getTotal('succeed_nums') !== 0 && ($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')+$scope.getTotal('force_finished_nums')) > 0){
                        $scope.sortingSuccessRateAll = (($scope.getTotal('succeed_nums')/($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')+$scope.getTotal('force_finished_nums')))*100).toFixed(2)+"%";
                    }


                    if ($scope.getTotal('succeed_nums') === 0){
                        $scope.sortingSuccessRateAll2 = "0.00%";
                    }else if ($scope.getTotal('succeed_nums') !== 0 && ($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')) > 0){
                        $scope.sortingSuccessRateAll2 = (($scope.getTotal('succeed_nums')/($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')))*100).toFixed(2)+"%";
                    }

                });
                $timeout(function () {
                    //是否第一次创建表格
                    if (is_first_flag) {
                        $('#stationSortingResult table.datatable').datatable($scope.getOptions());
                        is_first_flag = false;
                    } else {
                        $('#stationSortingResult table.datatable').datatable('load');
                    }
                    //是否显示滚动条
                    if ($scope.pages.length == 0) {
                        console.log("不显示")
                        $('.datatable>.scroll-wrapper').css('display', 'none');
                    }
                    //编译按钮,否则删除按钮失效
                    $compile($('#stationSortingResult .controllbtn'))($scope);
                }, 500, true);
            });
        };
        $scope.getTotal = function (column) {
            let total = 0;
            for (let i = 0; i < $scope.pages.rows.length; i++) {
                total += parseFloat($scope.pages.rows[i][column]) || 0;
            }
            return total;
        };
        $scope.export = () => {
            var type = 'application/octet-stream';
            var json = {
                data:$scope.pages.rows,
                type:0, //工件分拣结果按人任务统计
                successRateAll:$scope.sortingSuccessRateAll,//总分拣成功率1
                successRateAll2:$scope.sortingSuccessRateAll2//总分拣成功率2
            }
            commonService.post('stationSortingResult/export.do',json,{responseType:"arraybuffer"}).success(function (data, status, headers, config) {
                saveAs(new Blob([data], { type: type }), Date.now()+"_工件分拣结果按任务统计表.xlsx");
            });
        }
        $scope.query();
    }]);
