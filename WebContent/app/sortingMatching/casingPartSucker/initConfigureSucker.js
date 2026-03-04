angular.module('app')
    .controller('initConfigureSuckerCtrl', ['$scope', 'commonService', '$modalInstance', 'data','$timeout','Upload', function($scope, commonService, $modalInstance, data,$timeout,Upload) {

        var store = window.sessionStorage;
        $scope.casingPart = data;
        $scope.iicp_url = store.getItem("monitor_center_url");
        $scope.casingPart_image_url = '/iicp/cloud/image/21/'
        $scope.casingPart = data;//套料图工件信息
        //通电的颜色
        $scope.electricity = "blue";
        //断电的颜色
        $scope.noElectricity = "#808080";

        //(1)根据工件id，从“套料图工件配置端拾器表”中，查询该工件配置的端拾器信息。
        $scope.getCasingPartSucker = function(){
            console.log("进入了ctr......................")
            var url = "sortingMatching/casingPartSucker/getCasingPartSucker.do";
            commonService.post(url,$scope.casingPart.id).success(function(data, status, headers, config) {
                $scope.casingPartSuckerInfoArr = data;
                console.log("casingPartSuckerInfoArr",data);
                if( data!=null && data.length > 0){
                    var suckerInfo = data[0].sucker_info;
                    $scope.change(suckerInfo,false);
                }
                console.log("data[0].sucker_info[0].sucker_type",data[0].sucker_info[0].sucker_type)
                var type = data[0].sucker_info[0].sucker_type
                if (type === 3 || type === 2){//为2或3则显示
                    $scope.isShowScrew = true;
                }else {
                    if (type === 9){//为9则需要查询子端拾器
                        var id = data[0].sucker_info[0].sub_sucker_id.toString().split(",")[0];
                        //console.log("子端拾器id为",id)
                        $scope.getSuckerType(id);
                    }else {
                        $scope.isShowScrew = false;
                    }
                }

            });
        }
        $scope.getSuckerType=function (sucker_id){
            var url2 = "sortingMatching/casingPartSucker/getSuckerType.do";
            commonService.post(url2,sucker_id).success(function(obj, status, headers, config) {
                //console.log("obj-----------",obj)
                let type = obj.toString();
                //console.log("type",type)
                if (type === "3" || type === "2"){
                    //console.log("显示")
                    $scope.isShowScrew = true;
                }else {
                    //console.log("不显示")
                    $scope.isShowScrew = false;
                }
            });
        }
        $scope.getCasingPartSucker();
        //切换吸盘
        $scope.changeSucker=function(sucker){
            if($scope.casingPartSuckerInfo.id !== sucker.id){
                commonService.showConMes("切换吸盘配置会重置配置，是否确定要切换吸盘类型吗？", function() {
                    $scope.change(sucker,true);
                });
            }
        }

        $scope.change=function(sucker,isApply){
            $scope.casingPartSuckerInfo = sucker[0];
            console.log("sucker",sucker);
            if (sucker.length>1){
                $scope.casingPartSuckerInfo1 = sucker[1];//双桁架连台磁吸
            }

            if(isApply){
                $scope.$apply();
            }
        }

        //关闭
        $scope.cancel = function() {
            $modalInstance.close('');
        };
    }]);
