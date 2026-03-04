angular.module("directiveModule").directive("dDate", [function() {
    return {
        restrict: 'A',
        require: "^ngModel",
        link: function(scope, element, attr, ngModel) {
            element = angular.element(element);
            element.attr("readonly", "readonly");
            var type = attr.dDate;
            if (type == "") {
                type = 'date';
            }
            type = type.toLowerCase();
            var option = {
                language: "zh-CN",
                autoclose: 1
            };
            var fmt = "yyyy-MM-dd";
            var pfmt = "yyyy-mm-dd";
            if (type == 'datetime') {
                fmt = "yyyy-MM-dd HH:mm";
                pfmt = "yyyy-mm-dd hh:ii";
                option.format = pfmt;
            } else {
                option.format = pfmt;
                option.weekStart = 1;
                option.todayBtn = 1;
                option.todayHighlight = 1;
                option.startView = 2;
                option.minView = 2;
                option.forceParse = 0;
            }
            element[0].onfocus = showPicker;
            element.bind("click",
            function() {
                showPicker();
            });
            var isCreated=false;
            function showPicker() {
            	isCreated=true;
                $(element).datetimepicker(option).on('changeDate',
                function(event) {
                    var date = event.date;
                    var d=new Date();
                    d.setFullYear(date.getUTCFullYear());
                    d.setMonth(date.getUTCMonth());
                    d.setDate(date.getUTCDate());
                    d.setHours(date.getUTCHours());
                    d.setMinutes(date.getUTCMinutes());
                    d.setSeconds(date.getUTCSeconds());
                    d.setMilliseconds(date.getUTCMilliseconds());
                    if ('date' == type) {
                        d.setHours(0, 0, 0, 0);
                    }
                    scope.$apply(ngModel.$setViewValue(d));
                    event.stopPropagation();
                    return false;
                }).datetimepicker('show');
            };
            Date.prototype.Format = function(fmt) { //author: meizz
                var o = {
                    "M+": this.getMonth() + 1,
                    //月份
                    "d+": this.getDate(),
                    //日
                    "H+": this.getHours(),
                    //小时
                    "m+": this.getMinutes(),
                    //分
                    "s+": this.getSeconds(),
                    //秒
                    "q+": Math.floor((this.getMonth() + 3) / 3),
                    //季度
                    "S": this.getMilliseconds() //毫秒
                };
                if (/(y+)/.test(fmt)) fmt = fmt.replace(RegExp.$1, (this.getFullYear() + "").substr(4 - RegExp.$1.length));
                for (var k in o) if (new RegExp("(" + k + ")").test(fmt)) fmt = fmt.replace(RegExp.$1, (RegExp.$1.length == 1) ? (o[k]) : (("00" + o[k]).substr(("" + o[k]).length)));
                return fmt;
            };
            ngModel.$formatters.push(function(date) {
                if (date == null || date == '') return "";
                if (date != null) {
                    if (typeof(date) == 'string') {
                        date = date.replace(/-/g, "/");
                        date = date.replace("T", " ");
                        date = date.replace(".000+08:00", "");
                        date = new Date(date);
                    }
                    var stringDate = date.Format(fmt);
                    return stringDate;
                }
            });
            scope.$watch(attr.ngModel,function(newValue){
            	//if(!newValue&&isCreated){
            	if(isCreated){
            		$(element).datetimepicker('update');
            		//$(element).datetimepicker('setDate',null);
            	}
            	
            });
        }
    };
}]);