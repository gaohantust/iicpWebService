angular.module('app')
	.controller('standardPartsSuckerCtrl', ['$rootScope','$scope','$modalInstance', 'commonService','$timeout','$stateParams','$rootScope','$compile','$state','data',function($rootScope,$scope,$modalInstance, commonService, $timeout,$stateParams,$rootScope,$compile,$state,data) {
		$scope.standardPart = data;
		$scope.queryChildTtpe = function (sub_sucker_id){
			var url ="/standardPartSucker/queryChildType.do";
			var sucker_type;
			commonService.post(url,sub_sucker_id).success(function (data,status,headers,config){
				sucker_type=data;
				if (sucker_type === 2 || sucker_type === 3){
					$scope.isShowScrew=true;
				}else{
					$scope.isShowScrew=false;
				}
			})
		}
		if (data.sucker_type === 2 || data.sucker_type === 3){
			$scope.isShowScrew=true;
		}else {
			$scope.isShowScrew=false;
		}
		$scope.initData = function(){
			var url = "standardPartSucker/getSuckers.do";
			commonService.post(url,$scope.standardPart.id).success(function(data, status, headers, config) {
				$scope.standardPartSuckers = data;
				console.log("$scope.standardPartSuckers",$scope.standardPartSuckers);
				if($scope.standardPartSuckers!=null && $scope.standardPartSuckers.length > 0){
					$scope.cur_standardPartSucker = $scope.standardPartSuckers[0].sucker_info;
					$scope.sorting_strategy = $scope.standardPartSuckers[0].sorting_strategy;//分拣策略
					$scope.change($scope.cur_standardPartSucker,false);
					if($scope.cur_standardPartSucker[0].sucker_type === 9){
						var sub_sucker_id = $scope.cur_standardPartSucker[0].sub_sucker_id;
						if (sub_sucker_id !==null && sub_sucker_id !==""){
							$scope.queryChildTtpe(sub_sucker_id);
						}
					}
				}
			})
		}
		$scope.initData();

		//切换吸盘
		$scope.changeSucker=function(sucker){
			if($scope.cur_standardPartSucker.station_no != sucker.station_no){
				if(12==$scope.sorting_strategy){// 联抓多工件多次抓取多次码放
					console.log("sucker1",sucker)
					$scope.change(sucker.sucker_info,true);
				}else{
					commonService.showConMes("切换吸盘配置会重置配置，是否确定要切换吸盘类型吗？", function() {
						console.log("sucker1",sucker)
						$scope.change(sucker.sucker_info,true);
					});
				}
			}
		}

		$scope.change=function(standardPartSucker,isApply){
			$scope.cur_standardPartSucker = standardPartSucker;
			console.log("$scope.cur_standardPartSucker22",$scope.cur_standardPartSucker)
			console.log("isApply",isApply);
			if($scope.cur_standardPartSucker[0].sucker_type === 9){
				var sub_sucker_id = $scope.cur_standardPartSucker[0].sub_sucker_id;
				if (sub_sucker_id !==null && sub_sucker_id !==""){
					$scope.queryChildTtpe(sub_sucker_id);
				}
			}else {
				if ($scope.cur_standardPartSucker[0].sucker_type === 2 || $scope.cur_standardPartSucker[0].sucker_type === 3){
					$scope.isShowScrew=true;
				}else {
					$scope.isShowScrew=false;
				}
			}
			if(isApply){
				$scope.$apply();
			}
		}

		//关闭
		$scope.cancel = function() {
			$modalInstance.dismiss('cancel');
		};


	}])
