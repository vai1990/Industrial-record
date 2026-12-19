package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AssetCategory
import com.example.data.model.AssetHistoryEvent
import com.example.data.model.AssetStatus
import com.example.data.model.ElectricalAsset
import com.example.data.model.Factory
import com.example.data.model.FactoryMember
import com.example.data.model.FaultTicket
import com.example.data.model.HistoryEventType
import com.example.data.model.MemberActivityStats
import com.example.data.model.MemberRole
import com.example.data.model.TicketPriority
import com.example.data.model.TicketStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.ElectroTrackRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: ElectroTrackRepository,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String?,
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _manualFactoryId = MutableStateFlow<String?>(null)

    private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$tag error", rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("userProfile", "वापरकर्ता प्रोफाइल लोड करता आले नाही.")

    val factories: StateFlow<UiState<List<Factory>>> =
        repository.observeMyFactories(currentUserId)
            .toUiState("factories", "फॅक्टरी यादी लोड करता आली नाही.")

    val activeFactory: StateFlow<Factory?> = combine(
        factories,
        userProfile,
        _manualFactoryId,
    ) { factoriesState, profileState, manualId ->
        val list = (factoriesState as? UiState.Success)?.data.orEmpty()
        val preferredId = manualId ?: (profileState as? UiState.Success)?.data?.activeFactoryId
        list.firstOrNull { it.id == preferredId } ?: list.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
    )

    val assets: StateFlow<UiState<List<ElectricalAsset>>> = activeFactory
        .flatMapLatest { factory ->
            if (factory == null) flowOf(emptyList())
            else repository.observeAssets(factory.id)
        }
        .toUiState("assets", "वस्तूंची यादी लोड करता आली नाही.")

    val tickets: StateFlow<UiState<List<FaultTicket>>> = activeFactory
        .flatMapLatest { factory ->
            if (factory == null) flowOf(emptyList())
            else repository.observeTickets(factory.id)
        }
        .toUiState("tickets", "बिघाड नोंदी लोड करता आल्या नाहीत.")

    val history: StateFlow<UiState<List<AssetHistoryEvent>>> = activeFactory
        .flatMapLatest { factory ->
            if (factory == null) flowOf(emptyList())
            else repository.observeHistory(factory.id)
        }
        .toUiState("history", "इतिहास लोड करता आला नाही.")

    val members: StateFlow<UiState<List<FactoryMember>>> = activeFactory
        .flatMapLatest { factory ->
            if (factory == null) flowOf(emptyList())
            else repository.observeMembers(factory.id)
        }
        .toUiState("members", "सहकारी यादी लोड करता आली नाही.")

    val currentMember: StateFlow<FactoryMember?> = members.map { state ->
        (state as? UiState.Success)?.data?.firstOrNull { it.userId == currentUserId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
    )

    val currentUserDisplayName: String
        get() = currentMember.value?.displayName?.ifBlank { null }
            ?: (userProfile.value as? UiState.Success)?.data?.displayName?.ifBlank { null }
            ?: initialDisplayName.ifBlank { "इलेक्ट्रिशन" }

    val currentUserRole: MemberRole
        get() = MemberRole.fromRaw(currentMember.value?.role ?: MemberRole.COLLEAGUE.name)

    val memberActivityStats: StateFlow<List<MemberActivityStats>> = combine(
        members,
        tickets,
        history,
    ) { membersState, ticketsState, historyState ->
        val memberList = (membersState as? UiState.Success)?.data.orEmpty()
        val ticketList = (ticketsState as? UiState.Success)?.data.orEmpty()
        val historyList = (historyState as? UiState.Success)?.data.orEmpty()
        memberList.map { member ->
            val reportedCount = ticketList.count { it.reportedByUid == member.userId }
            val memberEvents = historyList.filter { it.performedByUid == member.userId }
            val repairCount = memberEvents.count {
                it.eventType == HistoryEventType.SENT_FOR_REPAIR.name ||
                    it.eventType == HistoryEventType.REPAIR_UPDATED.name ||
                    it.eventType == HistoryEventType.RETURNED.name ||
                    it.eventType == HistoryEventType.MOVED_INSTALLED.name ||
                    it.eventType == HistoryEventType.CLOSED.name
            }
            MemberActivityStats(
                member = member,
                faultsReported = reportedCount,
                repairsHandled = repairCount,
                totalActions = memberEvents.size,
                lastActionTime = memberEvents.maxByOrNull { it.createdAt?.seconds ?: 0L }?.createdAt,
            )
        }.sortedByDescending { it.totalActions }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    init {
        viewModelScope.launch {
            repository.upsertUserProfile(
                displayName = initialDisplayName.ifBlank { "इलेक्ट्रिशन" },
                email = initialEmail,
            )
        }
    }

    fun selectFactory(factory: Factory) {
        _manualFactoryId.value = factory.id
        viewModelScope.launch {
            repository.setActiveFactory(factory.id, factory.name)
        }
    }

    fun createFactory(
        factoryName: String,
        plantLocation: String,
        displayName: String,
        designation: String,
        onSuccess: (Factory) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createFactory(
                factoryName = factoryName,
                plantLocation = plantLocation,
                creatorDisplayName = displayName.ifBlank { currentUserDisplayName },
                designation = designation,
            )
            _isBusy.value = false
            result.onSuccess { factory ->
                _manualFactoryId.value = factory.id
                _messages.tryEmit("फॅक्टरी तयार झाली! जॉईन कोड: ${factory.joinCode}")
                onSuccess(factory)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "फॅक्टरी तयार करता आली नाही.")
            }
        }
    }

    fun joinFactory(
        joinCode: String,
        displayName: String,
        designation: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.joinFactoryByCode(
                rawCode = joinCode,
                displayName = displayName.ifBlank { currentUserDisplayName },
                designation = designation,
            )
            _isBusy.value = false
            result.onSuccess { invite ->
                _manualFactoryId.value = invite.factoryId
                _messages.tryEmit("${invite.factoryName} मध्ये यशस्वीरित्या सामील झालात!")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "कोडद्वारे सामील होता आले नाही.")
            }
        }
    }

    fun addAsset(
        assetCode: String,
        name: String,
        category: AssetCategory,
        currentLocation: String,
        status: AssetStatus,
        serialNumber: String,
        specs: String,
        onSuccess: (String) -> Unit = {},
    ) {
        val factory = activeFactory.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addAsset(
                factoryId = factory.id,
                assetCode = assetCode,
                name = name,
                category = category,
                currentLocation = currentLocation,
                status = status,
                serialNumber = serialNumber,
                specs = specs,
                performerName = currentUserDisplayName,
                performerRole = currentUserRole,
            )
            _isBusy.value = false
            result.onSuccess { id ->
                _messages.tryEmit("नवीन वस्तू यशस्वीरित्या जोडली.")
                onSuccess(id)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "वस्तू जोडता आली नाही.")
            }
        }
    }

    fun moveAsset(
        asset: ElectricalAsset,
        newLocation: String,
        newStatus: AssetStatus,
        note: String,
        onSuccess: () -> Unit = {},
    ) {
        val factory = activeFactory.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.moveOrUpdateAssetLocation(
                factoryId = factory.id,
                asset = asset,
                newLocation = newLocation,
                newStatus = newStatus,
                summaryNote = note,
                performerName = currentUserDisplayName,
                performerRole = currentUserRole,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("वस्तूचे स्थान व इतिहास अद्ययावत झाला.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "स्थान बदलता आले नाही.")
            }
        }
    }

    fun deleteAsset(assetId: String, onSuccess: () -> Unit = {}) {
        val factory = activeFactory.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAsset(factory.id, assetId)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("वस्तू हटवली.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "फक्त मुख्य इलेक्ट्रिशन वस्तू हटवू शकतात.")
            }
        }
    }

    fun reportFault(
        asset: ElectricalAsset,
        removedFromLocation: String,
        faultDescription: String,
        priority: TicketPriority,
        onSuccess: (String) -> Unit = {},
    ) {
        val factory = activeFactory.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.reportFault(
                factoryId = factory.id,
                asset = asset,
                removedFromLocation = removedFromLocation,
                faultDescription = faultDescription,
                priority = priority,
                reporterName = currentUserDisplayName,
                reporterRole = currentUserRole,
            )
            _isBusy.value = false
            result.onSuccess { ticketId ->
                _messages.tryEmit("बिघाडाची नोंद झाली! टीमला त्वरित दिसेल.")
                onSuccess(ticketId)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "बिघाड नोंदवता आला नाही.")
            }
        }
    }

    fun quickAddAssetAndReportFault(
        assetCode: String,
        assetName: String,
        category: AssetCategory,
        location: String,
        faultDescription: String,
        priority: TicketPriority,
        onSuccess: () -> Unit = {},
    ) {
        val factory = activeFactory.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val addRes = repository.addAsset(
                factoryId = factory.id,
                assetCode = assetCode,
                name = assetName,
                category = category,
                currentLocation = location,
                status = AssetStatus.FAULTY,
                serialNumber = "",
                specs = "",
                performerName = currentUserDisplayName,
                performerRole = currentUserRole,
            )
            addRes.onSuccess { assetId ->
                val newAsset = ElectricalAsset(
                    id = assetId,
                    assetCode = assetCode.trim().uppercase(),
                    name = assetName.trim(),
                    category = category.name,
                    currentLocation = location.trim(),
                    status = AssetStatus.FAULTY.name,
                )
                val ticketRes = repository.reportFault(
                    factoryId = factory.id,
                    asset = newAsset,
                    removedFromLocation = location,
                    faultDescription = faultDescription,
                    priority = priority,
                    reporterName = currentUserDisplayName,
                    reporterRole = currentUserRole,
                )
                _isBusy.value = false
                ticketRes.onSuccess {
                    _messages.tryEmit("नवीन वस्तू आणि बिघाडाची नोंद यशस्वी!")
                    onSuccess()
                }.onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "बिघाड नोंदवता आला नाही.")
                }
            }.onFailure { err ->
                _isBusy.value = false
                _messages.tryEmit(err.localizedMessage ?: "वस्तू जोडता आली नाही.")
            }
        }
    }

    fun updateRepairDetails(
        ticket: FaultTicket,
        newStatus: TicketStatus,
        vendorOrDestination: String,
        workRequired: String,
        dispatchDate: String,
        expectedReturnDate: String,
        repairCostInr: Long,
        repairNotes: String,
        onSuccess: () -> Unit = {},
    ) {
        val factory = activeFactory.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateTicketRepairDetails(
                factoryId = factory.id,
                ticket = ticket,
                newStatus = newStatus,
                vendorOrDestination = vendorOrDestination,
                workRequired = workRequired,
                dispatchDate = dispatchDate,
                expectedReturnDate = expectedReturnDate,
                repairCostInr = repairCostInr,
                repairNotes = repairNotes,
                performerName = currentUserDisplayName,
                performerRole = currentUserRole,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("दुरुस्तीची माहिती व इतिहास जतन झाला.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "माहिती जतन करता आली नाही.")
            }
        }
    }

    fun reinstallFromTicket(
        ticket: FaultTicket,
        reinstalledLocation: String,
        sendToStore: Boolean,
        closeTicket: Boolean,
        finalNote: String,
        onSuccess: () -> Unit = {},
    ) {
        val factory = activeFactory.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.reinstallFromTicket(
                factoryId = factory.id,
                ticket = ticket,
                reinstalledLocation = reinstalledLocation,
                sendToStore = sendToStore,
                closeTicket = closeTicket,
                finalNote = finalNote,
                performerName = currentUserDisplayName,
                performerRole = currentUserRole,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("वस्तूचे नवीन स्थान आणि इतिहास अद्ययावत झाला!")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "अद्यतन करता आले नाही.")
            }
        }
    }

    private companion object {
        const val TAG = "ElectroTrackVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
