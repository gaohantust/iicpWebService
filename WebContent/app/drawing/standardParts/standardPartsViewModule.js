angular.module('app')
    .controller('standardPartsViewCtrl', ['$scope', 'commonService', '$modalInstance', 'data','$timeout','Upload', function($scope, commonService, $modalInstance, data,$timeout,Upload) {
        $scope.showPic = {};
        $scope.showIndexPic = function(){
            //加载图片
            $timeout(function(){
                document.getElementById("cur_pic").src= data;
                $scope.drawingPic();
            },150)

            $timeout(function () {
                commonService.showBigPic("part_view_table",data);
            }, 200);
        }
        

        $scope.showIndexPic();
        $scope.drawingPic = function(){
            var image = new Image();
            image.src=data;
            image.onload=function(){
                //图片的大小
                $scope.showPic.imageHeight = image.height;
                $scope.showPic.imageWidth = image.width;
                //外层div的大小
                var photoW = $("#image_div_id2").width();
                var photoH = $("#image_div_id2").height();
                //计算图片的缩放比例
                var zoomValH=photoH/$scope.showPic.imageHeight;
                var zoomValW=photoW/$scope.showPic.imageWidth ;
                var zoomVal=zoomValH<zoomValW?zoomValH:zoomValW;

                var imageNewW = $scope.showPic.imageWidth*zoomVal;
                var imageNewH = $scope.showPic.imageHeight*zoomVal;

                //设置图片样式
                $("#imageId2").css("left",(photoW-imageNewW)/2);
                $("#imageId2").css("top",(photoH-imageNewH)/2);
                $("#cur_pic").css("width",imageNewW);
                $("#cur_pic").css("height",imageNewH);
                $scope.$apply();
            }
        }
        //关闭
        $scope.cancel = function() {
            $modalInstance.dismiss('cancel');
        };

    }])