package com.aibot.serabutin.core.navigation

/** Nama rute layar. */
object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val COMPLETE_PROFILE = "complete_profile"
    const val MAIN = "main"            // berisi bottom bar

    // Tab di bottom bar
    const val HOME = "home"            // S-06 Beranda Tugas
    const val MY_TASKS = "my_tasks"    // S-09 Tugas Saya
    const val WALLET = "wallet"        // S-14 Dompet
    const val PROFILE = "profile"

    const val TASK_DETAIL = "task/{taskId}"   // S-07
    const val POST_TASK = "post_task"         // S-16
    const val APPLICANTS = "applicants/{taskId}" // S-17

    fun taskDetail(taskId: String) = "task/$taskId"
    fun applicants(taskId: String) = "applicants/$taskId"
    const val SAFE_MODE = "safe_mode/{taskId}" // S-11
    const val ADMIN_HOME = "admin"            // S-21
}
