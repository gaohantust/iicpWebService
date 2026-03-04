angular.module('app')
    .controller('standardPartsInfoCtrl', ['$scope', 'commonService', '$modalInstance', 'data','$timeout','Upload', function($scope, commonService, $modalInstance, data,$timeout,Upload) {
        $scope.standardPart = data;
        $scope.isSelectCore = true;
        $scope.isSelectSucker = false;
        $scope.isSelectFeature = false;
        $scope.isSelectCoding = false;
        $scope.iicp_url = window.sessionStorage.getItem("monitor_center_url");
        //获取工件信息
        $scope.getStandardPartsInfo = function() {
            var url = "standardParts/getStandardPartsInfo.do";
            commonService.post(url,$scope.standardPart.id).success(function(data, status, headers, config) {
                $scope.standardPart = data;
                $scope.standardPart.image_path = $scope.iicp_url+"/iicp/cloud/image/11/"+$scope.standardPart.part_model+"?"+Date.now();
                $scope.drawingPic();
            });
        };

        $scope.drawingPic = function(){
            var image = new Image();
            image.src=$scope.standardPart.image_path;
            image.onload=function(){
                //图片的大小
                $scope.standardPart.imageHeight = image.height;
                $scope.standardPart.imageWidth = image.width;
                //外层div的大小
                var photoW = $("#image_div_id").width();
                var photoH = $("#image_div_id").height();
                //计算图片的缩放比例
                var zoomValH=photoH/$scope.standardPart.imageHeight;
                var zoomValW=photoW/$scope.standardPart.imageWidth ;
                var zoomVal=zoomValH<zoomValW?zoomValH:zoomValW;

                var imageNewW = $scope.standardPart.imageWidth*zoomVal;
                var imageNewH = $scope.standardPart.imageHeight*zoomVal;

                //设置图片样式
                $("#imageId").css("left",(photoW-imageNewW)/2);
                $("#imageId").css("top",(photoH-imageNewH)/2);
                $("#imageId").css("width",imageNewW);
                $("#imageId").css("height",imageNewH);
                $scope.$apply();
            }
        }

        $scope.getStandardPartsInfo();

        //关闭
        $scope.cancel = function() {
            $modalInstance.close('');
        };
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
            if($scope.isSelectSucker){
                urlTemp += "1";
            }else{
                urlTemp += "0";
            }
            if($scope.isSelectFeature){
                urlTemp += "1";
            }else{
                urlTemp += "0";
            }
            if($scope.isSelectCoding){
                urlTemp += "1";
            }else{
                urlTemp += "0";
            }
            var data = $scope.iicp_url+"/iicp/cloud/image/31/"+$scope.standardPart.part_model+"/"+urlTemp+"?"+Date.now();
            var url="app/drawing/standardParts/standardPartsView.html";
            commonService.open(url, data, 'standardPartsViewCtrl', 'lg', $scope.query);
        }

    }])