angular.module('app')
    .controller('sortingResultCtrl', ['$scope','commonService', '$timeout', '$stateParams','$compile', function ($scope, commonService, $timeout, $stateParams,$compile) {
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
        if(!$scope.e_date){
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
            $scope.sortingState = "";
            $scope.stationNo = "";
            $stateParams.pallet_no = "";
            $stateParams.ccs_pallet_no = "";
            $stateParams.pallet_position_id = "";
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        };
        /**
         * 加载树形查询工位结构
         */
        $scope.initStationTree = function () {
            var url = "sortingResults/initStationTree.do";
            commonService.post(url,"1").success(function (data, status, headers, config) {
                $scope.stationTree = data;
                console.log($scope.stationTree);
            });

        }
        $scope.viewCasingPic = function (dataUrl) {
            let url = "app/drawing/casing/casingPic.html";
            commonService.open(url, dataUrl, 'casingPicViewCtrl', 'lg', $scope.query);
        }
        /**
         * 分拣结果状态
         */
        $scope.initSortingResultTree = function () {
            var url = "sortingResults/initSortingResultTree.do";
            commonService.post(url,"1").success(function (data, status, headers, config) {
                $scope.sortingStateResultTree = data;
                console.log("$scope.sortingStateResultTree",$scope.sortingStateResultTree);
            });

        }
        $scope.initStationTree();
        $scope.initSortingResultTree();
        /**
         * 加载分拣结果数据
         */
        var is_first_flag = true;
        $scope.query = function () {
            var url = "sortingResults/initSortingResultData.do";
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
                //obj.start_time=b_date;
                condition.filters.push({"property":"start_time","operator":"ge","type":'String',"value":b_date});
            }
            if($scope.e_date){
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date +" "+ e_time;
                //obj.end_time=e_date;
                condition.filters.push({"property":"end_time","operator":"le","type":'String',"value":e_date});
            }
            if($scope.b_date && $scope.e_date && new Date(b_date) > new Date(e_date)){
                commonService.showErrorMes("托盘更换时间的开始时间不能大于结束时间！");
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
            if($scope.stationNo){
                condition.filters.push({"property":"station_no","operator":"eq","type":'String',"value":$scope.stationNo});
            }
            if($scope.sortingState){
                condition.filters.push({"property":"sortingState","operator":"eq","type":'String',"value":$scope.sortingState});
            }

            commonService.post(url,condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                /*for (var i = 0; i < $scope.pages.rows.length; i++) {
                    $scope.pages.rows[i].casing_model_url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/22/" + $scope.pages.rows[i].casing_model + "?" + Date.now();
                }*/
                console.log("pages",$scope.pages);
                $timeout(function () {
                    //是否第一次创建表格
                    if (is_first_flag) {
                        $('#sorting_datatable table.datatable').datatable($scope.getOptions());
                        is_first_flag = false;
                    } else {
                        $('#sorting_datatable table.datatable').datatable('load');
                    }
                    //是否显示滚动条
                    if ($scope.pages.length == 0) {
                        $('#sorting_datatable .datatable>.scroll-wrapper').css('display', 'none');
                    }

                    //编译按钮,否则删除按钮失效
                    $compile($('#sorting_datatable .controllbtn'))($scope);
                    var myDatatable = $('table.datatable').data('zui.datatable');
                    var checksStatus = myDatatable.checks = null;
                }, 500, true);
                $scope.query1();
            });
        }
        $scope.query();
        $scope.query1= function () {
            var url = "sortingResults/initSortingResultData.do";
            var condition = angular.copy($scope.queryCondition);
            if(!condition.filters){
                condition.filters=[];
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
                //obj.start_time=b_date;
                condition.filters.push({"property":"start_time","operator":"ge","type":'String',"value":b_date});
            }
            if($scope.e_date){
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date +" "+ e_time;
                //obj.end_time=e_date;
                condition.filters.push({"property":"end_time","operator":"le","type":'String',"value":e_date});
            }

            // if($scope.model_not_null){
            // 	condition.filters.push({"property":"model","operator":"isNotNull","type":'String',"value":true});
            // 	$scope.model_not_null = null; //只用一次
            // }
            //验证24小时时间格式

            if($scope.stationNo){
                condition.filters.push({"property":"station_no","operator":"eq","type":'String',"value":$scope.stationNo});
            }
            if($scope.sortingState){
                condition.filters.push({"property":"sortingState","operator":"eq","type":'String',"value":$scope.sortingState});
            }
            console.log("condition1",condition);

            commonService.post(url,condition).success(function (data, status, headers, config) {
                $scope.pages1 = data;
                console.log("pages1",$scope.pages1);


            });
        }
        $scope.export = () => {
            console.log("jinlaile ")
            var url="/stationSortingResult/export.do"
            var type = 'application/octet-stream';
            var json = {
                data: $scope.pages1.rows,
                type: 5 //5.工件分拣结果查询统计
            };
            commonService.post('stationSortingResult/export.do',json,{responseType:"arraybuffer"}).success(function (data, status, headers, config) {
                saveAs(new Blob([data], { type: type }), Date.now()+"_工件分拣结果查询列表.xlsx");
            });
        }
        $scope.getOptions = function () {
            return {
                fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: true,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                checkByClickRow: false,
                storage: false, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth: '20%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                fixedRightWidth: '15%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
                minColWidth: '20',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
                minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
                minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
            }
        }
        $scope.getItemStyle = function(item) {
            var style = {};
            // console.log("item",item);

            if (item == 5||item==8) {
                style.color = 'green'; // 根据条件设置背景颜色
            }else if (item ==-1) {
                style.color ='orange'; // 根据条件设置背景颜色
            }else {
                style.color ='red';
            }

            return style;
        };
        $scope.updateSortState = function () {
            var url = "/app/sorting/sortingResult/updateState.html";
            // alert("是否确认修改？");
            // console.log("id", id);

            var myDatatable = $('table.datatable').data('zui.datatable');
            var checksStatus = myDatatable.checks;

            if (checksStatus == null || checksStatus == undefined || checksStatus.checks.length == 0) {
                commonService.showErrorMes("请选择要更新的数据！");
                return;
            }
            commonService.open(url, checksStatus, 'updateSortStateCtrl', "lg", $scope.query);
        }
    }])
    .controller('updateSortStateCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$rootScope', '$timeout', function ($scope, commonService, $modalInstance, data, $rootScope, $timeout) {

        $scope.cancel = function () {
            $modalInstance.dismiss('cancel');
        };

        $scope.save = function () {
            // var url = "/sortingResults/initSortingResultData.do";
            var url = "sortingResults/updateSortState.do";
            var sort_state = $scope.sort_state;
            var id = data.checks
            var map = {
                "sort_state": sort_state,
                "ids": id
            }


            commonService.post(url,map).success(function (data, status, headers, config) {
                commonService.showMes("更新成功！")
                $modalInstance.close();
            });
        }
    }])

