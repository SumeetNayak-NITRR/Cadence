package com.sumeet.cadence.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.sumeet.cadence.data.local.entity.ActivityLogEntity
import com.sumeet.cadence.util.todayDateKey
import dagger.hilt.android.EntryPointAccessors
import java.util.UUID

class WidgetActionReceiver : ActionCallback {
    
    companion object {
        val BlockIdKey = ActionParameters.Key<String>("block_id")
    }

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val blockId = parameters[BlockIdKey] ?: return
        
        // Use Hilt EntryPoint to get DB instance
        val entryPoint = EntryPointAccessors.fromApplication(
            context,
            CadenceWidget.WidgetEntryPoint::class.java
        )
        val db = entryPoint.database()
        val activityLogDao = db.activityLogDao()
        val dateKey = todayDateKey()

        // Create log entry to mark as done
        val log = ActivityLogEntity(
            id = UUID.randomUUID().toString(),
            blockId = blockId,
            status = "done",
            dateKey = dateKey,
            completedAt = System.currentTimeMillis(),
            durationMin = 0,
            userId = null // Will be synced to cloud later by SyncManager if applicable
        )
        
        activityLogDao.upsert(log)

        // Force widget update to reflect changes
        CadenceWidget().updateAll(context)
    }
}
