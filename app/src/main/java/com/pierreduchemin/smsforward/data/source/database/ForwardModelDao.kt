package com.pierreduchemin.smsforward.data.source.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

/**
 * Data Access Object for the tasks table.
 */
@Dao
interface ForwardModelDao {

    @Query("SELECT * FROM ForwardModel")
    fun observeForwardModels(): LiveData<List<ForwardModel>>

    @Query("SELECT * FROM ForwardModel")
    fun getForwardModels(): List<ForwardModel>

    @Query(
        "SELECT COUNT(*) FROM ForwardModel " +
                "WHERE `vfrom` = :from AND `vto` = :to " +
                "AND (" +
                ":filterBySubscription = 0 " +
                "OR :sourceSubscriptionId IS NULL " +
                "OR sourceSubscriptionId IS NULL " +
                "OR sourceSubscriptionId IS :sourceSubscriptionId" +
                ")"
    )
    fun countSameForwardModel(
        from: String,
        to: String,
        sourceSubscriptionId: Int?,
        filterBySubscription: Boolean,
    ): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertForwardModel(forwardModel: ForwardModel): Long

    @Update
    fun updateForwardModel(forwardModel: ForwardModel)

    @Query("DELETE FROM ForwardModel WHERE id = :id")
    fun deleteForwardModelById(id: Long): Int
}
