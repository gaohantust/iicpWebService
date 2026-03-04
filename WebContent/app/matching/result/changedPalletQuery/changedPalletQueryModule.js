angular.module('app')
    .controller('changedPalletCtrl', ['$scope','commonService', '$timeout', '$stateParams','$window', '$rootScope', '$compile','$state','$location', function ($scope, commonService, $timeout, $stateParams, $window,$rootScope, $compile, $state,$location) {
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
            $scope.station_no = "";
            $stateParams.pallet_no = "";
            $stateParams.ccs_pallet_no = "";
            $stateParams.pallet_position_id = "";
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        };
        $scope.query = function () {
            var url = "matching/result/print/getPrintPalletParts.do";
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
            if($scope.e_date && !$scope.e_time){
                commonService.showErrorMes("请输入结束时间！");
                return;
            }
            if($scope.station_no){
                condition.filters.push({"property":"station_no","operator":"eq","type":'String',"value":$scope.station_no});
            }
            if($scope.pallet_no){
                condition.filters.push({"property":"pallet_no","operator":"eq","type":'String',"value":$scope.pallet_no});
            }
            if($scope.ccs_pallet_no){
                condition.filters.push({"property":"ccs_pallet_no","operator":"eq","type":'String',"value":$scope.ccs_pallet_no});
            }
            if($scope.pallet_position_id){
                condition.filters.push({"property":"pallet_position_id","operator":"eq","type":'String',"value":$scope.pallet_position_id});
            }
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                console.log(" $scope.pages", $scope.pages);
            });
        };
        $scope.query();

        //预览界面
        $scope.look = function (pallet_no) {
            //打开窗口
            var url = 'app/matching/result/changedPalletQuery/print.html';

            var href = window.location.href;
            console.log("href",href);
            href = href.substring(0, href.indexOf("#"));
            console.log("href",href);
            window.open(href + '#matching/result/print.html?palletNo='+pallet_no,'_blank');
        };
        /**
         * 加载树形查询工位结构
         */
        $scope.initStationTree = function () {
            var url = "sortingResults/initStationTree2.do";
            commonService.post(url).success(function (data, status, headers, config) {
                $scope.stationTree = data;
                console.log($scope.stationTree);
            });

        }
        $scope.initStationTree();
        // -------  重新打印
        $scope.updatePress=function (pallet_id,pallet_position_id,station_no){
            $scope.arr = {};
            $scope.arr.palletNo = pallet_id;
            $scope.arr.palletPositionNo = pallet_position_id;
            $scope.arr.stationNo = station_no;
            commonService.showConMes("是否确认重新打印托盘编号"+pallet_id+"的数据？",function (){
                var url = "matching/result/print/printPalletParts.do";
                commonService.post(url, $scope.arr).success(function (data, status, headers, config) {
                    // 目前拿的是response中的code和message
                    var data = data;
                    cosole.log(data);
                });
            })
        };

    }]).controller('lookZGCtrl', ['$scope', 'commonService','$interval', '$rootScope', '$timeout', '$state', '$stateParams', function ($scope, commonService,$interval, $rootScope, $timeout, $state, $stateParams) {

    $scope.palletNoParam = $stateParams.palletNo;

    // 查询界面相关数据获取
    $scope.queryRelative = function () {
        var url = "matching/result/print/getRelativedData.do";
        commonService.post(url,  $scope.palletNoParam).success(function (data, status, headers, config) {
            $scope.relativedData = data.data;
            $scope.relativedDataZG = data.data[0];
            console.log("$scope.relativedData--------------",$scope.relativedData);
            $scope.history = data.number[0];
            console.log("$scope.history--------------",$scope.history);
            $scope.makeStr();
            $scope.creatqrcode($scope.qrCodeContent);
            $timeout(function(){
                var href = window.location.href;
                href = href.substring(0, href.indexOf("#")-1);
                href = href + ":9999/iicp/cloud/image/11/";
                for (var i = 0; i < $scope.relativedData.length; i++) {
                    commonService.showBigPic("template_part_table"+i,href+$scope.relativedData[i].part_model+"?"+Date.now());
                }
            },200);
        })
    };

    // 获取二维码内容。遍历第3）步获取二维码内容，-----------------------------开始--------------------------------------------
    $scope.makeStr = function () {
        // 获取中控托盘编号和托盘位置编号
        $scope.qrCodeContent = '';

        // 检查 $scope.history.ccs_pallet_no 的值
        if ($scope.history.ccs_pallet_no !== undefined && $scope.history.ccs_pallet_no !== null) {
            $scope.qrCodeContent += $scope.history.ccs_pallet_no;
        }

        // 检查 $scope.history.pallet_position_id 的值
        if ($scope.history.pallet_position_id !== undefined && $scope.history.pallet_position_id !== null) {
            // 如果 $scope.qrCodeContent 不为空，则添加斜杠作为分隔符
            if ($scope.qrCodeContent !== '') {
                $scope.qrCodeContent += '\\';
            }
            $scope.qrCodeContent += $scope.history.pallet_position_id;
        }
        if ($scope.relativedData.length > 0) {
            if ($scope.qrCodeContent !== '') {
                $scope.qrCodeContent += '\\';
            }
            $scope.relativedData.forEach((item, index) => {
                // 获取每个工件的相关信息
                const part_model = item.part_model; // 工件型号
                const palletized_qty = item.palletized_qty; // 工件型号数量
                const process_route = item.process_route; // 工件的工艺路线

                // 检查工件信息的值，若为空则使用空字符串替代
                const part_model_value = part_model ? part_model : '';
                const part_model_qty_value = palletized_qty ? palletized_qty : '';
                const process_route_value = process_route ? process_route : '';

                // 将工件信息拼接到二维码内容中
                //$scope.qrCodeContent += `${part_model_value}\\${part_model_qty_value}\\${process_route_value}`;
                if (part_model_value != "") {
                    $scope.qrCodeContent += `${part_model_value}`;
                }
                if (part_model_qty_value != "") {
                    $scope.qrCodeContent += `\\${part_model_qty_value}`;
                }
                if (process_route_value != "") {
                    $scope.qrCodeContent += `\\${process_route_value}`;
                }
                // 在每个工件后添加分隔符
                if (index !== $scope.relativedData.length - 1) {
                    $scope.qrCodeContent += '\\';
                }
            });
        }
    };
    // 获取二维码内容。遍历第3）步获取二维码内容，------------------------------结束-------------------------------------------

    // --------------------------------生成二维码的相关步骤-start----------------------------------------------

    $scope.creatqrcode = function (text, logo, background) {
        // 二维码生成参数
        var text = text || '无工件信息'
        var size = 60;
        var colorDark = "#000000";
        var margin = 9
        var background = background || "#ffffff";
        var logo = logo || "";
        $("#qrcodeimg").css({width:size+"px",height:size+"px"})
        new AwesomeQR.AwesomeQR({
            text: text, // 内容
            size: size, // 二维码大小
            margin: margin, // 二维码白边大小
            colorDark:colorDark, // 二维码颜色
            colorLight: "rgba(159,255,255,0)", // 二维码背景颜色
            logoImage : logo, // 二维码中间logo
            logoScale : 0.3, // 二维码中间logo大小
            logoCornerRadius : 0, // 二维码中间logo圆角
        }).draw().then((dataURL) => {
            $scope.history.img = dataURL;
            $scope.$apply();
        }).catch((err) => {
            console.error(err);
        });
    };
    $scope.queryRelative();

}]);
