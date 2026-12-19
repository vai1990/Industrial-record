package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val activeFactoryId: String = "",
    val activeFactoryName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Factory(
    @DocumentId val id: String = "",
    val name: String = "",
    val plantLocation: String = "",
    val joinCode: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FactoryInvite(
    @DocumentId val id: String = "",
    val factoryId: String = "",
    val factoryName: String = "",
    val ownerId: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FactoryMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = MemberRole.COLLEAGUE.name,
    val designation: String = "",
    val joinCode: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ElectricalAsset(
    @DocumentId val id: String = "",
    val assetCode: String = "",
    val name: String = "",
    val category: String = AssetCategory.MOTOR.name,
    val currentLocation: String = "",
    val status: String = AssetStatus.INSTALLED.name,
    val serialNumber: String = "",
    val specs: String = "",
    val lastFaultSummary: String = "",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FaultTicket(
    @DocumentId val id: String = "",
    val assetId: String = "",
    val assetCode: String = "",
    val assetName: String = "",
    val status: String = TicketStatus.REPORTED.name,
    val priority: String = TicketPriority.HIGH.name,
    val removedFromLocation: String = "",
    val faultDescription: String = "",
    val reportedByUid: String = "",
    val reportedByName: String = "",
    val vendorOrDestination: String = "",
    val workRequired: String = "",
    val expectedReturnDate: String = "",
    val dispatchDate: String = "",
    val repairNotes: String = "",
    val reinstalledLocation: String = "",
    val assignedToUid: String = "",
    val assignedToName: String = "",
    val repairCostInr: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AssetHistoryEvent(
    @DocumentId val id: String = "",
    val assetId: String = "",
    val assetCode: String = "",
    val assetName: String = "",
    val ticketId: String = "",
    val eventType: String = HistoryEventType.FAULT_REPORTED.name,
    val fromLocation: String = "",
    val toLocation: String = "",
    val summary: String = "",
    val expectedReturnDate: String = "",
    val performedByUid: String = "",
    val performedByName: String = "",
    val performedByRole: String = MemberRole.COLLEAGUE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class MemberRole(val marathiLabel: String) {
    LEAD("मुख्य इलेक्ट्रिशन"),
    COLLEAGUE("सहकारी");

    companion object {
        fun fromRaw(raw: String): MemberRole =
            entries.firstOrNull { it.name == raw } ?: COLLEAGUE
    }
}

enum class AssetCategory(val marathiLabel: String, val codePrefix: String) {
    MOTOR("मोटर", "MTR"),
    VFD("VFD / ड्राइव्ह", "VFD"),
    STARTER("स्टार्टर / कॉन्टॅक्टर", "STR"),
    SENSOR("सेन्सर", "SNS"),
    PLC("PLC / कंट्रोल कार्ड", "PLC"),
    PANEL("पॅनेल / MCB", "PNL"),
    PUMP("पंप", "PMP"),
    CABLE("केबल / वायरिंग", "CBL"),
    OTHER("इतर वस्तू", "EQP");

    companion object {
        fun fromRaw(raw: String): AssetCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class AssetStatus(val marathiLabel: String) {
    INSTALLED("चालू / बसवलेली"),
    FAULTY("खराब"),
    IN_REPAIR("दुरुस्तीस बाहेर"),
    STORE("स्टोअरमध्ये"),
    SCRAPPED("स्क्रॅप");

    companion object {
        fun fromRaw(raw: String): AssetStatus =
            entries.firstOrNull { it.name == raw } ?: INSTALLED
    }
}

enum class TicketStatus(val marathiLabel: String, val stepIndex: Int) {
    REPORTED("नवीन बिघाड", 0),
    SENT_FOR_REPAIR("दुरुस्तीस पाठवले", 1),
    IN_PROGRESS("काम सुरू", 2),
    READY_RETURN("दुरुस्त / आले", 3),
    REINSTALLED("पुन्हा बसवले", 4),
    CLOSED("पूर्ण", 5);

    companion object {
        fun fromRaw(raw: String): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: REPORTED
    }
}

enum class TicketPriority(val marathiLabel: String) {
    CRITICAL("तातडीचे"),
    HIGH("जास्त"),
    MEDIUM("मध्यम"),
    LOW("कमी");

    companion object {
        fun fromRaw(raw: String): TicketPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class HistoryEventType(val marathiLabel: String) {
    ASSET_ADDED("नवीन वस्तू नोंद"),
    FAULT_REPORTED("बिघाड नोंदवला"),
    SENT_FOR_REPAIR("दुरुस्तीस पाठवले"),
    REPAIR_UPDATED("दुरुस्ती माहिती अद्ययावत"),
    RETURNED("दुरुस्त होऊन परत आले"),
    MOVED_INSTALLED("नवीन ठिकाणी बसवले"),
    STORED("स्टोअरमध्ये ठेवले"),
    CLOSED("काम पूर्ण झाले"),
    SCRAPPED("स्क्रॅप घोषित");

    companion object {
        fun fromRaw(raw: String): HistoryEventType =
            entries.firstOrNull { it.name == raw } ?: REPAIR_UPDATED
    }
}

data class MemberActivityStats(
    val member: FactoryMember,
    val faultsReported: Int,
    val repairsHandled: Int,
    val totalActions: Int,
    val lastActionTime: Timestamp?,
)
