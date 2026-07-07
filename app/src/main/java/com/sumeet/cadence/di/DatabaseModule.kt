package com.sumeet.cadence.di

import android.content.Context
import com.sumeet.cadence.data.local.CadenceDatabase
import com.sumeet.cadence.data.local.dao.ActivityLogDao
import com.sumeet.cadence.data.local.dao.AppUsageDao
import com.sumeet.cadence.data.local.dao.GoalDao
import com.sumeet.cadence.data.local.dao.RoutineBlockDao
import com.sumeet.cadence.data.local.dao.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CadenceDatabase =
        CadenceDatabase.getInstance(context)

    @Provides
    @Singleton
    fun provideRoutineBlockDao(db: CadenceDatabase): RoutineBlockDao = db.routineBlockDao()

    @Provides
    @Singleton
    fun provideTaskDao(db: CadenceDatabase): TaskDao = db.taskDao()

    @Provides
    @Singleton
    fun provideActivityLogDao(db: CadenceDatabase): ActivityLogDao = db.activityLogDao()

    @Provides
    @Singleton
    fun provideGoalDao(db: CadenceDatabase): GoalDao = db.goalDao()

    @Provides
    @Singleton
    fun provideAppUsageDao(db: CadenceDatabase): AppUsageDao = db.appUsageDao()
}
