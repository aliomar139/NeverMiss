package io.github.aliomar139.nevermiss.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.aliomar139.nevermiss.domain.model.AppPolicy
import io.github.aliomar139.nevermiss.domain.model.RecordingPolicy

@Entity(tableName = "app_policies")
data class AppPolicyEntity(
    @PrimaryKey
    val packageName: String,
    val appName: String,
    val policy: String, // "PERMANENT", "TEMPORARY", "IGNORE"
    val retentionDurationHours: Long = 168
) {
    fun toDomain(): AppPolicy {
        return AppPolicy(
            packageName = packageName,
            appName = appName,
            policy = RecordingPolicy.fromString(policy),
            retentionDurationHours = retentionDurationHours
        )
    }

    companion object {
        fun fromDomain(appPolicy: AppPolicy): AppPolicyEntity {
            return AppPolicyEntity(
                packageName = appPolicy.packageName,
                appName = appPolicy.appName,
                policy = appPolicy.policy.name,
                retentionDurationHours = appPolicy.retentionDurationHours
            )
        }
    }
}
