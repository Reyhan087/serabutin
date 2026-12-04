package com.aibot.serabutin.domain.rules

import com.aibot.serabutin.core.config.AppConfig
import com.aibot.serabutin.domain.model.User

object LevelRules {
    /** L3 tidak disimpan; dihitung saat ditampilkan. */
    fun displayLevel(user: User, cfg: AppConfig = AppConfig()): Int {
        if (user.level < 2) return user.level
        val avg = if (user.ratingCount == 0L) 0.0 else user.ratingSum.toDouble() / user.ratingCount
        return if (user.tasksCompleted >= cfg.l3MinTasks && avg >= cfg.l3MinRating) 3 else 2
    }

    fun canDoOnsite(user: User, cfg: AppConfig = AppConfig()): Boolean =
        user.level >= cfg.faceToFaceMinLevel
}
