package com.example.fitnesstracker.data.local

import androidx.room.TypeConverter
import com.example.fitnesstracker.model.ActivityType
import com.example.fitnesstracker.model.GoalPeriod
import com.example.fitnesstracker.model.GoalType

class Converters {
    @TypeConverter
    fun fromActivityType(value: ActivityType?): String? = value?.name

    @TypeConverter
    fun toActivityType(value: String?): ActivityType? = value?.let { ActivityType.valueOf(it) }

    @TypeConverter
    fun fromGoalType(value: GoalType): String = value.name

    @TypeConverter
    fun toGoalType(value: String): GoalType = GoalType.valueOf(value)

    @TypeConverter
    fun fromGoalPeriod(value: GoalPeriod): String = value.name

    @TypeConverter
    fun toGoalPeriod(value: String): GoalPeriod = GoalPeriod.valueOf(value)
}
