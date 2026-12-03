package com.example

import com.example.model.AppThemeMode
import com.example.model.FirestoreUserRole
import com.example.model.MarkEntryRow
import com.example.model.SubScreen
import com.example.model.UserRole
import com.example.security.DashboardRoute
import com.example.security.RbacPermission
import com.example.security.RoleManager
import com.example.util.SchoolDateUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun markEntryRow_computesBangladeshBoardGradesCorrectly() {
        fun row(marks: Int) = MarkEntryRow(
            studentId = "SHK-2026-001",
            nameBn = "আরিফ",
            roll = 1,
            obtainedMarks = marks
        )
        assertEquals("A+" to "৫.০০", row(85).let { it.grade to it.gpa })
        assertEquals("A" to "৪.০০", row(72).let { it.grade to it.gpa })
        assertEquals("A-" to "৩.৫০", row(64).let { it.grade to it.gpa })
        assertEquals("B" to "৩.০০", row(55).let { it.grade to it.gpa })
        assertEquals("C" to "২.০০", row(42).let { it.grade to it.gpa })
        assertEquals("D" to "১.০০", row(33).let { it.grade to it.gpa })
        assertEquals("F" to "০.০০", row(32).let { it.grade to it.gpa })
    }

    @Test
    fun bengaliDigitConversion_worksForReceiptAndIds() {
        assertEquals("২০২৬", SchoolDateUtil.toBnDigits("2026"))
        assertEquals("৳ ১২,৫০০", SchoolDateUtil.toBnDigits("৳ 12,500"))
    }

    @Test
    fun rbacRoleManager_distinguishesAdminTeacherAndStudent() {
        assertEquals(FirestoreUserRole.ADMIN, RoleManager.firestoreRoleFor(UserRole.SUPER_ADMIN))
        assertEquals(FirestoreUserRole.ADMIN, RoleManager.firestoreRoleFor(UserRole.PRINCIPAL))
        assertEquals(FirestoreUserRole.TEACHER, RoleManager.firestoreRoleFor(UserRole.TEACHER))
        assertEquals(FirestoreUserRole.STUDENT, RoleManager.firestoreRoleFor(UserRole.STUDENT))

        assertEquals(DashboardRoute.EXECUTIVE_DASHBOARD, RoleManager.dashboardRouteFor(UserRole.SUPER_ADMIN))
        assertEquals(DashboardRoute.TEACHER_DASHBOARD, RoleManager.dashboardRouteFor(UserRole.TEACHER))
        assertEquals(DashboardRoute.STUDENT_DASHBOARD, RoleManager.dashboardRouteFor(UserRole.STUDENT))

        assertTrue(RoleManager.hasPermission(UserRole.SUPER_ADMIN, RbacPermission.MANAGE_SETTINGS_RBAC, emptyMap()))
        assertTrue(RoleManager.hasPermission(UserRole.TEACHER, RbacPermission.ENTER_MARKS, emptyMap()))
        assertFalse(RoleManager.hasPermission(UserRole.TEACHER, RbacPermission.COLLECT_FEES, emptyMap()))
        assertTrue(RoleManager.hasPermission(UserRole.STUDENT, RbacPermission.VIEW_STUDENT_DASHBOARD, emptyMap()))
        assertTrue(RoleManager.hasPermission(UserRole.STUDENT, RbacPermission.VIEW_OWN_RESULTS, emptyMap()))
        assertFalse(RoleManager.hasPermission(UserRole.STUDENT, RbacPermission.MANAGE_SETTINGS_RBAC, emptyMap()))
        assertFalse(RoleManager.hasPermission(UserRole.STUDENT, RbacPermission.COLLECT_FEES, emptyMap()))
        assertFalse(RoleManager.hasPermission(UserRole.ACCOUNTANT, RbacPermission.MANAGE_TEACHERS, emptyMap()))
        assertTrue(RoleManager.hasPermission(UserRole.ACCOUNTANT, RbacPermission.COLLECT_FEES, emptyMap()))
        assertTrue(RoleManager.canOpenSubScreen(UserRole.SUPER_ADMIN, SubScreen.ABOUT))
        assertTrue(RoleManager.canOpenSubScreen(UserRole.TEACHER, SubScreen.ABOUT))
        assertTrue(RoleManager.canOpenSubScreen(UserRole.STUDENT, SubScreen.ABOUT))
    }

    @Test
    fun themeMode_resolvesSystemAndExplicitModes() {
        assertTrue(AppThemeMode.SYSTEM.resolveDark(systemDark = true))
        assertFalse(AppThemeMode.SYSTEM.resolveDark(systemDark = false))
        assertFalse(AppThemeMode.LIGHT.resolveDark(systemDark = true))
        assertTrue(AppThemeMode.DARK.resolveDark(systemDark = false))
    }
}
