package com.example.security

import com.example.model.FirestoreUserRole
import com.example.model.MainTab
import com.example.model.SubScreen
import com.example.model.UserRole

/**
 * Role-Based Access Control (RBAC) permissions for the Bangladesh School Management App.
 * Distinguishes Admin, Teacher, and Student capabilities and drives role-specific dashboards.
 */
enum class RbacPermission(val labelBn: String) {
    VIEW_EXECUTIVE_DASHBOARD("অ্যাডমিন ড্যাশবোর্ড"),
    VIEW_TEACHER_DASHBOARD("শিক্ষক ড্যাশবোর্ড"),
    VIEW_STUDENT_DASHBOARD("শিক্ষার্থী ড্যাশবোর্ড"),
    MANAGE_ADMISSIONS("ভর্তি ও অনুমোদন"),
    VIEW_ALL_STUDENTS("সকল শিক্ষার্থী তালিকা"),
    VIEW_ASSIGNED_STUDENTS("নির্ধারিত শিক্ষার্থী"),
    VIEW_OWN_PROFILE("নিজস্ব প্রোফাইল"),
    VIEW_OWN_RESULTS("নিজস্ব ফলাফল"),
    VIEW_OWN_FEES("নিজস্ব বেতন ও রসিদ"),
    TAKE_STUDENT_ATTENDANCE("শিক্ষার্থী হাজিরা"),
    MANAGE_TEACHER_ATTENDANCE("শিক্ষক হাজিরা"),
    COLLECT_FEES("বেতন আদায় ও রসিদ"),
    CONFIGURE_FEES("ফি কাঠামো সেটআপ"),
    VIEW_FINANCIAL_REPORTS("আর্থিক ও বকেয়া রিপোর্ট"),
    MANAGE_TEACHERS("শিক্ষক ব্যবস্থাপনা ও অ্যাকাউন্ট"),
    MANAGE_CLASSES_ROUTINE("শ্রেণি, শাখা ও রুটিন"),
    ENTER_MARKS("নম্বর এন্ট্রি"),
    PUBLISH_RESULTS("ফলাফল প্রকাশ ও মার্কশিট"),
    BUILD_QUESTION_PAPERS("প্রশ্নপত্র ও উত্তরপত্র"),
    ISSUE_CERTIFICATES("প্রত্যয়নপত্র ও সনদ"),
    SEND_NOTICES_SMS("নোটিশ ও এসএমএস"),
    MANAGE_SETTINGS_RBAC("প্রতিষ্ঠান সেটিংস ও অনুমতি"),
    VIEW_REPORTS_EXPORT("সকল রিপোর্ট ও এক্সপোর্ট")
}

enum class DashboardRoute {
    EXECUTIVE_DASHBOARD,
    FINANCE_DASHBOARD,
    TEACHER_DASHBOARD,
    STUDENT_DASHBOARD
}

object RoleManager {
    // Canonical RBAC role constants
    const val ROLE_SUPER_ADMIN = "SUPER_ADMIN"
    const val ROLE_PRINCIPAL = "PRINCIPAL"
    const val ROLE_OFFICE_ADMIN = "OFFICE_ADMIN"
    const val ROLE_ACCOUNTANT = "ACCOUNTANT"
    const val ROLE_TEACHER = "TEACHER"
    const val ROLE_CUSTOM_STAFF = "CUSTOM_STAFF"
    const val ROLE_STUDENT = "STUDENT"

    private val rolePermissions: Map<UserRole, Set<RbacPermission>> = mapOf(
        UserRole.SUPER_ADMIN to RbacPermission.entries.toSet(),
        UserRole.PRINCIPAL to setOf(
            RbacPermission.VIEW_EXECUTIVE_DASHBOARD,
            RbacPermission.MANAGE_ADMISSIONS,
            RbacPermission.VIEW_ALL_STUDENTS,
            RbacPermission.TAKE_STUDENT_ATTENDANCE,
            RbacPermission.MANAGE_TEACHER_ATTENDANCE,
            RbacPermission.VIEW_FINANCIAL_REPORTS,
            RbacPermission.MANAGE_TEACHERS,
            RbacPermission.MANAGE_CLASSES_ROUTINE,
            RbacPermission.ENTER_MARKS,
            RbacPermission.PUBLISH_RESULTS,
            RbacPermission.BUILD_QUESTION_PAPERS,
            RbacPermission.ISSUE_CERTIFICATES,
            RbacPermission.SEND_NOTICES_SMS,
            RbacPermission.VIEW_REPORTS_EXPORT
        ),
        UserRole.OFFICE to setOf(
            RbacPermission.VIEW_EXECUTIVE_DASHBOARD,
            RbacPermission.MANAGE_ADMISSIONS,
            RbacPermission.VIEW_ALL_STUDENTS,
            RbacPermission.TAKE_STUDENT_ATTENDANCE,
            RbacPermission.COLLECT_FEES,
            RbacPermission.VIEW_FINANCIAL_REPORTS,
            RbacPermission.ISSUE_CERTIFICATES,
            RbacPermission.SEND_NOTICES_SMS
        ),
        UserRole.ACCOUNTANT to setOf(
            RbacPermission.VIEW_EXECUTIVE_DASHBOARD,
            RbacPermission.VIEW_ALL_STUDENTS,
            RbacPermission.COLLECT_FEES,
            RbacPermission.CONFIGURE_FEES,
            RbacPermission.VIEW_FINANCIAL_REPORTS,
            RbacPermission.VIEW_REPORTS_EXPORT
        ),
        UserRole.TEACHER to setOf(
            RbacPermission.VIEW_TEACHER_DASHBOARD,
            RbacPermission.VIEW_ASSIGNED_STUDENTS,
            RbacPermission.TAKE_STUDENT_ATTENDANCE,
            RbacPermission.ENTER_MARKS,
            RbacPermission.BUILD_QUESTION_PAPERS
        ),
        UserRole.CUSTOM_STAFF to setOf(
            RbacPermission.VIEW_EXECUTIVE_DASHBOARD,
            RbacPermission.VIEW_ALL_STUDENTS,
            RbacPermission.TAKE_STUDENT_ATTENDANCE,
            RbacPermission.ENTER_MARKS,
            RbacPermission.ISSUE_CERTIFICATES,
            RbacPermission.SEND_NOTICES_SMS
        ),
        UserRole.STUDENT to setOf(
            RbacPermission.VIEW_STUDENT_DASHBOARD,
            RbacPermission.VIEW_OWN_PROFILE,
            RbacPermission.VIEW_OWN_RESULTS,
            RbacPermission.VIEW_OWN_FEES
        )
    )

    fun firestoreRoleFor(role: UserRole): FirestoreUserRole = when (role) {
        UserRole.TEACHER -> FirestoreUserRole.TEACHER
        UserRole.STUDENT -> FirestoreUserRole.STUDENT
        else -> FirestoreUserRole.ADMIN
    }

    fun roleConstantFor(role: UserRole): String = when (role) {
        UserRole.SUPER_ADMIN -> ROLE_SUPER_ADMIN
        UserRole.PRINCIPAL -> ROLE_PRINCIPAL
        UserRole.OFFICE -> ROLE_OFFICE_ADMIN
        UserRole.ACCOUNTANT -> ROLE_ACCOUNTANT
        UserRole.TEACHER -> ROLE_TEACHER
        UserRole.CUSTOM_STAFF -> ROLE_CUSTOM_STAFF
        UserRole.STUDENT -> ROLE_STUDENT
    }

    fun fromRoleConstant(code: String): UserRole = when (code.uppercase()) {
        ROLE_SUPER_ADMIN, "ADMIN" -> UserRole.SUPER_ADMIN
        ROLE_PRINCIPAL -> UserRole.PRINCIPAL
        ROLE_OFFICE_ADMIN -> UserRole.OFFICE
        ROLE_ACCOUNTANT -> UserRole.ACCOUNTANT
        ROLE_TEACHER -> UserRole.TEACHER
        ROLE_STUDENT -> UserRole.STUDENT
        else -> UserRole.CUSTOM_STAFF
    }

    fun hasPermission(
        role: UserRole,
        permission: RbacPermission,
        customOverrides: Map<String, Boolean> = emptyMap()
    ): Boolean {
        if (role == UserRole.CUSTOM_STAFF && customOverrides.containsKey(permission.labelBn)) {
            return customOverrides[permission.labelBn] == true
        }
        return rolePermissions[role]?.contains(permission) == true
    }

    fun dashboardRouteFor(role: UserRole): DashboardRoute = when (role) {
        UserRole.TEACHER -> DashboardRoute.TEACHER_DASHBOARD
        UserRole.ACCOUNTANT -> DashboardRoute.FINANCE_DASHBOARD
        UserRole.STUDENT -> DashboardRoute.STUDENT_DASHBOARD
        else -> DashboardRoute.EXECUTIVE_DASHBOARD
    }

    fun allowedTabsFor(role: UserRole): List<MainTab> = when (role) {
        UserRole.TEACHER -> listOf(
            MainTab.DASHBOARD,
            MainTab.ATTENDANCE,
            MainTab.MARKS,
            MainTab.QUESTIONS,
            MainTab.MORE
        )
        UserRole.ACCOUNTANT -> listOf(
            MainTab.DASHBOARD,
            MainTab.FEES,
            MainTab.STUDENTS,
            MainTab.MORE
        )
        UserRole.PRINCIPAL -> listOf(
            MainTab.DASHBOARD,
            MainTab.STUDENTS,
            MainTab.ATTENDANCE,
            MainTab.MORE
        )
        UserRole.STUDENT -> listOf(
            MainTab.DASHBOARD,
            MainTab.MORE
        )
        else -> listOf(
            MainTab.DASHBOARD,
            MainTab.STUDENTS,
            MainTab.ATTENDANCE,
            MainTab.FEES,
            MainTab.MORE
        )
    }

    fun canOpenSubScreen(role: UserRole, screen: SubScreen, customOverrides: Map<String, Boolean> = emptyMap()): Boolean {
        if (role == UserRole.STUDENT) {
            return screen in setOf(
                SubScreen.NONE,
                SubScreen.CLASS_ROUTINE,
                SubScreen.RESULT_PUBLICATION,
                SubScreen.NOTICE_SMS,
                SubScreen.STUDENT_PROFILE,
                SubScreen.SYNC_QUEUE,
                SubScreen.ABOUT
            )
        }
        return when (screen) {
            SubScreen.NONE, SubScreen.SYNC_QUEUE, SubScreen.NOTICE_SMS, SubScreen.CLASS_ROUTINE, SubScreen.ABOUT -> true
            SubScreen.ADMISSION_WIZARD -> hasPermission(role, RbacPermission.MANAGE_ADMISSIONS, customOverrides)
            SubScreen.STUDENT_PROFILE -> hasPermission(role, RbacPermission.VIEW_ALL_STUDENTS, customOverrides) ||
                hasPermission(role, RbacPermission.VIEW_ASSIGNED_STUDENTS, customOverrides)
            SubScreen.TEACHER_MANAGEMENT -> hasPermission(role, RbacPermission.MANAGE_TEACHERS, customOverrides)
            SubScreen.MARKS_ENTRY -> hasPermission(role, RbacPermission.ENTER_MARKS, customOverrides)
            SubScreen.RESULT_PUBLICATION -> hasPermission(role, RbacPermission.PUBLISH_RESULTS, customOverrides)
            SubScreen.QUESTION_PAPER -> hasPermission(role, RbacPermission.BUILD_QUESTION_PAPERS, customOverrides)
            SubScreen.CERTIFICATE_GENERATOR -> hasPermission(role, RbacPermission.ISSUE_CERTIFICATES, customOverrides)
            SubScreen.REPORTS_HUB -> hasPermission(role, RbacPermission.VIEW_REPORTS_EXPORT, customOverrides)
            SubScreen.SETTINGS_PERMISSIONS -> hasPermission(role, RbacPermission.MANAGE_SETTINGS_RBAC, customOverrides)
        }
    }

    fun summaryBadgesFor(role: UserRole): List<String> =
        (rolePermissions[role] ?: emptySet()).take(4).map { it.labelBn }
}
