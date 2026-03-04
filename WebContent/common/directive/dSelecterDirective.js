/**
 * 自动检索指令
 * AT：2017-02-28 02:56:34
 * BY：TONGLZ
 */
angular.module('directiveModule').directive('dSelecter', ['$compile', '$parse', 'selectQuery', function($compile, $parse, selectQuery) {
	return {
		restrict: 'A',
		link: function(scope, element, attrs) {
			var tagName = element[0].tagName;
			var dModel = attrs.dModel;
			var config = {};
			if(tagName === 'SELECT') {}
			// 处理input
			if(tagName === 'INPUT') {
				var $element = $(element);
				var table = attrs.dSelecter;
				var filterMap = new Map();
				//
				if(!attrs.dSelecterValidate) {
					var filterData = {};
					filterData.property = "valid";
					filterData.operator = "eq";
					filterData.type = "boolean";
					filterData.value = true;
					filterMap.put(filterData.property + filterData.operator, filterData);
				}
				var orderBy = "";
				if(attrs.dSelecterOrderby) {
					orderBy = " order by " + attrs.dSelecterOrderby;
				}
				if(attrs.dSelecterFilter) {
					var filter = eval(attrs.dSelecterFilter);
					angular.forEach(filter, function(f) {
						scope.$watch(f.filterModel, function(newVal) {
							var filterData = {};
							filterData.property = f.filterName;
							filterData.operator = f.operator;
							var type = "Object";
							if(f.type)
								type = f.type;
							filterData.type = type;
							filterData.value = newVal;
							filterMap.put(f.filterName + f.operator, filterData);
							toSelect2();
						});
					});
				}
				var selectFn = null;
				if(attrs.dSelecterCallback) {
					selectFn = $parse(attrs.dSelecterCallback);
				}
				var toSelect2 = function() {
					var filters = filterMap.getData();
					var url = "selectQuery.do";
					if(attrs.dSelecterUrl) {
						url = attrs.dSelecterUrl;
					}
					var format = ['code', 'name'];
					if(attrs.dSelecterFormat) {
						format = attrs.dSelecterFormat;
					}
					config = selectQuery['query'](table, filters, url, format, orderBy);
					if(attrs.dSelecterData){
						delete config.ajax;
						config.data=scope[attrs.dSelecterData];
						config.minimumResultsForSearch=-1;
					}
					if(attrs.placeholder) {
						config['placeholder'] = attrs.placeholder;
					}
					if(attrs.dSelecterClear) {
						config['allowClear'] = attrs.dSelecterClear == 'true';
					}
					if(attrs.dSelecterMultiple) {
						config.multiple = attrs.dSelecterMultiple == 'true';
					}
					$element.select2(config);
					var dModelData = scope.$eval(dModel);
					$element.select2('data', dModelData);
				};
				// 动态生成select2
				scope.$watch('dSelecter', function() {
					toSelect2();
				}, true);
				var history = [];
				var hisSetter = null;
				if(attrs.dSelecterHis) {
					var hisGetter = $parse(attrs.dSelecterHis);
					hisSetter = hisGetter.assign;
				}
				scope.$watch(attrs.ngReadonly, function(newVal) {
					if(!newVal) {
						element.removeAttr("readonly");
						element.removeAttr("disabled");
					} else {
						element.attr("disabled", "disabled");
					}
					toSelect2();
				});
				// view - model
				$element.on('change', function() {
					scope.$apply(function() {
						var getter = $parse(dModel);
						var setter = getter.assign;
						if(hisSetter != null) {
							var lastData = scope.$eval(dModel);
							history.push(lastData);
							hisSetter(scope, history);
						}
						var data = $element.select2('data');
						setter(scope, data);
						if(selectFn != null)
							selectFn(scope);
					});
				});
				// model - view
				scope.$watch(dModel, function(newVal) {
					if(typeof newVal == "undefined")
						return;
					$element.select2('data', newVal);
					var getter = $parse(attrs.ngModel);
					var setter = getter.assign;
					if(newVal !== null)
						setter(scope, newVal.id);
					else
						setter(scope, '');
				}, true);
			}
		}
	};
}]).factory('selectQuery', ['$timeout', 'commonService', '$parse', function($timeout, commonService, $parse) {
	return {
		query: function(table, filter, dataUrl, format, orderBy) {
			format = eval(format);
			var codeFn = $parse(format[0]);
			var nameFn = null;
			if(format.length > 1)
				nameFn = $parse(format[1]);
			var config = {
				allowClear: true,
				placeholder: '请选择...',
				minimumInputLength: 0,
				maximumInputLength: 30,
				ajax: {
					url: dataUrl,
					dataType: 'json',
					quietMillis: 300,
					delay: 200,
					type: 'post',
					data: function(term) {
						return JSON.stringify({
							'query': term,
							'table': table,
							'filter': filter,
							'orderBy': orderBy
						});
					},
					results: function(data, page) {
						return { results: data };
					}
				},
				formatResult: function(data) {
					var code = codeFn(data);
					var itemFmt = "<div style='display:inline;'>" + code + "</div>";
					if(nameFn != null) {
						var name = nameFn(data);
						itemFmt += "<div style='float:right;display:inline'><strong>" + name + "</strong></div>";
					}
					return itemFmt;
				},
				formatSelection: function(data) {
					var code = codeFn(data);
					var ret = code;
					if(nameFn != null) {
						var name = nameFn(data);
						ret += "-" + name;
					}
					return ret;
				}
			};
			return config;
		}
	};
}]);