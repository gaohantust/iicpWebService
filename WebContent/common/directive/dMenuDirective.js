angular.module("directiveModule")
	.directive("dMenu", ['$state',function($state) {
		return {
			restrict: 'AE',
			scope: {  
	            dModel: '='
	        }, 
	        templateUrl: "common/template/menu.html",
	        link: function(scope, element, attr, ngModel) {
	        	scope.include = function(path,obj) {
	    			return $state.includes(path);
	    		};
	        }
		}
	}]);