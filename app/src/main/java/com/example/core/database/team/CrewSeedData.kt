package com.example.core.database.team

import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object CrewSeedData {
    private fun isoDateOffset(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun starterCrew(now: Long): List<CrewMemberEntity> = listOf(
        CrewMemberEntity(
            id = "crew_01",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            name = "Ramesh Halwai",
            phone = "+91 98230 11223",
            role = "Cook",
            payType = "Full-Day",
            defaultRate = 2200.0,
            isActive = true,
            notes = "Head Bengali & North Indian Maharaj"
        ),
        CrewMemberEntity(
            id = "crew_02",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            name = "Sujit Mondal",
            phone = "+91 98301 55412",
            role = "Team Leader",
            payType = "Full-Day",
            defaultRate = 1800.0,
            isActive = true,
            notes = "Handles banquet floor & seating turnaround"
        ),
        CrewMemberEntity(
            id = "crew_03",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            name = "Bapi Das",
            phone = "+91 97482 33219",
            role = "Waiter",
            payType = "Full-Day",
            defaultRate = 850.0,
            isActive = true,
            notes = "Uniformed VIP buffet service"
        ),
        CrewMemberEntity(
            id = "crew_04",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            name = "Arjun Karmakar",
            phone = "+91 96741 88901",
            role = "Helper",
            payType = "Full-Day",
            defaultRate = 650.0,
            isActive = true,
            notes = "Loading, utensils & pandal prep"
        ),
        CrewMemberEntity(
            id = "crew_05",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            name = "Manoj Yadav",
            phone = "+91 99031 74125",
            role = "Driver",
            payType = "Full-Day",
            defaultRate = 1200.0,
            isActive = true,
            notes = "Pickup van & tempo traveller license"
        ),
        CrewMemberEntity(
            id = "crew_06",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            name = "Prakash Roy",
            phone = "+91 98744 60218",
            role = "Sound Tech",
            payType = "Full-Day",
            defaultRate = 1600.0,
            isActive = true,
            notes = "PA mixer, truss lights & DG load balance"
        ),
        CrewMemberEntity(
            id = "crew_07",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            name = "Dipak Saha",
            phone = "+91 94331 20987",
            role = "Decorator",
            payType = "Full-Day",
            defaultRate = 1500.0,
            isActive = true,
            notes = "Mandap draping & floral stage setup"
        )
    )

    fun starterAssignments(now: Long): List<CrewAssignmentEntity> {
        val today = isoDateOffset(0)
        return listOf(
            CrewAssignmentEntity(
                id = "asg_01",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = SeedData.OWNER_BUSINESS_ID,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                eventId = SeedData.EVENT_WEDDING_ID,
                crewMemberId = "crew_02",
                shiftDate = today,
                startTime = "09:00",
                endTime = "23:00",
                reportingLocation = "Main Gate • Rajwada Lawns",
                dutyRole = "Team Leader",
                isTeamLeader = true,
                status = "Confirmed",
                agreedPay = 1800.0,
                advancePaid = 500.0,
                notes = "Coordinate catering, decor & evening reception flow"
            ),
            CrewAssignmentEntity(
                id = "asg_02",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = SeedData.OWNER_BUSINESS_ID,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                eventId = SeedData.EVENT_WEDDING_ID,
                crewMemberId = "crew_01",
                shiftDate = today,
                startTime = "08:00",
                endTime = "22:30",
                reportingLocation = "Service Kitchen",
                dutyRole = "Cook",
                isTeamLeader = false,
                status = "Present",
                agreedPay = 2200.0,
                advancePaid = 800.0,
                notes = "Jain veg counter ready by 6:30 PM"
            ),
            CrewAssignmentEntity(
                id = "asg_03",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = SeedData.OWNER_BUSINESS_ID,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                eventId = SeedData.EVENT_WEDDING_ID,
                crewMemberId = "crew_03",
                shiftDate = today,
                startTime = "16:00",
                endTime = "23:30",
                reportingLocation = "Banquet Hall Entry",
                dutyRole = "Waiter",
                isTeamLeader = false,
                status = "Assigned",
                agreedPay = 850.0,
                advancePaid = 0.0,
                notes = "Bring white gloves & black trousers"
            )
        )
    }
}
