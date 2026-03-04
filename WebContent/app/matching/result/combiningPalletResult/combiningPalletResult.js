angular.module('app')
    .controller('combiningPalletResultCtrl',['$scope', 'commonService', '$timeout','$compile','$stateParams', function ($scope, commonService,$timeout,$compile,$stateParams) {
        $scope.getOptions = function(){
            return {
                fixedHeader:true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: false,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                checkByClickRow: false,
                storage:false, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth:'20%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                fixedRightWidth:'20%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
                minColWidth:'60',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth:'60',   //数字，默认为200    左侧所有固定列的最小宽度
                minFixedRightWidth:'60',  //数字，默认为200    右侧所有固定列的最小宽度
                minFlexAreaWidth:'120' //数字，默认为200    中间可变区域最小宽度
            }
        }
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
            $stateParams.task_no = "";
            $stateParams.station_no3 = "";
            $stateParams.task_status = "";
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        };
        var is_first_flag = true;
        $scope.query = function () {
            // 每次查询时，清空行选中数据
            var myDatatable = $('table.datatable').data('zui.datatable');
            if(myDatatable && myDatatable.checks){
                myDatatable.checks.checks = [];
            }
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
                commonService.showErrorMes("开始时间不能大于结束时间！");
                return;
            }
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
            if($scope.e_date && !$scope.e_time){
                commonService.showErrorMes("请输入结束时间！");
                return;
            }
            commonService.post("matchingPalletResult/combiningPalletResult.do", condition).success(function (data, status, headers, config) {
                $scope.palletResults = data;
                console.log("$scope.palletResults", $scope.palletResults);
                $timeout(function(){
                    for (var i = 0; i < $scope.palletResults.rows.length; i++) {
                        $scope.palletResults.rows[i].imgPath = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/11/" + $scope.palletResults.rows[i].part_model + "?" + Date.now();

                        /*
                                                commonService.showBigPic("matching_table"+i,window.sessionStorage.getItem("monitor_center_url")+"/iicp/cloud/image/11/"+$scope.palletResults.rows[i].part_model+"?"+Date.now());
                        */
                    }
                },200);
                /* debugger;*/
                $timeout(function(){
                    //是否第一次创建表格
                    if(is_first_flag){
                        $('table.datatable').datatable($scope.getOptions());
                        is_first_flag = false;
                        //根据窗口动态设置表格高度
                        var h = document.documentElement.clientHeight;
                        $('.datatable').css({'max-height':(h-231)+'px'});
                    }else{
                        $('table.datatable').datatable('load');
                    }
                    //是否显示滚动条
                    if ($scope.palletResults.length == 0) {
                        $('#combiningPallet .datatable>.scroll-wrapper').css('display', 'none');
                    }
                    //编译按钮,否则删除按钮失效
                    $compile($('#combiningPallet .controllbtn'))($scope);
                },500,true);
                //是否显示滚动条
            });
        };
        $scope.viewMatchingPic = function (dataUrl) {
            let url = "app/drawing/casing/casingPic.html";
            commonService.open(url, dataUrl, 'casingPicViewCtrl', 'lg', $scope.query);
        };
        $scope.queryStationName = function () {
            commonService.post("matchingPalletResult/queryStationName.do").success(function (data, status, headers, config) {
                $scope.stations = data;
                console.log(" $scope.stations", $scope.stations);
            });
        };
        $scope.query();
        $scope.queryStationName();
        //$scope.queryMatchingStatus();
    }]);
