# Keep line numbers for clearer crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# exp4j expression evaluator
-keep class net.objecthunter.exp4j.** { *; }
-dontwarn org.slf4j.**

# MPAndroidChart
-keep class com.github.mikephil.charting.** { *; }

# ML Kit Text Recognition
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# Data models
-keep class com.yourcollege.graphgenerator.DataPoint { *; }
-keep class com.yourcollege.graphgenerator.EngineeringDataPoint { *; }

# PrismalAGSL Liquid Glass shaders
-keep class com.styropyr0.prismal.** { *; }
