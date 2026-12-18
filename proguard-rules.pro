# 青历 R8 精简规则
# 清单里声明的组件不能被裁掉或改名
-keep class com.qingli.calendar.MainActivity { *; }
-keep class com.qingli.calendar.WidgetProvider { *; }
-keep class com.qingli.calendar.WidgetConfigActivity { *; }
-dontwarn android.**
