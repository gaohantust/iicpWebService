angular.module('serviceModule')
	.factory('authService', ["$http",'$rootScope','$timeout',function($http, $rootScope,$timeout) {
		var store = window.sessionStorage;
		return {
			loadData:function(){
				if($rootScope.auths == null || $rootScope.auths.length == 0) {
					$rootScope.auths=[];
					var list = store.getItem("authorityList");
					list = list.split(",");
					for(var i = 0; i < list.length; i++) {
						$rootScope.auths.push(list[i]);
					}
				}
				if($rootScope.cur_user == null) {
					var str = store.getItem("currentUser");
					$rootScope.cur_user = JSON.parse(str);
				}
				if($rootScope.roles == null) {
					var str = store.getItem("roles");
					$rootScope.roles = JSON.parse(str);
				}
			},
			isHasAuth:function(key){
				for(var i=0;i<$rootScope.auths.length;i++){
					if($rootScope.auths[i]==key){
						return true;
					}
				}
				return false;
			},
			isHasRole:function(key){
				for(var i=0;i<$rootScope.roles.length;i++){
					if($rootScope.roles[i]==key){
						return true;
					}
				}
				return false;
			}
		};
	}
	]);