angular.module('app')
	.controller('dicListCtrl', ['$scope', 'commonService', function($scope, commonService) {
		$scope.query = function() {
			var condition = $scope.queryCondition;
			var url = "dic/query.do";
			commonService.post(url, condition).success(function(data, status, headers, config) {
				$scope.page = data;
			});
			$scope.dicNext=null;
		};
		$scope.edit = function(id,flag) {
			var data={};
			data.id=id;
			data.flag=flag;
			var url = 'app/system/dic/edit.html';
			commonService.open(url, data, 'dicEditCtrl', '', $scope.queryAll);
		};
		$scope.queryAll = function() {
			$scope.query();
			$scope.queryNext();
		};
		$scope.next = function(dic) {
			$scope.dic = dic;
			$scope.queryNext();
		};
		$scope.queryNext = function() {
			if(!$scope.dic)
				return;
			var url = "dic/findNext.do";
			commonService.post(url, $scope.dic.id).success(function(data, status, headers, config) {
				$scope.dicNext = data;
			});
		};
		$scope.enabled = function(id,valid) {
			var d = {};
			d.id = id;
			d.valid = valid;
			commonService.post("dic/enabled.do", d).success(function(data, status, headers, config) {
				commonService.showMes("切换状态成功！");
				$scope.queryNext();
			});
		};
		$scope.addNext = function(dic) {
			$scope.dic = dic;
			var url = 'app/system/dic/edit.html';
			commonService.open(url, dic, 'dicEditCtrl', '', $scope.queryNext);
		};
		$scope.remove = function(id) {
			commonService.post("dic/getSubDic.do", id).success(function(data, status, headers, config) {
				console.log("data===",data);
				if(data>0){
					commonService.showErrorMes("当前数据字典被引用，请先删除子项！");
					return;
				}else{
					commonService.showConMes("你确定删除吗？", function() {
						var url = "dic/delete.do";
						commonService.post(url, id).success(function(data, status, headers, config) {
							$scope.queryAll();
							commonService.showMes("删除成功！");
						});
					});
				}
			});
			
		};
		$scope.query();
	}]).controller('dicEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function($scope, commonService, $modalInstance, data) {
		console.log("data=====",data);
		$scope.title="新增主数据字典";
		if(data.id) {
			if(data.flag!=undefined){
				if(data.flag==0){
					$scope.title="修改主数据字典";
				}else{
					$scope.title="修改子数据字典";
				}
			}else{
				$scope.title="新增子数据字典";
			}
		}
		$scope.load = function(id) {
			var url = "dic/get.do";
			commonService.post(url, id).success(function(data, status, headers, config) {
				$scope.dic = data;
			});
		};
		$scope.save = function() {
			var url = "dic/save.do";
			commonService.post(url, $scope.dic).success(function(data, status, headers, config) {
				$modalInstance.close(data);
				commonService.showMes("保存成功");
			});
		};
		$scope.cancel = function() {
			$modalInstance.dismiss('cancel');
		};
		if(data.id) {
			if(data.flag==undefined) {
				$scope.dic = {};
				$scope.dic.parent = data;
			} else {
				$scope.load(data.id);
			}
		}
	}]);