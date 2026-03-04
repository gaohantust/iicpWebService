angular.module('app')
    //首页控制器
    .controller('casingPartIndexCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$timeout', '$state','$compile', function ($scope, commonService, $modalInstance, data, $timeout, $state,$compile) {
        $scope.getPermissionsBoolean = true;
        //获取“是否拥有打码模块的访问权限
        $scope.getPermissions = function () {
            var url = "/stations/getPermissions.do";
            commonService.post(url).success(function (data, status, headers, config) {
                $scope.getPermissionsBoolean = data;
            });
        };
        $scope.getPermissions();
        /**
         * 缩略图
         * 5.5.3.2.返回套料图工件图片
         * 服务URL格式为：
         * http://localhost:9999/iicp/cloud/image/21/[套料图型号]/[工件顺序号]/[工件型号]
         * 获得套料图型号“J201224HG704A05-v2”中第3个工件，工件型号为“STC250E5-1-1-1”的图片的服务URL为：
         * http://localhost:9999/iicp/cloud/image/21/J201224HG704A05-v2/3/STC250E5-1-1-1
         * @type {string}
         */
        var store = window.sessionStorage;
        $scope.iicp_url = store.getItem("monitor_center_url");
        $scope.boo = store.roles.indexOf("matchingAdmin") !== -1 || store.roles.indexOf("matchingSupport") !== -1;
        $scope.casingPart_image_url = '/iicp/cloud/image/21/'
        $scope.casing_image_url = '/iicp/cloud/image/22/'
        console.log("data",data);
        $scope.steel = JSON.parse(data);
        //获取工件尺寸类型
        $scope.getPartSizeType = function () {
            var url = "partSizeType/getPartSizeType.do";
            commonService.post(url, "1").success(function (data, status, headers, config) {
                $scope.partSizeTypeArray = data;
                console.log("partSizeTypeArray", $scope.partSizeTypeArray)
            });
        }
        $scope.getPartSizeType();

        $timeout(function () {
            var image_path = $scope.iicp_url+$scope.casing_image_url+$scope.steel.casing_model+"?" + Date.now();
            commonService.showBigPic("casing_part_table" ,image_path);
        }, 200);

        $scope.getOptions = function () {
            return {
                fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: false,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                storage: false, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth: '34%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                fixedRightWidth: '14%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
                minColWidth: '30',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
                minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
                minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
            }
        }

        var is_first_flag = true;
        $scope.query = function () {
            var url = "drawing/casingPart/pageQuery.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            condition.filters.push({
                "property": "cp.casing_id",
                "operator": "eq",
                "type": 'String',
                "value": $scope.steel.id
            });
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                    $timeout(function () {
                        //是否第一次创建表格
                        if (is_first_flag) {
                            $('#casingPart_datatable table.datatable').datatable($scope.getOptions());
                            is_first_flag = false;
                        } else {
                            $('#casingPart_datatable table.datatable').datatable('load');
                        }
                        //是否显示滚动条
                        if ($scope.pages.length == 0) {
                            $('#casingPart_datatable .datatable>.scroll-wrapper').css('display', 'none');
                        }
                        //编译按钮,否则删除按钮失效
                        $compile($('#casingPart_datatable .controllbtn'))($scope);
                    }, 500, true);
            });
        };
/*        $scope.query = function () {
            var url = "drawing/casingPart/pageQuery.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            condition.filters.push({
                "property": "cp.casing_id",
                "operator": "eq",
                "type": 'String',
                "value": $scope.steel.id
            });
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                $timeout(function () {
                    for (var i = 0; i < $scope.pages.rows.length; i++) {
                        var image_path = $scope.iicp_url+$scope.casingPart_image_url+$scope.steel.casing_model+'/'+$scope.pages.rows[i].sort_number+'/'+$scope.pages.rows[i].part_model+"?" + Date.now();
                        commonService.showBigPic("casing_part_table" + i,image_path);
                    }
                }, 200);
            });

        }*/
        $scope.query();
        //关闭页面
        $scope.cancel = function () {
            $modalInstance.dismiss('cancel');
        };
        /**
         * 上方钢板图的收放显示
         * @type {boolean}
         */
        $scope.isShowCasing = true;
        $scope.changeIsShowCasing = function (isShowCasing) {
            $scope.isShowCasing = !isShowCasing;
            console.log("isShowCasing", $scope.isShowCasing);
        }

        $scope.viewCasingPartDetail = function(casingPart){
            casingPart = JSON.parse(casingPart)
            casingPart.casing_model = $scope.steel.casing_model;
            casingPart.image_path = $scope.iicp_url + $scope.casingPart_image_url + $scope.steel.casing_model + '/' + casingPart.sort_number + '/' + casingPart.part_model+"?"+Date.now();;
            var url = "app/drawing/casingPart/casingPartDetail.html";
            commonService.open(url,casingPart,'viewCasingPartDetailCtrl','lg',$scope.query)
        }

        /**
         * 配置特征点
         * @param casingPart
         */
        $scope.configureFeaturePoints = function (casingPart) {
            casingPart = JSON.parse(casingPart)
            casingPart.casing_model = $scope.steel.casing_model;
            var url = "app/sortingMatching/casingPartFeatures/configureFeaturePoints.html";
            commonService.open(url, casingPart, 'configureFeaturePointsCtrl', 'lg', $scope.query);
        }

        /**
         * 配置磁吸
         * @param casingPart
         */
        $scope.configureSucker = function (casingPart) {
            casingPart = JSON.parse(casingPart)
            if(casingPart.sucker_status==1  && casingPart.standard_sucker_status==1){
                commonService.showErrorMes("该套料图工件的标准工件还未成功配置端拾器，请先配置标准工件的端拾器，然后一键配置谎拾器刷新套料图工件的端拾器。")
            }else{
                casingPart.casing_model = $scope.steel.casing_model;
                var url = "app/sortingMatching/casingPartSucker/initConfigureSucker.html";
                commonService.open(url, casingPart, 'initConfigureSuckerCtrl', 'lg', $scope.query);
            }
        }
        //配置打码位置
        $scope.configCodings = function (casingPart) {
            casingPart = JSON.parse(casingPart)
            casingPart.casing_model = $scope.steel.casing_model;
            var url = "app/coding/casingPartCodings/casingPartCodings.html";
            commonService.open(url, casingPart, 'casingPartCodingsCtrl', 'lg', $scope.query);
        }
        $scope.viewCasingPic = function (dataUrl) {
            dataUrl += "?" + Date.now();
            let url = "app/drawing/casing/casingPic.html";
            commonService.open(url, dataUrl, 'casingPicViewCtrl', 'lg', $scope.query);
        }
    }])
    /**
     * 套料图信息查看页面
     */
    .controller('viewCasingPartDetailCtrl', ['$scope', 'commonService','data','$modalInstance','$timeout',function ($scope, commonService,  data,$modalInstance,$timeout){
       console.log("1212121212121212121")
        var store = window.sessionStorage;
        $scope.iicp_url = store.getItem("monitor_center_url");
        $scope.casingPart_image_url = '/iicp/cloud/image/21/'
        $scope.casing_image_url = '/iicp/cloud/image/22/'
        $scope.casingPart = data;
        console.log("$scope.casingPart",$scope.casingPart);
        $scope.drawingPic = function(){
            var image = new Image();
            image.src=$scope.casingPart.image_path;
            image.onload=function(){
                //图片的大小
                $scope.casingPart.imageHeight = image.height;
                $scope.casingPart.imageWidth = image.width;
                //外层div的大小
                var photoW = $("#image_div_id").width();
                var photoH = $("#image_div_id").height();
                //计算图片的缩放比例
                var zoomValH=photoH/$scope.casingPart.imageHeight;
                var zoomValW=photoW/$scope.casingPart.imageWidth ;
                var zoomVal=zoomValH<zoomValW?zoomValH:zoomValW;

                var imageNewW = $scope.casingPart.imageWidth*zoomVal;
                var imageNewH = $scope.casingPart.imageHeight*zoomVal;
                //设置图片样式
                $("#casing_part_detail_table").css("left",(photoW-imageNewW)/2);
                $("#casing_part_detail_table").css("top",(photoH-imageNewH)/2);
                $("#casing_part_detail_table").css("width",imageNewW);
                $("#casing_part_detail_table").css("height",imageNewH);
                $scope.$apply();
            }
        }

        $scope.initData = function () {
            $timeout(function () {
                commonService.showBigPic("casing_part_detail_table",$scope.casingPart.image_path);
            }, 200);
            $scope.drawingPic();

            var url = "drawing/casingPart/initCasingPartDetail.do";
            commonService.post(url, $scope.casingPart.id).success(function (data, status, headers, config) {
                $scope.casingPartDetail = data;
            });
        }
        $scope.initData();
        $scope.isSelectCore = true;
        $scope.isSelectSucker = false;
        $scope.isSelectFeature = false;
        $scope.isSelectCoding = false;
        $scope.showCheck = function(data){
            if(data == "isSelectCore"){
                $scope.isSelectCore = !$scope.isSelectCore;
            }else if(data == "isSelectSucker"){
                $scope.isSelectSucker = !$scope.isSelectSucker;
            }else if(data == "isSelectFeature"){
                $scope.isSelectFeature = !$scope.isSelectFeature;
            }else if(data == "isSelectCoding"){
                $scope.isSelectCoding = !$scope.isSelectCoding;
            }
        }

        //查看工件信息界面
        $scope.showImage = function(){
            var urlTemp = "";
            if($scope.isSelectCore){
                urlTemp += "1";
            }else{
                urlTemp += "0";
            }
            if($scope.isSelectFeature){
                urlTemp += "1";
            }else{
                urlTemp += "0";
            }
            if($scope.isSelectSucker){
                urlTemp += "1";
            }else{
                urlTemp += "0";
            }
            if($scope.isSelectCoding){
                urlTemp += "1";
            }else{
                urlTemp += "0";
            }
            //TODO 待修改图片来源
            //http://localhost:9999/iicp/cloud/image/41/[套料图型号]/[工件顺序号]/[是否显示重心][是否显示抓取点][是否显示特征点][是否显示打码位置]
            // 是否显示项值为1表示“显示”，0表示“不显示”
            var data = $scope.iicp_url+"/iicp/cloud/image/43/"+$scope.casingPart.casing_model+'/'+urlTemp+'_'+$scope.casingPart.sort_number+"?"+Date.now();
            var url="app/drawing/standardParts/standardPartsView.html";
            commonService.open(url, data, 'standardPartsViewCtrl', 'lg', $scope.query);
        }

        //关闭页面
        $scope.cancel = function () {
            $modalInstance.dismiss('cancel');
        };
    }])

