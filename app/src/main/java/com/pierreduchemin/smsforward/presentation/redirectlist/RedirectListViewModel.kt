package com.pierreduchemin.smsforward.presentation.redirectlist

import android.app.Application
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pierreduchemin.smsforward.data.ForwardModelRepository
import com.pierreduchemin.smsforward.data.GlobalModelRepository
import com.pierreduchemin.smsforward.data.source.database.ForwardModel
import com.pierreduchemin.smsforward.data.source.database.GlobalModel
import com.pierreduchemin.smsforward.utils.NotificationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RedirectListViewModel @Inject constructor(
    private val application: Application,
    private val globalModelRepository: GlobalModelRepository,
    private val forwardModelRepository: ForwardModelRepository,
) : ViewModel() {

    companion object {
        private val TAG by lazy { RedirectListViewModel::class.java.simpleName }
    }

    val ldForwardsList = MutableLiveData<List<ForwardModel>>()
    val ldButtonState = MutableLiveData<RedirectListFragment.SwitchState>()

    private var forwardModels: List<ForwardModel> = arrayListOf()
    private var globalModel: GlobalModel? = null
    private var isCreatingDefaultGlobalModel = false

    private val smsReceiver = SmsReceiver()
    private var isSmsReceiverRegistered = false

    private val globalModelObserver = Observer<GlobalModel?> { model ->
        globalModel = model
        if (model == null) {
            NotificationUtils.cancel(application)
            unregisterSmsReceiver()
            createDefaultGlobalModel()
        } else {
            isCreatingDefaultGlobalModel = false
            if (model.activated) {
                NotificationUtils.notify(application)
                registerSmsReceiver()
            } else {
                NotificationUtils.cancel(application)
                unregisterSmsReceiver()
            }
        }
        notifyUpdate()
    }

    private val forwardModelsObserver = Observer<List<ForwardModel>> { models ->
        forwardModels = models
        notifyUpdate()
    }

    private val observedGlobalModel = globalModelRepository.observeGlobalModel()
    private val observedForwardModels = forwardModelRepository.observeForwardModels()

    init {
        observedGlobalModel.observeForever(globalModelObserver)
        observedForwardModels.observeForever(forwardModelsObserver)
    }

    fun onRedirectionToggled(activated: Boolean) {
        val currentGlobalModel = globalModel
        if (currentGlobalModel == null) {
            Log.w(TAG, "Cannot toggle redirection before global state is loaded")
            notifyUpdate()
            return
        }

        val updatedGlobalModel = currentGlobalModel.copy(activated = activated)
        globalModel = updatedGlobalModel
        ldButtonState.value = if (activated) {
            RedirectListFragment.SwitchState.JustEnabled
        } else {
            RedirectListFragment.SwitchState.Stopped
        }
        viewModelScope.launch(Dispatchers.IO) {
            globalModelRepository.updateGlobalModel(updatedGlobalModel)
        }
    }

    private fun createDefaultGlobalModel() {
        if (isCreatingDefaultGlobalModel) {
            return
        }
        isCreatingDefaultGlobalModel = true
        viewModelScope.launch(Dispatchers.IO) {
            globalModelRepository.insertGlobalModel(
                GlobalModel(1, activated = false, advancedMode = false)
            )
        }
    }

    private fun registerSmsReceiver() {
        if (!isSmsReceiverRegistered) {
            smsReceiver.registerSmsReceiver(application)
            isSmsReceiverRegistered = true
        }
    }

    private fun unregisterSmsReceiver() {
        if (isSmsReceiverRegistered) {
            smsReceiver.unregisterSmsReceiver(application)
            isSmsReceiverRegistered = false
        }
    }

    private fun notifyUpdate() {
        ldForwardsList.value = forwardModels
        if (forwardModels.isEmpty()) {
            ldButtonState.value = RedirectListFragment.SwitchState.Stopped
            return
        }

        val localActivated = globalModel?.activated ?: false
        if (localActivated) {
            ldButtonState.value = RedirectListFragment.SwitchState.Enabled
        } else {
            ldButtonState.value = RedirectListFragment.SwitchState.Stopped
        }
    }

    fun onDeleteConfirmed(forwardModel: ForwardModel) {
        val id = forwardModel.id
        if (id == null) {
            Log.d(TAG, "Not able to delete Forward Model without id")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            // deactivate redirection if list is going to be empty
            val currentGlobalModel = globalModel
            if (currentGlobalModel != null && forwardModels.size == 1) {
                currentGlobalModel.activated = false
                globalModelRepository.updateGlobalModel(currentGlobalModel)
            }

            forwardModelRepository.deleteForwardModelById(id)
        }
    }

    override fun onCleared() {
        observedGlobalModel.removeObserver(globalModelObserver)
        observedForwardModels.removeObserver(forwardModelsObserver)
        unregisterSmsReceiver()
        super.onCleared()
    }
}
